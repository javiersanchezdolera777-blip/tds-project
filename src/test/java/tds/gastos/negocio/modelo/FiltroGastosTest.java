package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class FiltroGastosTest {

    private static final Categoria TRANSPORTE = new Categoria("Transporte");
    private static final Categoria COMIDA = new Categoria("Comida");

    private static Gasto gasto(int mes, int dia, Categoria categoria) {
        return new Gasto(10, LocalDateTime.of(2026, mes, dia, 23, 30), categoria);
    }

    @Test
    void sinFiltroPasanTodos() {
        FiltroGastos filtro = FiltroGastos.sinFiltro();

        assertTrue(filtro.estaVacio());
        assertTrue(filtro.cumple(gasto(1, 1, COMIDA)));
    }

    @Test
    void filtraPorVariosMeses() {
        FiltroGastos filtro = new FiltroGastos(Set.of(Month.JULY, Month.AUGUST), null, null, Set.of());

        assertFalse(filtro.estaVacio());
        assertTrue(filtro.cumple(gasto(7, 1, COMIDA)));
        assertTrue(filtro.cumple(gasto(8, 31, COMIDA)));
        assertFalse(filtro.cumple(gasto(9, 1, COMIDA)));
    }

    @Test
    void elIntervaloIncluyeElPrimerYElUltimoDia() {
        FiltroGastos filtro = new FiltroGastos(Set.of(),
                LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 20), Set.of());

        assertFalse(filtro.cumple(gasto(5, 9, COMIDA)));
        assertTrue(filtro.cumple(gasto(5, 10, COMIDA)));
        assertTrue(filtro.cumple(gasto(5, 20, COMIDA)));
        assertFalse(filtro.cumple(gasto(5, 21, COMIDA)));
    }

    @Test
    void elIntervaloPuedeTenerSoloUnExtremo() {
        FiltroGastos desdeMayo = new FiltroGastos(Set.of(), LocalDate.of(2026, 5, 1), null, Set.of());

        assertTrue(desdeMayo.cumple(gasto(12, 1, COMIDA)));
        assertFalse(desdeMayo.cumple(gasto(4, 30, COMIDA)));
    }

    @Test
    void filtraPorVariasCategorias() {
        FiltroGastos filtro = new FiltroGastos(Set.of(), null, null, List.of(TRANSPORTE, COMIDA));

        assertTrue(filtro.cumple(gasto(1, 1, TRANSPORTE)));
        assertTrue(filtro.cumple(gasto(1, 1, COMIDA)));
        assertFalse(filtro.cumple(gasto(1, 1, new Categoria("Ocio"))));
    }

    @Test
    void combinadoTieneQueCumplirTodo() {
        // El ejemplo del enunciado: transporte en julio y agosto
        FiltroGastos filtro = new FiltroGastos(Set.of(Month.JULY, Month.AUGUST), null, null, Set.of(TRANSPORTE));

        assertTrue(filtro.cumple(gasto(7, 15, TRANSPORTE)));
        assertFalse(filtro.cumple(gasto(7, 15, COMIDA)));
        assertFalse(filtro.cumple(gasto(6, 15, TRANSPORTE)));
    }

    @Test
    void noAceptaUnIntervaloAlReves() {
        assertThrows(IllegalArgumentException.class, () -> new FiltroGastos(Set.of(),
                LocalDate.of(2026, 5, 2), LocalDate.of(2026, 5, 1), Set.of()));
    }
}
