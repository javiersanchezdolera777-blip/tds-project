package tds.gastos.negocio.estrategias.alertas;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class EstrategiaMensualTest {

    private final EstrategiaMensual estrategia = new EstrategiaMensual();

    @Test
    void incluyePrimerYUltimoDiaDelMismoMes() {
        LocalDate referencia = LocalDate.of(2026, 12, 15);

        assertTrue(estrategia.perteneceAlMismoPeriodo(
                LocalDate.of(2026, 12, 1), referencia));

        assertTrue(estrategia.perteneceAlMismoPeriodo(
                LocalDate.of(2026, 12, 31), referencia));
    }

    @Test
    void excluyeFechasDeMesesAnteriorYSiguiente() {
        LocalDate referencia = LocalDate.of(2026, 12, 15);

        assertFalse(estrategia.perteneceAlMismoPeriodo(
                LocalDate.of(2026, 11, 30), referencia));

        assertFalse(estrategia.perteneceAlMismoPeriodo(
                LocalDate.of(2027, 1, 1), referencia));
    }

    @Test
    void distingueMismoMesEnAnosDiferentes() {
        LocalDate referencia = LocalDate.of(2026, 12, 15);

        assertFalse(estrategia.perteneceAlMismoPeriodo(
                LocalDate.of(2027, 12, 15), referencia));
    }

    @Test
    void funcionaCorrectamenteConAnosBisiestos() {
        LocalDate referencia = LocalDate.of(2028, 2, 1);

        assertTrue(estrategia.perteneceAlMismoPeriodo(
                LocalDate.of(2028, 2, 29), referencia));

        assertFalse(estrategia.perteneceAlMismoPeriodo(
                LocalDate.of(2028, 3, 1), referencia));
    }

    @Test
    void rechazaFechasNulas() {
        LocalDate fecha = LocalDate.of(2026, 12, 15);

        assertThrows(NullPointerException.class,
                () -> estrategia.perteneceAlMismoPeriodo(
                        null, fecha));

        assertThrows(NullPointerException.class,
                () -> estrategia.perteneceAlMismoPeriodo(
                        fecha, null));
    }
}