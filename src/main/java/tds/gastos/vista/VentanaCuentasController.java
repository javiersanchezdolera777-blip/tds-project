package tds.gastos.vista;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import tds.gastos.Configuracion;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.GastoCompartido;
import tds.gastos.negocio.modelo.Participante;
import tds.gastos.negocio.modelo.TipoReparto;

/**
 * Controlador de la ventana de gestión de cuentas compartidas, saldos y gastos de grupo.
 */
public class VentanaCuentasController {

    private static final Logger log = LogManager.getLogger();
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final double UMBRAL_CERO = 0.005;

    private record FilaSaldo(Participante participante, double saldo) {
    }

    @FXML private ListView<CuentaCompartida> listaCuentas;
    @FXML private Button botonBorrarCuenta;
    @FXML private Label etiquetaCuenta;
    @FXML private Label etiquetaInfoCuenta;
    @FXML private TableView<FilaSaldo> tablaSaldos;
    @FXML private TableColumn<FilaSaldo, String> colParticipante;
    @FXML private TableColumn<FilaSaldo, Double> colPorcentaje;
    @FXML private TableColumn<FilaSaldo, Double> colSaldo;
    @FXML private TableColumn<FilaSaldo, Double> colEstado;
    @FXML private TableView<GastoCompartido> tablaGastos;
    @FXML private TableColumn<GastoCompartido, LocalDateTime> colFecha;
    @FXML private TableColumn<GastoCompartido, String> colPagador;
    @FXML private TableColumn<GastoCompartido, Double> colImporte;
    @FXML private TableColumn<GastoCompartido, String> colCategoria;
    @FXML private TableColumn<GastoCompartido, String> colDescripcion;
    @FXML private Button botonNuevoGasto;
    @FXML private Button botonEditarGasto;
    @FXML private Button botonBorrarGasto;

    private final Configuracion configuracion = Configuracion.getInstancia();
    private final ControladorCuentas controlador = configuracion.getControladorCuentas();

    private boolean recargandoLista;

    @FXML
    private void initialize() {
        configurarListaCuentas();
        configurarTablaSaldos();
        configurarTablaGastos();
        cargarCuentas(null);
    }

    private void configurarListaCuentas() {
        listaCuentas.setPlaceholder(new Label("No hay cuentas compartidas"));
        listaCuentas.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> {
            if (!recargandoLista) {
                mostrarDetalleCuenta(ahora);
            }
        });

