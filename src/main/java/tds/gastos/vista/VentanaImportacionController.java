package tds.gastos.vista;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import tds.gastos.Configuracion;
import tds.gastos.adapters.repository.exceptions.ErrorImportacionException;
import tds.gastos.adapters.importacion.ImportadorCSVBancoFactory;
import tds.gastos.adapters.importacion.ImportadorGastosFactory;
import tds.gastos.adapters.importacion.MovimientoImportado;
import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.servicios.ServicioImportacionGastos;

public class VentanaImportacionController {

    private static final Logger log = LogManager.getLogger();

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Configuracion configuracion = Configuracion.getInstancia();

    private final ControladorCuentas controladorCuentas =
            configuracion.getControladorCuentas();

    private final ImportadorGastosFactory factory =
            new ImportadorCSVBancoFactory();

    private final ServicioImportacionGastos servicio =
            new ServicioImportacionGastos(
                    configuracion.getControladorGastos(),
                    controladorCuentas,
                    configuracion.getControladorAlertas());

    private List<MovimientoImportado> movimientos = List.of();
    private Path ficheroSeleccionado;

    @FXML private Label etiquetaFichero;
    @FXML private Label etiquetaResumen;

    @FXML private TableView<MovimientoImportado> tablaMovimientos;
    @FXML private TableColumn<MovimientoImportado, String> colFecha;
    @FXML private TableColumn<MovimientoImportado, String> colCuenta;
    @FXML private TableColumn<MovimientoImportado, String> colMedioPago;
    @FXML private TableColumn<MovimientoImportado, String> colCategoria;
    @FXML private TableColumn<MovimientoImportado, String> colDescripcion;
    @FXML private TableColumn<MovimientoImportado, String> colPagador;
    @FXML private TableColumn<MovimientoImportado, String> colImporte;

    @FXML private Button botonImportar;

    @FXML
    private void initialize() {
        configurarTabla();
        botonImportar.setDisable(true);
        etiquetaFichero.setText("Ningún fichero seleccionado");
        etiquetaResumen.setText("Selecciona un fichero CSV para comenzar.");
    }

    private void configurarTabla() {
        colFecha.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(
                        FORMATO_FECHA.format(fila.getValue().getFecha())));

