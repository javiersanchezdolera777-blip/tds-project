package tds.gastos.adapters.repository.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.negocio.modelo.Notificacion;

class NotificacionRepositorySQLiteImplTest {

    @TempDir
    Path directorioTemporal;

    private BaseDatosSQLite baseDatos;
    private NotificacionRepositorySQLiteImpl repositorio;
    private String url;

    private final LocalDateTime fecha =
            LocalDateTime.of(2027, 1, 2, 10, 30);

    @BeforeEach
    void setUp() throws Exception {

        url = "jdbc:sqlite:"
                + directorioTemporal.resolve("test.db");

        baseDatos = new BaseDatosSQLite(url);

        repositorio =
                new NotificacionRepositorySQLiteImpl(baseDatos);
    }

    @Test
    void getNotificacionesInicialmenteDevuelveListaVacia()
            throws Exception {

        assertTrue(repositorio.getNotificaciones().isEmpty());
    }

    @Test
    void addNotificacionAsignaIdYPersisteSusDatos()
            throws Exception {

        Notificacion notificacion = crearNotificacion(
                150.0,
                false);

        repositorio.addNotificacion(notificacion);

        assertNotNull(notificacion.getId());

        List<Notificacion> recuperadas =
                repositorio.getNotificaciones();

        assertEquals(1, recuperadas.size());

        Notificacion recuperada = recuperadas.get(0);

        assertEquals(notificacion.getId(), recuperada.getId());
        assertEquals(fecha, recuperada.getFecha());
        assertEquals("Límite mensual superado",
                recuperada.getDetalleAlerta());
        assertEquals(150.0, recuperada.getImporteAcumulado());
        assertFalse(recuperada.isLeida());
    }

    @Test
    void addNotificacionAsignaIdentificadoresConsecutivos()
            throws Exception {

        Notificacion primera = crearNotificacion(100.0, false);
        Notificacion segunda = crearNotificacion(200.0, false);

        repositorio.addNotificacion(primera);
        repositorio.addNotificacion(segunda);

        assertTrue(segunda.getId() > primera.getId());
    }

    @Test
    void getNotificacionesRecuperaTodasEnOrdenDeInsercion()
            throws Exception {

        Notificacion primera = crearNotificacion(100.0, false);
        Notificacion segunda = crearNotificacion(200.0, true);

        repositorio.addNotificacion(primera);
        repositorio.addNotificacion(segunda);

        List<Notificacion> recuperadas =
                repositorio.getNotificaciones();

        assertEquals(2, recuperadas.size());
        assertEquals(primera.getId(), recuperadas.get(0).getId());
        assertEquals(segunda.getId(), recuperadas.get(1).getId());
    }

    @Test
    void addNotificacionConEstadoLeidoLoConserva()
            throws Exception {

        Notificacion notificacion =
                crearNotificacion(125.0, true);

        repositorio.addNotificacion(notificacion);

        Notificacion recuperada =
                repositorio.getNotificaciones().get(0);

        assertTrue(recuperada.isLeida());
    }

    @Test
    void updateNotificacionPersisteElCambioDeLectura()
            throws Exception {

        Notificacion notificacion =
                crearNotificacion(150.0, false);

        repositorio.addNotificacion(notificacion);

        notificacion.marcarComoLeida();

        Notificacion resultado =
                repositorio.updateNotificacion(notificacion);

        assertSame(notificacion, resultado);

        Notificacion recuperada =
                repositorio.getNotificaciones().get(0);

        assertTrue(recuperada.isLeida());
    }

    @Test
    void updateNotificacionInexistenteLanzaExcepcion() {

        Notificacion inexistente = new Notificacion(
                999,
                fecha,
                "Alerta inexistente",
                300.0,
                true);

        assertThrows(
                ElementoNoEncontradoException.class,
                () -> repositorio.updateNotificacion(inexistente));
    }

    @Test
    void updateNotificacionSinIdLanzaExcepcion() {

        Notificacion sinId =
                crearNotificacion(100.0, true);

        assertThrows(
                ElementoNoEncontradoException.class,
                () -> repositorio.updateNotificacion(sinId));
    }

    @Test
    void notificacionesPersistenAlCrearOtroRepositorio()
            throws Exception {

        Notificacion notificacion =
                crearNotificacion(275.0, false);

        repositorio.addNotificacion(notificacion);

        BaseDatosSQLite nuevaBaseDatos =
                new BaseDatosSQLite(url);

        NotificacionRepositorySQLiteImpl nuevoRepositorio =
                new NotificacionRepositorySQLiteImpl(nuevaBaseDatos);

        List<Notificacion> recuperadas =
                nuevoRepositorio.getNotificaciones();

        assertEquals(1, recuperadas.size());
        assertEquals(notificacion.getId(),
                recuperadas.get(0).getId());
        assertEquals(275.0,
                recuperadas.get(0).getImporteAcumulado());
        assertFalse(recuperadas.get(0).isLeida());
    }

    private Notificacion crearNotificacion(
            double importe,
            boolean leida) {

        return new Notificacion(
                null,
                fecha,
                "Límite mensual superado",
                importe,
                leida);
    }
}