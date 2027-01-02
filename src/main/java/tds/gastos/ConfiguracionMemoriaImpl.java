package tds.gastos;

import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.adapters.repository.impl.AlertaRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.CategoriaRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.CuentaRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.GastoRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.NotificacionRepositoryMemoriaImpl;
import tds.gastos.negocio.controladores.ControladorAlertas;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.controladores.ControladorGastos;

public class ConfiguracionMemoriaImpl extends Configuracion {

    private final ControladorGastos controladorGastos;
    private final ControladorCuentas controladorCuentas;
    private final ControladorAlertas controladorAlertas;

    public ConfiguracionMemoriaImpl() throws ErrorPersistenciaException {
        controladorGastos = new ControladorGastos(
                new GastoRepositoryMemoriaImpl(),
                new CategoriaRepositoryMemoriaImpl());

        controladorCuentas = new ControladorCuentas(
                new CuentaRepositoryMemoriaImpl());

        controladorAlertas = new ControladorAlertas(
                new AlertaRepositoryMemoriaImpl(),
                new NotificacionRepositoryMemoriaImpl(),
                controladorGastos,
                controladorCuentas);
    }

    @Override
    public ControladorGastos getControladorGastos() {
        return controladorGastos;
    }

    @Override
    public ControladorCuentas getControladorCuentas() {
        return controladorCuentas;
    }

    @Override
    public ControladorAlertas getControladorAlertas() {
        return controladorAlertas;
    }
}