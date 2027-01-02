package tds.gastos.negocio.estrategias.alertas;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class EstrategiaSemanalTest {

    private final EstrategiaSemanal estrategia =
            new EstrategiaSemanal();

    @Test
    void incluyeMovimientosDelLunesYDelDomingo() {
        LocalDate referencia = LocalDate.of(2026, 12, 30);

        assertTrue(estrategia.perteneceAlMismoPeriodo(
                LocalDate.of(2026, 12, 28), referencia));

        assertTrue(estrategia.perteneceAlMismoPeriodo(
                LocalDate.of(2027, 1, 3), referencia));
    }

    @Test
    void excluyeMovimientosDeLaSemanaAnteriorYSiguiente() {
        LocalDate referencia = LocalDate.of(2026, 12, 30);

        assertFalse(estrategia.perteneceAlMismoPeriodo(
                LocalDate.of(2026, 12, 27), referencia));

        assertFalse(estrategia.perteneceAlMismoPeriodo(
                LocalDate.of(2027, 1, 4), referencia));
    }

    @Test
    void incluyeMovimientosDelMismoPeriodo() {
        LocalDate referencia = LocalDate.of(2026, 12, 30);

        assertTrue(estrategia.perteneceAlMismoPeriodo(
                LocalDate.of(2026, 12, 29), referencia));
    }

    @Test
    void rechazaFechasNulas() {
        LocalDate fecha = LocalDate.of(2026, 12, 30);

        assertThrows(NullPointerException.class,
                () -> estrategia.perteneceAlMismoPeriodo(null, fecha));

        assertThrows(NullPointerException.class,
                () -> estrategia.perteneceAlMismoPeriodo(fecha, null));
    }
}