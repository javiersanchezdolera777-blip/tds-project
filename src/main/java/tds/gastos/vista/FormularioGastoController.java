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
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.controladores.ControladorAlertas;

/**
 * Controlador del formulario de gasto. Sirve para crear uno nuevo y para editar.
 */
public class FormularioGastoController {

    private static final Logger log = LogManager.getLogger();
    // Números con coma o punto y como mucho dos decimales: 12  12,5  12.50
    private static final String FORMATO_IMPORTE = "\\d+([.,]\\d{1,2})?";

    @FXML private TextField campoImporte;
    @FXML private DatePicker campoFecha;
    @FXML private ComboBox<Categoria> campoCategoria;
    @FXML private TextField campoDescripcion;
    @FXML private Label mensajeError;

    private final ControladorGastos controlador = Configuracion.getInstancia().getControladorGastos();
    private final ControladorAlertas controladorAlertas =
            Configuracion.getInstancia().getControladorAlertas();
    
    private Gasto gastoEditado; // null si es un gasto nuevo

    @FXML
    private void initialize() {
        campoFecha.setValue(LocalDate.now());
        cargarCategorias();
    }

    // Lo llama SceneManager para rellenar el formulario con un gasto que ya existe
    void editar(Gasto gasto) {
        gastoEditado = gasto;
        campoImporte.setText(String.format(Locale.ROOT, "%.2f", gasto.getImporte()).replace('.', ','));
        campoFecha.setValue(gasto.getFecha().toLocalDate());
        campoCategoria.setValue(gasto.getCategoria());
        campoDescripcion.setText(gasto.getDescripcion());
    }

    private void cargarCategorias() {
        try {
            campoCategoria.getItems().setAll(controlador.getCategorias());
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
            Categoria categoria = controlador.crearCategoria(nombre);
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
                controlador.registrarGasto(
                        importe, fecha, campoCategoria.getValue(),
                        campoDescripcion.getText());
            } else {
                controlador.modificarGasto(
                        gastoEditado.getId(), importe, fecha,
                        campoCategoria.getValue(), campoDescripcion.getText());
            }

            // Comprueba si el gasto ha provocado que se supere alguna alerta.
            try {
                controladorAlertas.evaluarAlertas(fecha.toLocalDate());
            } catch (ErrorPersistenciaException e) {
                log.error("El gasto se guardó, pero no se pudieron evaluar las alertas.", e);
                cerrar();
                Dialogos.mostrarError(
                        "El gasto se ha guardado, pero no se han podido comprobar las alertas.");
                return;
            }

            cerrar();

        } catch (ElementoNoEncontradoException e) {
            mensajeError.setText("Ese gasto ya no existe.");
        } catch (ErrorPersistenciaException e) {
            log.error("Error al guardar el gasto", e);
            mensajeError.setText("No se ha podido guardar el gasto.");
        }
    }
    // El formulario solo pide el día: al editar se conserva la hora que tenía el gasto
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
