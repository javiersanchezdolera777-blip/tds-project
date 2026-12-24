package tds.gastos.vista;

import java.util.List;
import java.util.Map;

import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import tds.gastos.negocio.modelo.Categoria;

/**
 * Controlador del panel de gráficos. Solo dibuja los totales que le pasan.
 */
public class PanelGraficosController {

    @FXML private HBox graficos;
    @FXML private BarChart<String, Number> graficoBarras;
    @FXML private PieChart graficoCircular;
    @FXML private Label avisoVacio;

    /** Dibuja el total gastado en cada categoría, en el orden del mapa. */
    public void mostrar(Map<Categoria, Double> totales) {
        graficos.setVisible(!totales.isEmpty());
        avisoVacio.setVisible(totales.isEmpty());

        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        totales.forEach((categoria, total) ->
                serie.getData().add(new XYChart.Data<>(categoria.getNombre(), total)));
        graficoBarras.getData().setAll(List.of(serie));

        double suma = totales.values().stream().mapToDouble(Double::doubleValue).sum();
        graficoCircular.getData().setAll(totales.entrySet().stream()
                .map(e -> new PieChart.Data(etiqueta(e.getKey(), e.getValue(), suma), e.getValue()))
                .toList());
    }

    private String etiqueta(Categoria categoria, double total, double suma) {
        return String.format("%s: %.2f € (%.0f %%)", categoria.getNombre(), total, 100 * total / suma);
    }
}
