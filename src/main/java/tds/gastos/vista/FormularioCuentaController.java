package tds.gastos.vista;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import tds.gastos.Configuracion;
import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.modelo.CuentaCompartida;

/**
 * Controlador del formulario modal para crear una cuenta compartida nueva.
 */
public class FormularioCuentaController {

    private static final Logger log = LogManager.getLogger();
    private static final String FORMATO_PORCENTAJE = "\\d+([.,]\\d{1,2})?";
    private static final String SIN_USUARIO_LOCAL = "Ninguno";
    private static final double TOLERANCIA_PORCENTAJE = 1e-4;

    private static final class FilaParticipante {
        private final String nombre;
        private Double porcentaje;

        private FilaParticipante(String nombre, Double porcentaje) {
            this.nombre = nombre;
            this.porcentaje = porcentaje;
        }

        private String getNombre() {
            return nombre;
        }

        private Double getPorcentaje() {
            return porcentaje;
        }

        private void setPorcentaje(Double porcentaje) {
            this.porcentaje = porcentaje;
        }
    }

    @FXML private TextField campoNombre;
    @FXML private ToggleGroup grupoReparto;
    @FXML private RadioButton radioEquitativo;
    @FXML private RadioButton radioPorcentajes;
    @FXML private TextField campoNombreParticipante;
    @FXML private TextField campoPorcentaje;
    @FXML private Button botonQuitar;
    @FXML private TableView<FilaParticipante> tablaParticipantes;
    @FXML private TableColumn<FilaParticipante, String> colNombre;
    @FXML private TableColumn<FilaParticipante, String> colPorcentaje;
    @FXML private Label etiquetaResumen;
    @FXML private ComboBox<String> campoUsuarioLocal;
    @FXML private Label mensajeError;

    private final ControladorCuentas controlador = Configuracion.getInstancia().getControladorCuentas();
    private final ObservableList<FilaParticipante> filas = FXCollections.observableArrayList();

    private CuentaCompartida cuentaCreada;

    @FXML
    private void initialize() {
        configurarTabla();
        campoUsuarioLocal.getItems().setAll(SIN_USUARIO_LOCAL);
        campoUsuarioLocal.setValue(SIN_USUARIO_LOCAL);

        grupoReparto.selectedToggleProperty().addListener((obs, antes, ahora) -> actualizarModoReparto());
        actualizarModoReparto();
    }

    /** Devuelve la cuenta creada si se guardó correctamente, o null si se canceló. */
    CuentaCompartida getCuentaCreada() {
        return cuentaCreada;
    }

