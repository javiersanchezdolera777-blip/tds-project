package tds.gastos;

import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.adapters.repository.impl.BaseDatosSQLite;
import tds.gastos.adapters.repository.impl.CategoriaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.GastoRepositorySQLiteImpl;
import tds.gastos.negocio.controladores.ControladorGastos;

/**
 * Configuración real de la aplicación: los datos se guardan en SQLite.
 */
public class ConfiguracionSQLiteImpl extends Configuracion {

    private final ControladorGastos controladorGastos;

    public ConfiguracionSQLiteImpl() throws ErrorPersistenciaException {
        BaseDatosSQLite baseDatos = new BaseDatosSQLite();
        controladorGastos = new ControladorGastos(
                new GastoRepositorySQLiteImpl(baseDatos), new CategoriaRepositorySQLiteImpl(baseDatos));
    }

    @Override
    public ControladorGastos getControladorGastos() {
        return controladorGastos;
    }
}