        BooleanBinding sinCuenta = listaCuentas.getSelectionModel().selectedItemProperty().isNull();
        botonBorrarCuenta.disableProperty().bind(sinCuenta);
        botonNuevoGasto.disableProperty().bind(sinCuenta);
    }

    private void configurarTablaSaldos() {
        tablaSaldos.setPlaceholder(new Label("Selecciona una cuenta para ver sus saldos"));

        colParticipante.setCellValueFactory(fila -> {
            Participante p = fila.getValue().participante();
            String texto = p.isUsuarioLocal() ? p.getNombre() + " (tú)" : p.getNombre();
            return new ReadOnlyObjectWrapper<>(texto);
        });
        colPorcentaje.setCellValueFactory(
                fila -> new ReadOnlyObjectWrapper<>(fila.getValue().participante().getPorcentaje()));
        colSaldo.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().saldo()));
        colEstado.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().saldo()));

        colPorcentaje.setCellFactory(columna -> celdaConFormato(p -> String.format("%.2f %%", p)));
        colSaldo.setCellFactory(columna -> new TableCell<>() {
            @Override
            protected void updateItem(Double saldo, boolean vacia) {
                super.updateItem(saldo, vacia);
                if (vacia || saldo == null) {
                    setText(null);
                    setTextFill(Color.BLACK);
                    return;
                }
                if (saldo > UMBRAL_CERO) {
                    setText(String.format("+%.2f €", saldo));
                    setTextFill(Color.web("#27ae60"));
                } else if (saldo < -UMBRAL_CERO) {
                    setText(String.format("%.2f €", saldo));
                    setTextFill(Color.web("#c0392b"));
                } else {
                    setText(String.format("%.2f €", 0.0));
                    setTextFill(Color.web("#555555"));
                }
            }
        });
        colEstado.setCellFactory(columna -> celdaConFormato(saldo -> {
            if (saldo > UMBRAL_CERO) {
                return "Le deben";
            }
            if (saldo < -UMBRAL_CERO) {
                return "Debe al grupo";
            }
            return "Al día";
        }));
    }

    private void configurarTablaGastos() {
        tablaGastos.setPlaceholder(new Label("No hay gastos en esta cuenta"));

        colFecha.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getFecha()));
        colPagador.setCellValueFactory(
                fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getPagador().getNombre()));
        colImporte.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getImporte()));
        colCategoria.setCellValueFactory(
                fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getCategoria().getNombre()));
        colDescripcion.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getDescripcion()));

        colFecha.setCellFactory(columna -> celdaConFormato(FORMATO_FECHA::format));
        colImporte.setCellFactory(columna -> celdaConFormato(importe -> String.format("%.2f €", importe)));

        BooleanBinding sinGasto = tablaGastos.getSelectionModel().selectedItemProperty().isNull();
        botonEditarGasto.disableProperty().bind(sinGasto);
        botonBorrarGasto.disableProperty().bind(sinGasto);

        // Doble clic en un gasto para editarlo
        tablaGastos.setRowFactory(tabla -> {
            TableRow<GastoCompartido> fila = new TableRow<>();
            fila.setOnMouseClicked(evento -> {
                if (evento.getClickCount() == 2 && !fila.isEmpty()) {
                    editarGasto();
                }
            });
            return fila;
        });
    }

    private <S, T> TableCell<S, T> celdaConFormato(Function<T, String> formato) {
        return new TableCell<>() {
            @Override
            protected void updateItem(T valor, boolean vacia) {
                super.updateItem(valor, vacia);
                setText(vacia || valor == null ? null : formato.apply(valor));
            }
        };
    }

    private void cargarCuentas(Integer idASeleccionar) {
        recargandoLista = true;
        try {
            List<CuentaCompartida> cuentas = controlador.getCuentas();
            listaCuentas.getItems().setAll(cuentas);

            CuentaCompartida seleccionada = null;
            if (idASeleccionar != null) {
                seleccionada = cuentas.stream()
                        .filter(c -> Objects.equals(c.getId(), idASeleccionar))
                        .findFirst()
                        .orElse(null);
            }
            if (seleccionada == null && !cuentas.isEmpty()) {
                seleccionada = cuentas.get(0);
            }

            if (seleccionada != null) {
                listaCuentas.getSelectionModel().select(seleccionada);
            } else {
                listaCuentas.getSelectionModel().clearSelection();
            }
            mostrarDetalleCuenta(seleccionada);
        } catch (ErrorPersistenciaException e) {
            log.error("Error al leer las cuentas compartidas", e);
            Dialogos.mostrarError("No se han podido leer las cuentas compartidas.");
        } finally {
            recargandoLista = false;
        }
    }

    private void mostrarDetalleCuenta(CuentaCompartida cuenta) {
        if (cuenta == null) {
            etiquetaCuenta.setText("Sin cuentas seleccionadas");
            etiquetaInfoCuenta.setText("Crea una cuenta compartida para empezar a repartir gastos.");
            tablaSaldos.getItems().clear();
            tablaGastos.getItems().clear();
            return;
        }

        try {
            Map<Participante, Double> saldos = controlador.getSaldos(cuenta.getId());
            List<GastoCompartido> gastos = controlador.getGastosCuenta(cuenta.getId());
            double total = gastos.stream().mapToDouble(GastoCompartido::getImporte).sum();

            etiquetaCuenta.setText(cuenta.getNombre());
            String reparto = (cuenta.getTipoReparto() == TipoReparto.EQUITATIVO)
                    ? "Equitativo" : "Por porcentajes";
            String local = cuenta.getUsuarioLocal()
                    .map(p -> " · Usuario local: " + p.getNombre())
                    .orElse("");
            etiquetaInfoCuenta.setText(String.format("Reparto: %s · %d participantes · Total gastado: %.2f €%s",
                    reparto, cuenta.getParticipantes().size(), total, local));

            List<FilaSaldo> filasSaldo = saldos.entrySet().stream()
                    .map(e -> new FilaSaldo(e.getKey(), e.getValue()))
                    .toList();
            tablaSaldos.getItems().setAll(filasSaldo);

            tablaGastos.getItems().setAll(gastos);
            tablaGastos.sort();
        } catch (ElementoNoEncontradoException e) {
            Dialogos.mostrarError("La cuenta seleccionada ya no existe.");
            cargarCuentas(null);
        } catch (ErrorPersistenciaException e) {
            log.error("Error al leer el detalle de la cuenta {}", cuenta.getId(), e);
            Dialogos.mostrarError("No se han podido leer los datos de la cuenta.");
        }
    }

    @FXML
    private void nuevaCuenta() {
        CuentaCompartida creada = configuracion.getSceneManager().showNuevaCuenta();
        if (creada != null) {
            cargarCuentas(creada.getId());
        }
    }

    @FXML
    private void borrarCuenta() {
        CuentaCompartida cuenta = listaCuentas.getSelectionModel().getSelectedItem();
        if (cuenta == null) {
            return;
        }
        String pregunta = String.format(
                "¿Borrar la cuenta '%s' y todos sus gastos compartidos?", cuenta.getNombre());
        if (!Dialogos.confirmar(pregunta)) {
            return;
        }
        try {
            controlador.borrarCuenta(cuenta.getId());
        } catch (ElementoNoEncontradoException e) {
            Dialogos.mostrarError("Esa cuenta ya no existe.");
        } catch (ErrorPersistenciaException e) {
            log.error("Error al borrar la cuenta compartida", e);
            Dialogos.mostrarError("No se ha podido borrar la cuenta.");
        }
        cargarCuentas(null);
    }

    @FXML
    private void nuevoGasto() {
        CuentaCompartida cuenta = listaCuentas.getSelectionModel().getSelectedItem();
        if (cuenta == null) {
            return;
        }
        configuracion.getSceneManager().showNuevoGastoCompartido(cuenta);
        cargarCuentas(cuenta.getId());
    }

    @FXML
    private void editarGasto() {
        CuentaCompartida cuenta = listaCuentas.getSelectionModel().getSelectedItem();
        GastoCompartido gasto = tablaGastos.getSelectionModel().getSelectedItem();
        if (cuenta == null || gasto == null) {
            return;
        }
        configuracion.getSceneManager().showEditarGastoCompartido(cuenta, gasto);
        cargarCuentas(cuenta.getId());
    }

    @FXML
    private void borrarGasto() {
        CuentaCompartida cuenta = listaCuentas.getSelectionModel().getSelectedItem();
        GastoCompartido gasto = tablaGastos.getSelectionModel().getSelectedItem();
        if (cuenta == null || gasto == null) {
            return;
        }
        String pregunta = String.format("¿Borrar el gasto de %.2f € pagado por %s el %s?",
                gasto.getImporte(), gasto.getPagador().getNombre(), FORMATO_FECHA.format(gasto.getFecha()));
        if (!Dialogos.confirmar(pregunta)) {
            return;
        }
        try {
            controlador.borrarGastoCompartido(cuenta.getId(), gasto.getId());
        } catch (ElementoNoEncontradoException e) {
            Dialogos.mostrarError("Ese gasto ya no existe.");
        } catch (ErrorPersistenciaException e) {
            log.error("Error al borrar el gasto compartido", e);
            Dialogos.mostrarError("No se ha podido borrar el gasto.");
        }
        cargarCuentas(cuenta.getId());
    }

    @FXML
    private void cerrar() {
        ((Stage) listaCuentas.getScene().getWindow()).close();
    }
}