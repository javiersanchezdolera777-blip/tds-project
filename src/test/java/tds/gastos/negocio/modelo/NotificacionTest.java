package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class NotificacionTest {
    private final LocalDateTime fecha = LocalDateTime.of(2026, 12, 26, 12, 30);

    private final String detalle = "Alerta mensual de alimentación superada";

    @Test
    void crearNotificacionNuevaEmpiezaSinLeer() {
        Notificacion notificacion = new Notificacion(fecha, detalle, 525.50);

        assertNull(notificacion.getId());
        assertEquals(fecha, notificacion.getFecha());
        assertEquals(detalle, notificacion.getDetalleAlerta());
        assertEquals(525.50, notificacion.getImporteAcumulado());
        assertFalse(notificacion.isLeida());
    }

    @Test
    void crearNotificacionNormalizaDetalle() {
        Notificacion notificacion =
                new Notificacion(fecha, "  " + detalle + "  ", 525.50);
        assertEquals(detalle,notificacion.getDetalleAlerta());
    }

    @Test
    void recuperarNotificacionPersistida() {
        Notificacion notificacion= new Notificacion(
                10,
                fecha,
                detalle,
                525.50,
                true
        );

        assertEquals(10, notificacion.getId());
        assertTrue(notificacion.isLeida());
        assertEquals(fecha,  notificacion.getFecha());
    }

    @Test
    void rechazaFechaNula() {
        assertThrows(NullPointerException.class,
                () -> new Notificacion( null, detalle, 100));
    }

    @Test
    void rechazaDetalleNuloOVacio() {
        assertThrows(NullPointerException.class,
                () -> new Notificacion(fecha,null, 100));

        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion(fecha, "", 100));

        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion(fecha,"   ", 100));
    }

    @Test
    void rechazaImporteAcumuladoNoValido() {
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion(fecha, detalle, 0));

        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion(fecha, detalle, -10));

        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion(fecha, detalle, Double.NaN));

        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion(fecha, detalle,
                        Double.POSITIVE_INFINITY));
    }

    @Test
    void rechazaIdentificadorNoValidoEnConstructor() {
        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion(
                        0, fecha, detalle, 100, false));

        assertThrows(IllegalArgumentException.class,
                () -> new Notificacion(
                        -1, fecha, detalle, 100, false));
    }

    @Test
    void marcarComoLeidaCambiaEstado() {
        Notificacion notificacion =
                new Notificacion(fecha, detalle, 525.50);

        assertFalse(notificacion.isLeida());

        notificacion.marcarComoLeida();

        assertTrue(notificacion.isLeida());
    }

    @Test
    void marcarComoLeidaVariasVecesNoProduceProblemas() {
        Notificacion notificacion =
                new Notificacion(fecha, detalle, 525.50);

        notificacion.marcarComoLeida();
        notificacion.marcarComoLeida();

        assertTrue(notificacion.isLeida());
    }

    @Test
    void permiteAsignarIdentificadorPositivo() {
        Notificacion notificacion =
                new Notificacion(fecha, detalle, 525.50);

        notificacion.setId(5);

        assertEquals(5, notificacion.getId());
    }

    @Test
    void rechazaIdentificadorNoValidoEnSetId() {
        Notificacion notificacion =
                new Notificacion(fecha, detalle, 525.50);

        assertThrows(NullPointerException.class,
                () -> notificacion.setId(null));

        assertThrows(IllegalArgumentException.class,
                () -> notificacion.setId(0));

        assertThrows(IllegalArgumentException.class,
                () -> notificacion.setId(-1));
    }
}