        colCuenta.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(
                        fila.getValue().getNombreCuenta()));

        colMedioPago.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(
                        fila.getValue().getMedioPago()));

        colCategoria.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(
                        fila.getValue().getNombreCategoria()));

        colDescripcion.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(
                        fila.getValue().getDescripcion()));

        colPagador.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(
                        fila.getValue().getNombrePagador()));

        colImporte.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(
                        fila.getValue().getImporte().toPlainString()
                                + " €"));
    }

    @FXML
    private void seleccionarFichero() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Seleccionar fichero de gastos");

        selector.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Archivos CSV", "*.csv"));

        File fichero = selector.showOpenDialog(
                tablaMovimientos.getScene().getWindow());

        if (fichero == null) {
            return;
        }

        try {
            Path ruta = fichero.toPath();

            List<MovimientoImportado> importados =
                    factory.importar(ruta);

            movimientos = importados;
            ficheroSeleccionado = ruta;

            tablaMovimientos.getItems().setAll(movimientos);

            etiquetaFichero.setText(fichero.getName());
            etiquetaResumen.setText(
                    movimientos.size() + " movimientos detectados. "
                            + obtenerNumeroCuentas() + " cuentas identificadas.");

            botonImportar.setDisable(movimientos.isEmpty());

        } catch (ErrorImportacionException e) {
            log.error("Error al analizar el CSV", e);

            movimientos = List.of();
            ficheroSeleccionado = null;
            tablaMovimientos.getItems().clear();
            botonImportar.setDisable(true);

            Dialogos.mostrarError(
                    "No se ha podido interpretar el fichero:\n"
                            + e.getMessage());
        }
    }

    private long obtenerNumeroCuentas() {
        return movimientos.stream()
                .map(MovimientoImportado::getNombreCuenta)
                .distinct()
                .count();
    }

    @FXML
    private void importar() {
        if (movimientos.isEmpty() || ficheroSeleccionado == null) {
            Dialogos.mostrarError(
                    "Primero debes seleccionar un fichero válido.");
            return;
        }

        try {
            Map<String, List<String>> participantes =
                    solicitarParticipantesConfirmados();

            // null significa que el usuario ha cancelado.
            if (participantes == null) {
                return;
            }

            boolean confirmado = Dialogos.confirmar(
                    "Se van a importar " + movimientos.size()
                            + " movimientos del fichero "
                            + ficheroSeleccionado.getFileName()
                            + ".\n\n¿Deseas continuar?");

            if (!confirmado) {
                return;
            }

            int cantidad = servicio.importar(movimientos, participantes);

            Dialogos.mostrarInformacion(
                    "Importación completada",
                    "Se han importado correctamente "
                            + cantidad + " movimientos.");

            cerrar();

        } catch (ErrorImportacionException e) {
            log.error("Error durante la importación", e);
            Dialogos.mostrarError(e.getMessage());

        } catch (ElementoExistenteException
                | ElementoNoEncontradoException
                | ErrorPersistenciaException e) {

            log.error("No se ha podido completar la importación", e);
            Dialogos.mostrarError(
                    "No se ha podido completar la importación:\n"
                            + e.getMessage());

        } catch (IllegalArgumentException e) {
            Dialogos.mostrarError(e.getMessage());
        }
    }

    /**
     * Solicita la lista completa de participantes de las cuentas nuevas.
     * Las cuentas que ya existen no necesitan confirmación.
     */
    private Map<String, List<String>> solicitarParticipantesConfirmados()
            throws ErrorPersistenciaException {

        Map<String, Set<String>> pagadoresPorCuenta =
                new LinkedHashMap<>();

        for (MovimientoImportado movimiento : movimientos) {

            String nombreCuenta = movimiento.getNombreCuenta();

            if ("Personal".equalsIgnoreCase(nombreCuenta)) {
                continue;
            }

            pagadoresPorCuenta.computeIfAbsent(
                    nombreCuenta, clave -> new LinkedHashSet<>())
                    .add(movimiento.getNombrePagador());
        }

        Map<String, List<String>> confirmados = new LinkedHashMap<>();

        for (Map.Entry<String, Set<String>> entrada
                : pagadoresPorCuenta.entrySet()) {

            String nombreCuenta = entrada.getKey();

            if (controladorCuentas.buscarPorNombre(nombreCuenta).isPresent()) {
                continue;
            }

            List<String> pagadoresDetectados =
                    new ArrayList<>(entrada.getValue());

            while (true) {
                Optional<String> respuesta = Dialogos.pedirTexto(
                        "Nueva cuenta compartida: " + nombreCuenta,
                        "Introduce TODOS los participantes separados por comas.\n"
                                + "Pagadores detectados en el CSV: "
                                + String.join(", ", pagadoresDetectados)
                                + "\nIncluye también a las personas que no hayan pagado.");

                if (respuesta.isEmpty()) {
                    return null;
                }

                List<String> participantes =
                        separarParticipantes(respuesta.get());

                if (!participantesValidos(
                        participantes, pagadoresDetectados)) {

                    Dialogos.mostrarError(
                            "Introduce al menos dos nombres distintos y "
                                    + "asegúrate de incluir a todos los "
                                    + "pagadores detectados.");

                    continue;
                }

                confirmados.put(nombreCuenta, participantes);
                break;
            }
        }

        return confirmados;
    }

    private List<String> separarParticipantes(String texto) {
        return java.util.Arrays.stream(texto.split(","))
                .map(String::trim)
                .filter(nombre -> !nombre.isEmpty())
                .toList();
    }

    private boolean participantesValidos(
            List<String> participantes,
            List<String> pagadoresDetectados) {

        Set<String> nombresNormalizados = new LinkedHashSet<>();

        for (String participante : participantes) {
            if (!nombresNormalizados.add(
                    participante.toLowerCase(Locale.ROOT))) {
                return false;
            }
        }

        if (nombresNormalizados.size() < 2) {
            return false;
        }

        for (String pagador : pagadoresDetectados) {
            if (!nombresNormalizados.contains(
                    pagador.toLowerCase(Locale.ROOT))) {
                return false;
            }
        }

        return true;
    }

    @FXML
    private void cerrar() {
        ((Stage) tablaMovimientos.getScene().getWindow()).close();
    }
}