    private void configurarTabla() {
        tablaParticipantes.setItems(filas);
        tablaParticipantes.setPlaceholder(new Label("Todavía no hay participantes"));

        colNombre.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(fila.getValue().getNombre()));
        colPorcentaje.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(formatearPorcentaje(fila.getValue())));

        botonQuitar.disableProperty().bind(tablaParticipantes.getSelectionModel().selectedItemProperty().isNull());

        // Doble clic para editar el porcentaje cuando el reparto es por porcentajes
        tablaParticipantes.setRowFactory(tabla -> {
            TableRow<FilaParticipante> fila = new TableRow<>();
            fila.setOnMouseClicked(evento -> {
                if (evento.getClickCount() == 2 && !fila.isEmpty() && radioPorcentajes.isSelected()) {
                    editarPorcentaje(fila.getItem());
                }
            });
            return fila;
        });
    }

    private String formatearPorcentaje(FilaParticipante fila) {
        if (radioEquitativo.isSelected()) {
            if (filas.isEmpty()) {
                return "";
            }
            return String.format(Locale.ROOT, "%.2f %%", 100.0 / filas.size()).replace('.', ',');
        }
        if (fila.getPorcentaje() == null) {
            return "— (doble clic)";
        }
        return String.format(Locale.ROOT, "%.2f %%", fila.getPorcentaje()).replace('.', ',');
    }

    private void actualizarModoReparto() {
        boolean porPorcentajes = radioPorcentajes.isSelected();
        campoPorcentaje.setDisable(!porPorcentajes);
        if (!porPorcentajes) {
            campoPorcentaje.clear();
            campoPorcentaje.setPromptText("Auto");
        } else {
            campoPorcentaje.setPromptText("Ej: 40");
        }
        mensajeError.setText("");
        refrescarTablaYResumen();
    }

    @FXML
    private void anadirParticipante() {
        String nombre = campoNombreParticipante.getText().trim();
        if (nombre.isEmpty()) {
            mensajeError.setText("Escribe el nombre del participante.");
            return;
        }
        boolean duplicado = filas.stream().anyMatch(f -> f.getNombre().equalsIgnoreCase(nombre));
        if (duplicado) {
            mensajeError.setText("Ya existe un participante con el nombre '" + nombre + "'.");
            return;
        }

        Double porcentaje = null;
        if (radioPorcentajes.isSelected()) {
            porcentaje = parsearPorcentaje(campoPorcentaje.getText().trim());
            if (porcentaje == null) {
                return;
            }
        }

        filas.add(new FilaParticipante(nombre, porcentaje));
        campoNombreParticipante.clear();
        campoPorcentaje.clear();
        campoNombreParticipante.requestFocus();
        mensajeError.setText("");

        actualizarSelectorUsuarioLocal();
        refrescarTablaYResumen();
    }

    @FXML
    private void quitarParticipante() {
        FilaParticipante seleccionado = tablaParticipantes.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            return;
        }
        filas.remove(seleccionado);
        mensajeError.setText("");
        actualizarSelectorUsuarioLocal();
        refrescarTablaYResumen();
    }

    private void editarPorcentaje(FilaParticipante fila) {
        Dialogos.pedirTexto("Editar porcentaje", "Porcentaje para " + fila.getNombre() + " (%):")
                .ifPresent(texto -> {
                    Double valor = parsearPorcentaje(texto.trim());
                    if (valor != null) {
                        fila.setPorcentaje(valor);
                        mensajeError.setText("");
                        refrescarTablaYResumen();
                    }
                });
    }

    private Double parsearPorcentaje(String texto) {
        if (!texto.matches(FORMATO_PORCENTAJE)) {
            mensajeError.setText("Escribe un porcentaje válido, por ejemplo 40 o 33,5.");
            return null;
        }
        double valor = Double.parseDouble(texto.replace(',', '.'));
        if (valor <= 0 || valor >= 100) {
            mensajeError.setText("El porcentaje debe ser mayor que 0 y menor que 100.");
            return null;
        }
        return valor;
    }

    private void actualizarSelectorUsuarioLocal() {
        String seleccionAnterior = campoUsuarioLocal.getValue();
        campoUsuarioLocal.getItems().setAll(SIN_USUARIO_LOCAL);
        for (FilaParticipante f : filas) {
            campoUsuarioLocal.getItems().add(f.getNombre());
        }
        if (seleccionAnterior != null && campoUsuarioLocal.getItems().contains(seleccionAnterior)) {
            campoUsuarioLocal.setValue(seleccionAnterior);
        } else {
            campoUsuarioLocal.setValue(SIN_USUARIO_LOCAL);
        }
    }

    private void refrescarTablaYResumen() {
        tablaParticipantes.refresh();
        if (radioEquitativo.isSelected()) {
            if (filas.size() < 2) {
                etiquetaResumen.setText("Añade al menos 2 participantes.");
                etiquetaResumen.setTextFill(Color.web("#555555"));
            } else {
                String cuota = String.format(Locale.ROOT, "%.2f", 100.0 / filas.size()).replace('.', ',');
                etiquetaResumen.setText("Reparto equitativo: " + cuota + " % cada uno ("
                        + filas.size() + " participantes).");
                etiquetaResumen.setTextFill(Color.web("#27ae60"));
            }
            return;
        }

        double suma = filas.stream()
                .filter(f -> f.getPorcentaje() != null)
                .mapToDouble(FilaParticipante::getPorcentaje)
                .sum();
        boolean faltanPorcentajes = filas.stream().anyMatch(f -> f.getPorcentaje() == null);
        String sumaTexto = String.format(Locale.ROOT, "%.2f", suma).replace('.', ',');

        if (filas.size() >= 2 && !faltanPorcentajes && Math.abs(suma - 100.0) <= TOLERANCIA_PORCENTAJE) {
            etiquetaResumen.setText("Suma actual: " + sumaTexto + " % / 100,00 % (correcto).");
            etiquetaResumen.setTextFill(Color.web("#27ae60"));
        } else if (suma > 100.0 + TOLERANCIA_PORCENTAJE) {
            etiquetaResumen.setText("Suma actual: " + sumaTexto + " % / 100,00 % (supera el 100 %).");
            etiquetaResumen.setTextFill(Color.web("#c0392b"));
        } else {
            String extra = faltanPorcentajes ? " — haz doble clic en una fila para fijar su %." : "";
            etiquetaResumen.setText("Suma actual: " + sumaTexto + " % / 100,00 %" + extra);
            etiquetaResumen.setTextFill(Color.web("#555555"));
        }
    }

    @FXML
    private void guardar() {
        String nombreCuenta = campoNombre.getText().trim();
        if (nombreCuenta.isEmpty()) {
            mensajeError.setText("Escribe un nombre para la cuenta.");
            return;
        }
        if (filas.size() < 2) {
            mensajeError.setText("Una cuenta compartida necesita al menos 2 participantes.");
            return;
        }

        String seleccionado = campoUsuarioLocal.getValue();
        String usuarioLocal = (seleccionado == null || SIN_USUARIO_LOCAL.equals(seleccionado))
                ? null : seleccionado;

        try {
            if (radioEquitativo.isSelected()) {
                List<String> nombres = filas.stream().map(FilaParticipante::getNombre).toList();
                cuentaCreada = controlador.crearCuentaEquitativa(nombreCuenta, nombres, usuarioLocal);
            } else {
                Map<String, Double> porcentajes = new LinkedHashMap<>();
                double suma = 0.0;
                for (FilaParticipante f : filas) {
                    if (f.getPorcentaje() == null) {
                        mensajeError.setText("Falta el porcentaje de '" + f.getNombre()
                                + "'. Haz doble clic en su fila para introducirlo.");
                        return;
                    }
                    porcentajes.put(f.getNombre(), f.getPorcentaje());
                    suma += f.getPorcentaje();
                }
                if (Math.abs(suma - 100.0) > TOLERANCIA_PORCENTAJE) {
                    mensajeError.setText("Los porcentajes deben sumar exactamente 100 %.");
                    return;
                }
                cuentaCreada = controlador.crearCuentaPorPorcentajes(nombreCuenta, porcentajes, usuarioLocal);
            }
            cerrar();
        } catch (ElementoExistenteException e) {
            mensajeError.setText("Ya existe una cuenta compartida con ese nombre.");
        } catch (IllegalArgumentException e) {
            mensajeError.setText(e.getMessage());
        } catch (ErrorPersistenciaException e) {
            log.error("Error al crear la cuenta compartida", e);
            mensajeError.setText("No se ha podido guardar la cuenta compartida.");
        }
    }

    @FXML
    private void cerrar() {
        ((Stage) campoNombre.getScene().getWindow()).close();
    }
}