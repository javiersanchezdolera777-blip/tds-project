package tds.gastos;

import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.controladores.ControladorAlertas;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.vista.SceneManager;

/**
 * Guarda los objetos compartidos de la aplicación (controladores, SceneManager...).
 * Se accede desde cualquier sitio con Configuracion.getInstancia().
 */
public abstract class Configuracion {

    private static Configuracion instancia;

    private final SceneManager sceneManager = new SceneManager();

    // Solo se llama desde App al arrancar
    static void setInstancia(Configuracion impl) {
        instancia = impl;
    }

    public static Configuracion getInstancia() {
        return instancia;
    }

    public SceneManager getSceneManager() {
        return sceneManager;
    }

    // Cada configuración crea el controlador con sus propios repositorios
    public abstract ControladorGastos getControladorGastos();
    public abstract ControladorCuentas getControladorCuentas();
    public abstract ControladorAlertas getControladorAlertas();

}
