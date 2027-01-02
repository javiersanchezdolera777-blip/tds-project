package tds.gastos.vista;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import tds.gastos.Configuracion;
import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.GastoCompartido;
import tds.gastos.negocio.modelo.Participante;
import tds.gastos.negocio.controladores.ControladorAlertas;

/**
 * Controlador del formulario modal para registrar o editar un gasto compartido.
 */
public class FormularioGastoCompartidoController {

    private static final Logger log = LogManager.getLogger();
    private static final String FORMATO_IMPORTE = "\\d+([.,]\\d{1,2})?";

    @FXML private ComboBox<Participante> campoPagador;
    @FXML private TextField campoImporte;
    @FXML private DatePicker campoFecha;
    @FXML private ComboBox<Categoria> campoCategoria;
    @FXML private TextField campoDescripcion;
    @FXML private Label mensajeError;

    private final ControladorCuentas controladorCuentas = Configuracion.getInstancia().getControladorCuentas();
    private final ControladorGastos controladorGastos = Configuracion.getInstancia().getControladorGastos();
    private final ControladorAlertas controladorAlertas =
            Configuracion.getInstancia().getControladorAlertas();

    private CuentaCompartida cuenta;
    private GastoCompartido gastoEditado; // null si es un gasto nuevo

    @FXML
    private void initialize() {
        campoFecha.setValue(LocalDate.now());
        cargarCategorias();
    }

    /** Prepara el formulario para añadir un gasto nuevo a la cuenta indicada. */
    void inicializarParaCuenta(CuentaCompartida cuenta) {
        this.cuenta = cuenta;
        this.gastoEditado = null;
        campoPagador.getItems().setAll(cuenta.getParticipantes());
        cuenta.getUsuarioLocal().ifPresent(campoPagador::setValue);
    }

    /** Prepara el formulario con los datos de un gasto compartido existente. */
    void editar(CuentaCompartida cuenta, GastoCompartido gasto) {
        inicializarParaCuenta(cuenta);
        this.gastoEditado = gasto;
        campoPagador.setValue(gasto.getPagador());
        campoImporte.setText(String.format(Locale.ROOT, "%.2f", gasto.getImporte()).replace('.', ','));
        campoFecha.setValue(gasto.getFecha().toLocalDate());
        campoCategoria.setValue(gasto.getCategoria());
        campoDescripcion.setText(gasto.getDescripcion());
    }

    private void cargarCategorias() {
        try {
            campoCategoria.getItems().setAll(controladorGastos.getCategorias());
        } catch (ErrorPersistenciaException e) {
            log.error("Error al leer las categorías", e);
            mensajeError.setText("No se han podido leer las categorías.");
        }
    }

    @FXML
    private void nuevaCategoria() {
        Dialogos.pedirTexto("Nueva categoría", "Nombre:").ifPresent(this::crearCategoria);
    }

    private void crearCategoria(String nombre) {
        if (nombre.isBlank()) {
            mensajeError.setText("El nombre de la categoría no puede estar vacío.");
            return;
        }
        try {
            Categoria categoria = controladorGastos.crearCategoria(nombre);
            cargarCategorias();
            campoCategoria.setValue(categoria);
            mensajeError.setText("");
        } catch (ElementoExistenteException e) {
            mensajeError.setText("Esa categoría ya existe.");
        } catch (ErrorPersistenciaException e) {
            log.error("Error al crear la categoría", e);
            mensajeError.setText("No se ha podido crear la categoría.");
        }
    }

    @FXML
    private void guardar() {
        if (cuenta == null) {
            mensajeError.setText("No hay ninguna cuenta seleccionada.");
            return;
        }
        if (campoPagador.getValue() == null) {
            mensajeError.setText("Elige quién ha pagado el gasto.");
            return;
        }

        String textoImporte = campoImporte.getText().trim();
        if (!textoImporte.matches(FORMATO_IMPORTE)) {
            mensajeError.setText("Escribe un importe válido, por ejemplo 12,50.");
            return;
        }

        double importe = Double.parseDouble(textoImporte.replace(',', '.'));
        if (importe <= 0) {
            mensajeError.setText("El importe tiene que ser mayor que 0.");
            return;
        }
        if (campoFecha.getValue() == null) {
            mensajeError.setText("Elige una fecha.");
            return;
        }
        if (campoCategoria.getValue() == null) {
            mensajeError.setText("Elige una categoría.");
            return;
        }

        try {
            LocalDateTime fecha = fechaConHora();

            if (gastoEditado == null) {
                controladorCuentas.registrarGastoCompartido(
                        cuenta.getId(),
                        importe,
                        fecha,
                        campoCategoria.getValue(),
                        campoDescripcion.getText(),
                        campoPagador.getValue());
            } else {
                controladorCuentas.modificarGastoCompartido(
                        cuenta.getId(),
                        gastoEditado.getId(),
                        importe,
                        fecha,
                        campoCategoria.getValue(),
                        campoDescripcion.getText(),
                        campoPagador.getValue());
            }

            // Evaluar también los importes proporcionales de gastos compartidos.
            try {
                controladorAlertas.evaluarAlertas(fecha.toLocalDate());
            } catch (ErrorPersistenciaException e) {
                log.error("Gasto compartido guardado, pero no se pudieron evaluar las alertas.", e);
                cerrar();
                Dialogos.mostrarError(
                        "El gasto se ha guardado, pero no se han podido comprobar las alertas.");
                return;
            }

            cerrar();

        } catch (ElementoNoEncontradoException e) {
            mensajeError.setText("La cuenta o el gasto ya no existen.");
        } catch (IllegalArgumentException e) {
            mensajeError.setText(e.getMessage());
        } catch (ErrorPersistenciaException e) {
            log.error("Error al guardar el gasto compartido", e);
            mensajeError.setText("No se ha podido guardar el gasto compartido.");
        }
    }
    private LocalDateTime fechaConHora() {
        LocalTime hora = (gastoEditado == null)
                ? LocalTime.now().truncatedTo(ChronoUnit.MINUTES)
                : gastoEditado.getFecha().toLocalTime();
        return campoFecha.getValue().atTime(hora);
    }

    @FXML
    private void cerrar() {
        ((Stage) campoImporte.getScene().getWindow()).close();
    }
}