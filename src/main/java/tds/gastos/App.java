package tds.gastos;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.application.Application;
import javafx.stage.Stage;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.vista.Dialogos;

public class App extends Application {

    private static final Logger log = LogManager.getLogger();

    @Override
    public void start(Stage stage) {
        try {
            // Para probar sin base de datos: new ConfiguracionMemoriaImpl()
            Configuracion configuracion = new ConfiguracionSQLiteImpl();
            Configuracion.setInstancia(configuracion);

            configuracion.getSceneManager().inicializar(stage);
            configuracion.getSceneManager().showVentanaPrincipal();
        } catch (ErrorPersistenciaException e) {
            log.error("No se ha podido abrir la base de datos", e);
            Dialogos.mostrarError("No se ha podido abrir la base de datos.");
        }
    }

    public static void main(String[] args) {
        if (args.length > 0 && "--cli".equalsIgnoreCase(args[0])) {
            AppCLI.main(args);
            return;
        }
        launch(args);
    }
}
