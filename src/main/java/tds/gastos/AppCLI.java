package tds.gastos;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.cli.ConsolaGastos;

/**
 * Punto de entrada de la aplicación en modo línea de comandos (CLI).
 */
public class AppCLI {

    private static final Logger log = LogManager.getLogger();

    public static void main(String[] args) {
        try {
            Configuracion configuracion = new ConfiguracionSQLiteImpl();
            Configuracion.setInstancia(configuracion);

            ConsolaGastos consola = new ConsolaGastos(configuracion.getControladorGastos());
            consola.ejecutar();
        } catch (ErrorPersistenciaException e) {
            log.error("No se ha podido abrir la base de datos en modo CLI", e);
            System.err.println("Error: no se ha podido abrir la base de datos.");
        }
    }
}