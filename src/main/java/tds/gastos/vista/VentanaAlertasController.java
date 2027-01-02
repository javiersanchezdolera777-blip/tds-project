package tds.gastos.vista;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import tds.gastos.Configuracion;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.controladores.ControladorAlertas;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Alerta;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Notificacion;
import tds.gastos.negocio.modelo.PeriodicidadAlerta;
import java.time.LocalDate;

public class VentanaAlertasController {

    private static final Logger log = LogManager.getLogger();
    private static final String FORMATO_IMPORTE = "\\d+([.,]\\d{1,2})?";
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Configuracion configuracion = Configuracion.getInstancia();
    private final ControladorAlertas controladorAlertas =
            configuracion.getControladorAlertas();
    private final ControladorGastos controladorGastos =
            configuracion.getControladorGastos();

    @FXML private TextField campoLimite;
    @FXML private ComboBox<PeriodicidadAlerta> campoPeriodicidad;
    @FXML private ComboBox<Categoria> campoCategoria;

    @FXML private TableView<Alerta> tablaAlertas;
    @FXML private TableColumn<Alerta, String> colLimite;
    @FXML private TableColumn<Alerta, String> colPeriodicidad;
    @FXML private TableColumn<Alerta, String> colCategoria;

    @FXML private TableView<Notificacion> tablaNotificaciones;
    @FXML private TableColumn<Notificacion, String> colFecha;
    @FXML private TableColumn<Notificacion, String> colDetalle;
    @FXML private TableColumn<Notificacion, String> colAcumulado;
    @FXML private TableColumn<Notificacion, String> colEstado;

    @FXML
    private void initialize() {
        configurarTablas();
        campoPeriodicidad.getItems().setAll(PeriodicidadAlerta.values());
        campoPeriodicidad.getSelectionModel().selectFirst();

        cargarCategorias();
        actualizarAlertas();
        actualizarNotificaciones();
    }

    private void configurarTablas() {
        colLimite.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(String.format(Locale.ROOT,
                        "%.2f €", fila.getValue().getLimite())));

        colPeriodicidad.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(
                        fila.getValue().getPeriodicidad() == PeriodicidadAlerta.SEMANAL
                                ? "Semanal" : "Mensual"));

        colCategoria.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(
                        fila.getValue().getCategoria() == null
                                ? "Todas"
                                : fila.getValue().getCategoria().getNombre()));

        colFecha.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(
                        FORMATO_FECHA.format(fila.getValue().getFecha())));

        colDetalle.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(
                        fila.getValue().getDetalleAlerta()));

        colAcumulado.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(String.format(Locale.ROOT,
                        "%.2f €", fila.getValue().getImporteAcumulado())));

        colEstado.setCellValueFactory(fila ->
                new ReadOnlyStringWrapper(
                        fila.getValue().isLeida() ? "Leída" : "Nueva"));
    }

    private void cargarCategorias() {
        try {
            campoCategoria.getItems().setAll(controladorGastos.getCategorias());
        } catch (ErrorPersistenciaException e) {
            log.error("Error al cargar las categorías", e);
            Dialogos.mostrarError("No se han podido cargar las categorías.");
        }
    }

    private void actualizarAlertas() {
        try {
            tablaAlertas.getItems().setAll(controladorAlertas.getAlertas());
        } catch (ErrorPersistenciaException e) {
            log.error("Error al consultar las alertas", e);
            Dialogos.mostrarError("No se han podido consultar las alertas.");
        }
    }

    private void actualizarNotificaciones() {
        try {
            tablaNotificaciones.getItems().setAll(
                    controladorAlertas.getNotificaciones());
        } catch (ErrorPersistenciaException e) {
            log.error("Error al consultar las notificaciones", e);
            Dialogos.mostrarError("No se han podido consultar las notificaciones.");
        }
    }

    @FXML
    private void crearAlerta() {
        String texto = campoLimite.getText().trim();

        if (!texto.matches(FORMATO_IMPORTE)) {
            Dialogos.mostrarError(
                    "Introduce un límite válido, por ejemplo 150,00.");
            return;
        }

        double limite = Double.parseDouble(texto.replace(',', '.'));

        if (limite <= 0) {
            Dialogos.mostrarError("El límite debe ser mayor que cero.");
            return;
        }

        if (campoPeriodicidad.getValue() == null) {
            Dialogos.mostrarError("Selecciona una periodicidad.");
            return;
        }

        try {
            controladorAlertas.crearAlerta(
                    limite,
                    campoPeriodicidad.getValue(),
                    campoCategoria.getValue());

            campoLimite.clear();
            campoCategoria.getSelectionModel().clearSelection();

            actualizarAlertas();

            try {
                controladorAlertas.evaluarAlertas(LocalDate.now());
                actualizarNotificaciones();
            } catch (ErrorPersistenciaException e) {
                log.error("Alerta creada, pero no se pudieron evaluar los gastos.", e);
                Dialogos.mostrarError(
                        "La alerta se ha creado, pero no se pudieron comprobar los gastos existentes.");
            }

        } catch (IllegalArgumentException e) {
            Dialogos.mostrarError(e.getMessage());
        } catch (ErrorPersistenciaException e) {
            log.error("Error al crear la alerta", e);
            Dialogos.mostrarError("No se ha podido crear la alerta.");
        }
    }
    @FXML
    private void eliminarAlerta() {
        Alerta seleccionada =
                tablaAlertas.getSelectionModel().getSelectedItem();

        if (seleccionada == null) {
            Dialogos.mostrarInformacion(
                    "Eliminar alerta", "Selecciona primero una alerta.");
            return;
        }

        if (!Dialogos.confirmar("¿Eliminar la alerta seleccionada?")) {
            return;
        }

        try {
            controladorAlertas.eliminarAlerta(seleccionada.getId());
            actualizarAlertas();

        } catch (ElementoNoEncontradoException e) {
            Dialogos.mostrarError("La alerta ya no existe.");
            actualizarAlertas();
        } catch (ErrorPersistenciaException e) {
            log.error("Error al eliminar la alerta", e);
            Dialogos.mostrarError("No se ha podido eliminar la alerta.");
        }
    }

    @FXML
    private void marcarComoLeida() {
        Notificacion seleccionada =
                tablaNotificaciones.getSelectionModel().getSelectedItem();

        if (seleccionada == null) {
            Dialogos.mostrarInformacion(
                    "Notificaciones", "Selecciona primero una notificación.");
            return;
        }

        if (seleccionada.isLeida()) {
            return;
        }

        try {
            controladorAlertas.marcarComoLeida(seleccionada.getId());
            actualizarNotificaciones();

        } catch (ElementoNoEncontradoException e) {
            Dialogos.mostrarError("La notificación ya no existe.");
            actualizarNotificaciones();
        } catch (ErrorPersistenciaException e) {
            log.error("Error al marcar la notificación como leída", e);
            Dialogos.mostrarError("No se ha podido actualizar la notificación.");
        }
    }

    @FXML
    private void actualizarNotificacionesVista() {
        actualizarNotificaciones();
    }

    @FXML
    private void cerrar() {
        ((Stage) tablaAlertas.getScene().getWindow()).close();
    }
}