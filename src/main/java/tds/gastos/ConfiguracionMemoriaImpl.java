package tds.gastos;

import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.adapters.repository.impl.CategoriaRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.CuentaRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.GastoRepositoryMemoriaImpl;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.controladores.ControladorGastos;

/**
 * Configuración con repositorios en memoria, para ir probando sin base de datos.
 */
public class ConfiguracionMemoriaImpl extends Configuracion {

    private final ControladorGastos controladorGastos;
    private final ControladorCuentas controladorCuentas;

    public ConfiguracionMemoriaImpl() throws ErrorPersistenciaException {
        controladorGastos = new ControladorGastos(
                new GastoRepositoryMemoriaImpl(), new CategoriaRepositoryMemoriaImpl());
        controladorCuentas = new ControladorCuentas(new CuentaRepositoryMemoriaImpl());
    }

    @Override
    public ControladorGastos getControladorGastos() {
        return controladorGastos;
    }

    @Override
    public ControladorCuentas getControladorCuentas() {
        return controladorCuentas;
    }
}