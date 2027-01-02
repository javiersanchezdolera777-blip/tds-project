package tds.gastos.negocio.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tds.gastos.adapters.importacion.ImportadorCSVBancoFactory;
import tds.gastos.adapters.importacion.ImportadorGastosFactory;
import tds.gastos.adapters.importacion.MovimientoImportado;
import tds.gastos.adapters.repository.impl.AlertaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.BaseDatosSQLite;
import tds.gastos.adapters.repository.impl.CategoriaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.CuentaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.GastoRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.NotificacionRepositorySQLiteImpl;
import tds.gastos.negocio.controladores.ControladorAlertas;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.Notificacion;
import tds.gastos.negocio.modelo.PeriodicidadAlerta;

class ServicioImportacionGastosSQLiteTest {

    @TempDir
    Path directorioTemporal;

    @Test
    void importacionCompletaPersisteGastosCompartidosYNotificaciones()
            throws Exception {

        String url = "jdbc:sqlite:"
                + directorioTemporal.resolve("integracion.db")
                        .toAbsolutePath();

        // Primera instancia: importar utilizando SQLite.
        Contexto contexto = crearContexto(url);

        Categoria comida =
                contexto.controladorGastos.crearCategoria("Comida");

        // El límite de 25 € debe superarse:
        // 15 € personales + 20 € proporcionales compartidos.
        contexto.controladorAlertas.crearAlerta(
                25.00,
                PeriodicidadAlerta.MENSUAL,
                comida);

        String csv = "Date,Account,Category,Subcategory,Note,"
                + "Payer,Amount,Currency\n"
                + "3/2/2022 10:11,Personal,con tarjeta,Comida,"
                + "Compra personal,Me,15.00,EUR\n"
                + "3/2/2022 10:11,Compartida 1,efectivo,Comida,"
                + "Compra compartida,Ana,60.00,EUR\n";

        Path fichero = directorioTemporal.resolve("integracion.csv");

        Files.writeString(
                fichero,
                csv,
                StandardCharsets.UTF_8);

        ImportadorGastosFactory factory =
                new ImportadorCSVBancoFactory();

        List<MovimientoImportado> movimientos =
                factory.importar(fichero);

        Map<String, List<String>> participantes = Map.of(
                "Compartida 1",
                List.of("Me", "Ana", "Luis"));

        int importados = contexto.servicio.importar(
                movimientos, participantes);

        assertEquals(2, importados);

        // Comprobar gastos personales.
        assertEquals(
                1,
                contexto.controladorGastos.getGastos().size());

        // Comprobar cuenta y gasto compartido.
        CuentaCompartida cuenta =
                contexto.controladorCuentas
                        .buscarPorNombre("Compartida 1")
                        .orElseThrow();

        assertEquals(3, cuenta.getParticipantes().size());
        assertEquals(1, cuenta.getGastos().size());

        assertEquals(
                "Ana",
                cuenta.getGastos().get(0)
                        .getPagador().getNombre());

        // La parte proporcional de Me debe ser 20 €.
        assertEquals(
                20.00,
                contexto.controladorCuentas
                        .getGastosProporcionalesUsuario()
                        .get(0).getImporte(),
                0.001);

        // Los 15 € personales + 20 € compartidos superan el límite.
        List<Notificacion> notificaciones =
                contexto.controladorAlertas.getNotificaciones();

        assertEquals(1, notificaciones.size());

        assertEquals(
                35.00,
                notificaciones.get(0).getImporteAcumulado(),
                0.001);

        Integer idNotificacion = notificaciones.get(0).getId();

        // Marcar como leída antes de cerrar la primera instancia.
        contexto.controladorAlertas.marcarComoLeida(idNotificacion);

        // Segunda instancia: simular el reinicio de la aplicación.
        Contexto contextoReabierto = crearContexto(url);

        assertEquals(
                1,
                contextoReabierto.controladorGastos
                        .getGastos().size());

        CuentaCompartida cuentaReabierta =
                contextoReabierto.controladorCuentas
                        .buscarPorNombre("Compartida 1")
                        .orElseThrow();

        assertEquals(1, cuentaReabierta.getGastos().size());
        assertEquals(3, cuentaReabierta.getParticipantes().size());

        assertEquals(
                1,
                contextoReabierto.controladorAlertas
                        .getAlertas().size());

        List<Notificacion> notificacionesReabiertas =
                contextoReabierto.controladorAlertas
                        .getNotificaciones();

        assertEquals(1, notificacionesReabiertas.size());
        assertTrue(notificacionesReabiertas.get(0).isLeida());

        assertEquals(
                35.00,
                notificacionesReabiertas.get(0)
                        .getImporteAcumulado(),
                0.001);
    }

    private Contexto crearContexto(String url) throws Exception {

        BaseDatosSQLite baseDatos = new BaseDatosSQLite(url);

        ControladorGastos controladorGastos =
                new ControladorGastos(
                        new GastoRepositorySQLiteImpl(baseDatos),
                        new CategoriaRepositorySQLiteImpl(baseDatos));

        ControladorCuentas controladorCuentas =
                new ControladorCuentas(
                        new CuentaRepositorySQLiteImpl(baseDatos));

        ControladorAlertas controladorAlertas =
                new ControladorAlertas(
                        new AlertaRepositorySQLiteImpl(baseDatos),
                        new NotificacionRepositorySQLiteImpl(baseDatos),
                        controladorGastos,
                        controladorCuentas);

        ServicioImportacionGastos servicio =
                new ServicioImportacionGastos(
                        controladorGastos,
                        controladorCuentas,
                        controladorAlertas);

        return new Contexto(
                controladorGastos,
                controladorCuentas,
                controladorAlertas,
                servicio);
    }

    private static class Contexto {

        private final ControladorGastos controladorGastos;
        private final ControladorCuentas controladorCuentas;
        private final ControladorAlertas controladorAlertas;
        private final ServicioImportacionGastos servicio;

        private Contexto(
                ControladorGastos controladorGastos,
                ControladorCuentas controladorCuentas,
                ControladorAlertas controladorAlertas,
                ServicioImportacionGastos servicio) {

            this.controladorGastos = controladorGastos;
            this.controladorCuentas = controladorCuentas;
            this.controladorAlertas = controladorAlertas;
            this.servicio = servicio;
        }
    }
}