package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AlertaTest {

    private final Categoria alimentacion =
            new Categoria(1, "Alimentación", true);

    @Test
    void crearAlertaGeneral() {
        Alerta alerta = new Alerta(
                500.0,
                PeriodicidadAlerta.SEMANAL,
                null
        );

        assertNull(alerta.getId());
        assertEquals(500.0, alerta.getLimite());
        assertEquals(PeriodicidadAlerta.SEMANAL,
                alerta.getPeriodicidad());
        assertNull(alerta.getCategoria());
    }

    @Test
    void crearAlertaAsociadaACategoria() {
        Alerta alerta = new Alerta(
                100.0,
                PeriodicidadAlerta.MENSUAL,
                alimentacion
        );

        assertEquals(100.0, alerta.getLimite());
        assertEquals(PeriodicidadAlerta.MENSUAL,
                alerta.getPeriodicidad());
        assertEquals(alimentacion, alerta.getCategoria());
    }

    @Test
    void crearAlertaConIdentificador() {
        Alerta alerta = new Alerta(
                10,
                200.0,
                PeriodicidadAlerta.MENSUAL,
                alimentacion
        );

        assertEquals(10, alerta.getId());
    }

    @Test
    void rechazaLimitesNoValidos() {
        assertThrows(IllegalArgumentException.class,
                () -> new Alerta(0, PeriodicidadAlerta.SEMANAL, null));

        assertThrows(IllegalArgumentException.class,
                () -> new Alerta(-10, PeriodicidadAlerta.SEMANAL, null));

        assertThrows(IllegalArgumentException.class,
                () -> new Alerta(Double.NaN, PeriodicidadAlerta.SEMANAL, null));

        assertThrows(IllegalArgumentException.class,
                () -> new Alerta(Double.POSITIVE_INFINITY,
                        PeriodicidadAlerta.SEMANAL, null));
    }

    @Test
    void rechazaPeriodicidadNula() {
        assertThrows(NullPointerException.class,
                () -> new Alerta(100, null, null));
    }

    @Test
    void rechazaIdentificadoresNoValidos() {
        assertThrows(IllegalArgumentException.class,
                () -> new Alerta(0, 100,
                        PeriodicidadAlerta.SEMANAL, null));

        assertThrows(IllegalArgumentException.class,
                () -> new Alerta(-1, 100,
                        PeriodicidadAlerta.SEMANAL, null));
    }

    @Test
    void permiteAsignarIdentificadorPositivo() {
        Alerta alerta = new Alerta(
                100,
                PeriodicidadAlerta.MENSUAL,
                null
        );

        alerta.setId(5);

        assertEquals(5, alerta.getId());
    }

    @Test
    void rechazaAsignarIdentificadorNoValido() {
        Alerta alerta = new Alerta(
                100,
                PeriodicidadAlerta.MENSUAL,
                null
        );

        assertThrows(NullPointerException.class,
                () -> alerta.setId(null));

        assertThrows(IllegalArgumentException.class,
                () -> alerta.setId(0));
    }
}