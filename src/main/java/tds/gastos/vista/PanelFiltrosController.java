package tds.gastos.vista;

import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import tds.gastos.Configuracion;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.FiltroGastos;

/**
 * Controlador del panel de filtros. Quien lo use escucha filtroProperty()
 * para enterarse de los cambios, así que sirve para la tabla y los gráficos.
 */
public class PanelFiltrosController {

    private static final Logger log = LogManager.getLogger();
    private static final Locale ESPANOL = Locale.of("es", "ES");

    @FXML private MenuButton menuMeses;
    @FXML private MenuButton menuCategorias;
    @FXML private DatePicker campoDesde;
    @FXML private DatePicker campoHasta;
    @FXML private Label mensajeError;

    private final ControladorGastos controlador = Configuracion.getInstancia().getControladorGastos();

    // La casilla de cada mes y de cada categoría, en el orden del menú
    private final Map<Month, CheckBox> casillasMeses = new LinkedHashMap<>();
    private final Map<Categoria, CheckBox> casillasCategorias = new LinkedHashMap<>();

    private final ReadOnlyObjectWrapper<FiltroGastos> filtro =
            new ReadOnlyObjectWrapper<>(FiltroGastos.sinFiltro());

    private boolean limpiando; // para no recalcular el filtro con cada casilla al limpiar

    @FXML
    private void initialize() {
        rellenarMenu(menuMeses, casillasMeses, List.of(Month.values()), Set.of());
        casillasMeses.forEach((mes, casilla) -> casilla.setText(nombreDe(mes)));
        actualizarCategorias();
        campoDesde.valueProperty().addListener((obs, antes, ahora) -> actualizarFiltro());
        campoHasta.valueProperty().addListener((obs, antes, ahora) -> actualizarFiltro());
    }

    public ReadOnlyObjectProperty<FiltroGastos> filtroProperty() {
        return filtro.getReadOnlyProperty();
    }

    /** Vuelve a leer las categorías, por si se ha creado alguna. Conserva las marcadas. */
    public void actualizarCategorias() {
        try {
            rellenarMenu(menuCategorias, casillasCategorias, controlador.getCategorias(),
                    marcadas(casillasCategorias));
        } catch (ErrorPersistenciaException e) {
            log.error("Error al leer las categorías", e);
            mensajeError.setText("No se han podido leer las categorías.");
        }
    }

    private <T> void rellenarMenu(MenuButton menu, Map<T, CheckBox> casillas, List<T> opciones,
            Collection<T> yaMarcadas) {
        casillas.clear();
        for (T opcion : opciones) {
            CheckBox casilla = new CheckBox(opcion.toString());
            casilla.setSelected(yaMarcadas.contains(opcion));
            casilla.selectedProperty().addListener((obs, antes, ahora) -> actualizarFiltro());
            casillas.put(opcion, casilla);
        }
        // false: el menú sigue abierto al marcar, para poder elegir varias
        menu.getItems().setAll(casillas.values().stream()
                .map(casilla -> new CustomMenuItem(casilla, false))
                .toList());
    }

    private <T> List<T> marcadas(Map<T, CheckBox> casillas) {
        return casillas.entrySet().stream()
                .filter(entrada -> entrada.getValue().isSelected())
                .map(Map.Entry::getKey)
                .toList();
    }

    private void actualizarFiltro() {
        if (limpiando) {
            return;
        }
        List<Month> meses = marcadas(casillasMeses);
        List<Categoria> categorias = marcadas(casillasCategorias);
        menuMeses.setText(titulo("Meses", meses));
        menuCategorias.setText(titulo("Categorías", categorias));

        LocalDate desde = campoDesde.getValue();
        LocalDate hasta = campoHasta.getValue();
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            // Se queda el último filtro válido hasta que se corrija
            mensajeError.setText("«Desde» no puede ser posterior a «Hasta».");
            return;
        }
        mensajeError.setText("");
        filtro.set(new FiltroGastos(meses, desde, hasta, categorias));
    }

    @FXML
    private void quitarFiltros() {
        limpiando = true;
        casillasMeses.values().forEach(casilla -> casilla.setSelected(false));
        casillasCategorias.values().forEach(casilla -> casilla.setSelected(false));
        campoDesde.setValue(null);
        campoHasta.setValue(null);
        limpiando = false;
        actualizarFiltro();
    }

    private String titulo(String nombre, List<?> elegidos) {
        return elegidos.isEmpty() ? nombre : nombre + " (" + elegidos.size() + ")";
    }

    private String nombreDe(Month mes) {
        String nombre = mes.getDisplayName(TextStyle.FULL_STANDALONE, ESPANOL);
        return nombre.substring(0, 1).toUpperCase(ESPANOL) + nombre.substring(1);
    }
}
