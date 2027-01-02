package tds.gastos.vista;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.application.Platform;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import tds.gastos.Configuracion;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.FiltroGastos;
import tds.gastos.negocio.modelo.Gasto;

/**
 * Controlador de la ventana principal: la tabla de gastos y los paneles de filtros, gráficos y calendario.
 */
public class VentanaPrincipalController {

    private static final Logger log = LogManager.getLogger();
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private TableView<Gasto> tablaGastos;
    @FXML private TableColumn<Gasto, LocalDateTime> colFecha;
    @FXML private TableColumn<Gasto, Double> colCantidad;
    @FXML private TableColumn<Gasto, String> colCategoria;
    @FXML private TableColumn<Gasto, String> colDescripcion;
    @FXML private Button botonEditar;
    @FXML private Button botonBorrar;
    // JavaFX rellena estos campos con los controladores de los fx:include
    @FXML private PanelFiltrosController panelFiltrosController;
    @FXML private PanelGraficosController panelGraficosController;
    @FXML private PanelCalendarioController panelCalendarioController;

    private final Label avisoTablaVacia = new Label();

    private final Configuracion configuracion = Configuracion.getInstancia();
    private final ControladorGastos controlador = configuracion.getControladorGastos();

    // JavaFX lo llama solo después de cargar el FXML
    @FXML
    private void initialize() {
        configurarTabla();
        panelFiltrosController.filtroProperty().addListener((obs, antes, ahora) -> actualizarVistas());
        actualizarVistas();
    }

    private void configurarTabla() {
        // Qué dato del gasto va en cada columna
        colFecha.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getFecha()));
        colCantidad.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getImporte()));
        colCategoria.setCellValueFactory(
                fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getCategoria().getNombre()));
        colDescripcion.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getDescripcion()));

        // Cómo se escribe. La columna guarda la fecha y el número, así ordena bien
        colFecha.setCellFactory(columna -> celdaConFormato(FORMATO_FECHA::format));
        colCantidad.setCellFactory(columna -> celdaConFormato(importe -> String.format("%.2f €", importe)));

        tablaGastos.setPlaceholder(avisoTablaVacia);

        // Editar y Borrar solo se pueden pulsar con un gasto seleccionado
        BooleanBinding sinSeleccion = tablaGastos.getSelectionModel().selectedItemProperty().isNull();
        botonEditar.disableProperty().bind(sinSeleccion);
        botonBorrar.disableProperty().bind(sinSeleccion);

        // Doble clic en una fila para editarla
        tablaGastos.setRowFactory(tabla -> {
            TableRow<Gasto> fila = new TableRow<>();
            fila.setOnMouseClicked(evento -> {
                if (evento.getClickCount() == 2 && !fila.isEmpty()) {
                    editarGasto();
                }
            });
            return fila;
        });
    }

    private <T> TableCell<Gasto, T> celdaConFormato(Function<T, String> formato) {
        return new TableCell<>() {
            @Override
            protected void updateItem(T valor, boolean vacia) {
                super.updateItem(valor, vacia);
                setText(vacia || valor == null ? null : formato.apply(valor));
            }
        };
    }

    // La tabla, los gráficos y el calendario muestran siempre los gastos del mismo filtro
    private void actualizarVistas() {
        FiltroGastos filtro = panelFiltrosController.filtroProperty().get();
        avisoTablaVacia.setText(filtro.estaVacio()
                ? "Todavía no hay gastos" : "Ningún gasto cumple los filtros");
        try {
            List<Gasto> gastos = controlador.getGastos(filtro);
            tablaGastos.getItems().setAll(gastos);
            tablaGastos.sort(); // mantiene el orden si el usuario ha pulsado una columna
            panelGraficosController.mostrar(controlador.getTotalPorCategoria(filtro));
            panelCalendarioController.mostrar(gastos);
        } catch (ErrorPersistenciaException e) {
            log.error("Error al leer los gastos", e);
            Dialogos.mostrarError("No se han podido leer los gastos.");
        }
    }

    @FXML
    private void nuevoGasto() {
        configuracion.getSceneManager().showNuevoGasto();
        trasCerrarFormulario();
    }

    @FXML
    private void editarGasto() {
        configuracion.getSceneManager().showEditarGasto(tablaGastos.getSelectionModel().getSelectedItem());
        trasCerrarFormulario();
    }

    // En el formulario también se pueden crear categorías
    private void trasCerrarFormulario() {
        panelFiltrosController.actualizarCategorias();
        actualizarVistas();
    }

    @FXML
    private void borrarGasto() {
        Gasto gasto = tablaGastos.getSelectionModel().getSelectedItem();
        String pregunta = String.format("¿Borrar el gasto de %.2f € en %s del %s?",
                gasto.getImporte(), gasto.getCategoria().getNombre(), FORMATO_FECHA.format(gasto.getFecha()));
        if (!Dialogos.confirmar(pregunta)) {
            return;
        }
        try {
            controlador.borrarGasto(gasto.getId());
        } catch (ElementoNoEncontradoException e) {
            Dialogos.mostrarError("Ese gasto ya no existe.");
        } catch (ErrorPersistenciaException e) {
            log.error("Error al borrar el gasto", e);
            Dialogos.mostrarError("No se ha podido borrar el gasto.");
        }
        actualizarVistas();
    }
    
    @FXML
    private void abrirCuentasCompartidas() {
        configuracion.getSceneManager().showCuentasCompartidas();
        // Desde gastos compartidos también se pueden crear categorías nuevas
        panelFiltrosController.actualizarCategorias();
    }

    @FXML
    private void salir() {
        Platform.exit();
    }
    @FXML
    private void abrirAlertas() {
        configuracion.getSceneManager().showVentanaAlertas();
    }
    @FXML
    private void importarGastos() {
        configuracion.getSceneManager().showImportarGastos();
        trasCerrarFormulario();
    }
}
