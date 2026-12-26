package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class GastoCompartidoTest {

    private final Categoria comida = new Categoria(1, "Alimentación", true);
    private final Participante raquel = new Participante("Raquel", 50.0);
    private final LocalDateTime fecha = LocalDateTime.of(2026, 12, 20, 14, 0);

    @Test
    void crearGastoCompartidoValido() {
        GastoCompartido g = new GastoCompartido(30.0, fecha, comida, "  Cena  ", raquel);
        assertEquals(30.0, g.getImporte(), 1e-6);
        assertEquals(fecha, g.getFecha());
        assertEquals(comida, g.getCategoria());
        assertEquals("Cena", g.getDescripcion());
        assertEquals(raquel, g.getPagador());
    }

    @Test
    void descripcionNulaSeNormalizaAVacia() {
        GastoCompartido g = new GastoCompartido(12.5, fecha, comida, null, raquel);
        assertEquals("", g.getDescripcion());
    }

    @Test
    void rechazaDatosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> new GastoCompartido(0.0, fecha, comida, raquel));
        assertThrows(IllegalArgumentException.class, () -> new GastoCompartido(-5.0, fecha, comida, raquel));
        assertThrows(NullPointerException.class, () -> new GastoCompartido(10.0, null, comida, raquel));
        assertThrows(NullPointerException.class, () -> new GastoCompartido(10.0, fecha, null, raquel));
        assertThrows(NullPointerException.class, () -> new GastoCompartido(10.0, fecha, comida, null));
    }

    @Test
    void igualdadBasadaEnId() {
        GastoCompartido sinId1 = new GastoCompartido(10.0, fecha, comida, raquel);
        GastoCompartido sinId2 = new GastoCompartido(10.0, fecha, comida, raquel);
        assertNotEquals(sinId1, sinId2);

        GastoCompartido conId1 = new GastoCompartido(7, 10.0, fecha, comida, "", raquel);
        GastoCompartido conId2 = new GastoCompartido(7, 25.0, fecha, comida, "Otra", raquel);
        assertEquals(conId1, conId2);
    }
}