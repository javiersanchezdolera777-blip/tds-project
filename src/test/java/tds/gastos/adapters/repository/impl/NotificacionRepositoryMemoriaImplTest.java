package tds.gastos.adapters.repository.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.negocio.modelo.Notificacion;

class NotificacionRepositoryMemoriaImplTest {

    private NotificacionRepositoryMemoriaImpl repositorio;

    private final LocalDateTime fecha =
            LocalDateTime.of(2026,12, 30, 12, 0);

    @BeforeEach
    void setUp() {
        repositorio = new NotificacionRepositoryMemoriaImpl();
    }

    @Test
    void getNotificacionesInicialmenteDevuelveListaVacia() {
        assertTrue(repositorio.getNotificaciones().isEmpty());
    }

    @Test
    void addNotificacionAsignaIdYPermiteRecuperarla() {
        Notificacion notificacion = crearNotificacion(50.0);

        repositorio.addNotificacion(notificacion);

        assertEquals(Integer.valueOf(1), notificacion.getId());
        assertSame(notificacion,
                repositorio.getNotificaciones().get(0));
    }

    @Test
    void addNotificacionAsignaIdentificadoresConsecutivos() {
        Notificacion primera = crearNotificacion(50.0);
        Notificacion segunda = crearNotificacion(75.0);

        repositorio.addNotificacion(primera);
        repositorio.addNotificacion(segunda);

        assertEquals(Integer.valueOf(1), primera.getId());
        assertEquals(Integer.valueOf(2), segunda.getId());
    }

    @Test
    void getNotificacionesDevuelveListaNoModificable() {
        repositorio.addNotificacion(crearNotificacion(50.0));

        List<Notificacion> notificaciones =
                repositorio.getNotificaciones();

        assertThrows(
                UnsupportedOperationException.class,
                () -> notificaciones.add(crearNotificacion(80.0))
        );

        assertEquals(1, repositorio.getNotificaciones().size());
    }

    @Test
    void updateNotificacionActualizaElEstadoDeLectura()
            throws Exception {

        Notificacion original = crearNotificacion(50.0);
        repositorio.addNotificacion(original);

        Notificacion actualizada = new Notificacion(
                original.getId(),
                original.getFecha(),
                original.getDetalleAlerta(),
                original.getImporteAcumulado(),
                true
        );

        Notificacion resultado =
                repositorio.updateNotificacion(actualizada);

        assertSame(actualizada, resultado);
        assertSame(actualizada,
                repositorio.getNotificaciones().get(0));
        assertTrue(repositorio.getNotificaciones()
                .get(0).isLeida());
    }

    @Test
    void updateNotificacionInexistenteLanzaExcepcion() {
        Notificacion inexistente = new Notificacion(
                99,
                fecha,
                "Alerta mensual",
                120.0,
                true
        );

        assertThrows(
                ElementoNoEncontradoException.class,
                () -> repositorio.updateNotificacion(inexistente)
        );
    }

    private Notificacion crearNotificacion(double importe) {
        return new Notificacion(
                fecha,
                "Límite de gasto superado",
                importe
        );
    }
}