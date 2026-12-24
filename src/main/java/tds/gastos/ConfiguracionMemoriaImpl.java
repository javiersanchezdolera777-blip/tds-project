package tds.gastos;

import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.adapters.repository.impl.CategoriaRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.GastoRepositoryMemoriaImpl;
import tds.gastos.negocio.controladores.ControladorGastos;

/**
 * Configuración con repositorios en memoria, para ir probando sin base de datos.
 */
public class ConfiguracionMemoriaImpl extends Configuracion {

    private final ControladorGastos controladorGastos;

    public ConfiguracionMemoriaImpl() throws ErrorPersistenciaException {
        controladorGastos = new ControladorGastos(
                new GastoRepositoryMemoriaImpl(), new CategoriaRepositoryMemoriaImpl());
    }

    @Override
    public ControladorGastos getControladorGastos() {
        return controladorGastos;
    }
}
