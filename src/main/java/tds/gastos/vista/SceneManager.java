package tds.gastos.vista;

import java.io.IOException;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tds.gastos.App;
import tds.gastos.negocio.modelo.Gasto;

/**
 * Se encarga de cargar las vistas FXML y de la navegación entre ellas.
 */
public class SceneManager {

    private Stage stage;
    private Scene escenaActual;

    public void inicializar(Stage stage) {
        this.stage = stage;
        stage.setTitle("Gestión de Gastos");
    }

    public void showVentanaPrincipal() {
        cargarYMostrar("VentanaPrincipal");
    }

    /** Abre el formulario vacío y espera a que se cierre. */
    public void showNuevoGasto() {
        showFormularioGasto("Nuevo gasto", null);
    }

    /** Abre el formulario con los datos del gasto y espera a que se cierre. */
    public void showEditarGasto(Gasto gasto) {
        showFormularioGasto("Editar gasto", gasto);
    }

    private void showFormularioGasto(String titulo, Gasto gasto) {
        try {
            FXMLLoader loader = crearLoader("FormularioGasto");
            Parent root = loader.load();
            if (gasto != null) {
                FormularioGastoController formulario = loader.getController();
                formulario.editar(gasto);
            }

            // Ventana modal: no deja tocar la principal hasta que se cierra
            Stage ventana = new Stage();
            ventana.setTitle(titulo);
            ventana.initOwner(stage);
            ventana.initModality(Modality.WINDOW_MODAL);
            ventana.setResizable(false);
            ventana.setScene(new Scene(root));
            ventana.showAndWait();
        } catch (IOException e) {
            throw new RuntimeException("No se ha podido cargar FormularioGasto", e);
        }
    }

    private void cargarYMostrar(String fxml) {
        try {
            Parent root = crearLoader(fxml).load();
            if (escenaActual == null) {
                // Primera vez: se crea la escena y se muestra la ventana
                escenaActual = new Scene(root);
                stage.setScene(escenaActual);
                stage.show();
            } else {
                // Las siguientes veces solo se cambia el contenido
                escenaActual.setRoot(root);
            }
        } catch (IOException e) {
            throw new RuntimeException("No se ha podido cargar " + fxml, e);
        }
    }

    private FXMLLoader crearLoader(String fxml) {
        // Busca el fichero en src/main/resources/tds/gastos/
        return new FXMLLoader(App.class.getResource(fxml + ".fxml"));
    }
}
