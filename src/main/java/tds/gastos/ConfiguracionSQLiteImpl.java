package tds.gastos;

import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.adapters.repository.impl.AlertaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.BaseDatosSQLite;
import tds.gastos.adapters.repository.impl.CategoriaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.CuentaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.GastoRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.NotificacionRepositorySQLiteImpl;
import tds.gastos.negocio.controladores.ControladorAlertas;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.controladores.ControladorGastos;

public class ConfiguracionSQLiteImpl extends Configuracion {

    private final ControladorGastos controladorGastos;
    private final ControladorCuentas controladorCuentas;
    private final ControladorAlertas controladorAlertas;

    public ConfiguracionSQLiteImpl() throws ErrorPersistenciaException {
        BaseDatosSQLite baseDatos = new BaseDatosSQLite();

        controladorGastos = new ControladorGastos(
                new GastoRepositorySQLiteImpl(baseDatos),
                new CategoriaRepositorySQLiteImpl(baseDatos));

        controladorCuentas = new ControladorCuentas(
                new CuentaRepositorySQLiteImpl(baseDatos));

        controladorAlertas = new ControladorAlertas(
                new AlertaRepositorySQLiteImpl(baseDatos),
                new NotificacionRepositorySQLiteImpl(baseDatos),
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