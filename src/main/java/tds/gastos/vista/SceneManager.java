package tds.gastos.vista;

import java.io.IOException;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import tds.gastos.App;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.modelo.GastoCompartido;

/**
 * Se encarga de cargar las vistas FXML y de la navegación entre ellas.
 */
public class SceneManager {

    private Stage stage;
    private Stage ventanaCuentas;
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

    /** Abre la ventana de gestión de cuentas compartidas y espera a que se cierre. */
    public void showCuentasCompartidas() {
        try {
            Parent root = crearLoader("VentanaCuentas").load();
            Stage ventana = new Stage();
            ventana.setTitle("Cuentas compartidas");
            ventana.initOwner(stage);
            ventana.initModality(Modality.WINDOW_MODAL);
            ventana.setMinWidth(860.0);
            ventana.setMinHeight(560.0);
            ventana.setScene(new Scene(root));

            ventanaCuentas = ventana;
            try {
                ventana.showAndWait();
            } finally {
                ventanaCuentas = null;
            }
        } catch (IOException e) {
            throw new RuntimeException("No se ha podido cargar VentanaCuentas", e);
        }
    }

    /** Abre el formulario para crear una cuenta compartida y devuelve la creada (o null si se cancela). */
    public CuentaCompartida showNuevaCuenta() {
        try {
            FXMLLoader loader = crearLoader("FormularioCuenta");
            Parent root = loader.load();
            FormularioCuentaController formulario = loader.getController();

            abrirModalFijo("Nueva cuenta compartida", root);
            return formulario.getCuentaCreada();
        } catch (IOException e) {
            throw new RuntimeException("No se ha podido cargar FormularioCuenta", e);
        }
    }

    /** Abre el formulario para registrar un gasto en una cuenta compartida. */
    public void showNuevoGastoCompartido(CuentaCompartida cuenta) {
        showFormularioGastoCompartido("Nuevo gasto compartido", cuenta, null);
    }

    /** Abre el formulario para editar un gasto existente de una cuenta compartida. */
    public void showEditarGastoCompartido(CuentaCompartida cuenta, GastoCompartido gasto) {
        showFormularioGastoCompartido("Editar gasto compartido", cuenta, gasto);
    }

    private void showFormularioGasto(String titulo, Gasto gasto) {
        try {
            FXMLLoader loader = crearLoader("FormularioGasto");
            Parent root = loader.load();
            if (gasto != null) {
                FormularioGastoController formulario = loader.getController();
                formulario.editar(gasto);
            }
            abrirModalFijo(titulo, root);
        } catch (IOException e) {
            throw new RuntimeException("No se ha podido cargar FormularioGasto", e);
        }
    }

    private void showFormularioGastoCompartido(String titulo, CuentaCompartida cuenta, GastoCompartido gasto) {
        try {
            FXMLLoader loader = crearLoader("FormularioGastoCompartido");
            Parent root = loader.load();
            FormularioGastoCompartidoController formulario = loader.getController();
            if (gasto == null) {
                formulario.inicializarParaCuenta(cuenta);
            } else {
                formulario.editar(cuenta, gasto);
            }
            abrirModalFijo(titulo, root);
        } catch (IOException e) {
            throw new RuntimeException("No se ha podido cargar FormularioGastoCompartido", e);
        }
    }

    private void abrirModalFijo(String titulo, Parent root) {
        Stage ventana = new Stage();
        ventana.setTitle(titulo);
        ventana.initOwner(ownerActual());
        ventana.initModality(Modality.WINDOW_MODAL);
        ventana.setResizable(false);
        ventana.setScene(new Scene(root));
        ventana.showAndWait();
    }

    private Stage ownerActual() {
        return (ventanaCuentas != null) ? ventanaCuentas : stage;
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
    
    public void showVentanaAlertas() {
        try {
            Parent root = crearLoader("VentanaAlertas").load();

            Stage ventana = new Stage();
            ventana.setTitle("Alertas y notificaciones");
            ventana.initOwner(stage);
            ventana.initModality(Modality.WINDOW_MODAL);
            ventana.setMinWidth(850.0);
            ventana.setMinHeight(550.0);
            ventana.setScene(new Scene(root));
            ventana.showAndWait();

        } catch (IOException e) {
            throw new RuntimeException(
                    "No se ha podido cargar VentanaAlertas", e);
        }
    }
    public void showImportarGastos() {
        try {
            Parent root= crearLoader("VentanaImportacion").load();
            Stage ventana = new Stage();
            ventana.setTitle("Importargastos");
            ventana.initOwner(stage);
            ventana.initModality(Modality.WINDOW_MODAL);
            ventana.setMinWidth(1000.0);
            ventana.setMinHeight(600.0);
            ventana.setScene(new Scene(root));
            ventana.showAndWait();

        } catch (IOException e) {
            throw new RuntimeException(
                    "No se ha podido cargar VentanaImportacion", e);
        }
    }
}