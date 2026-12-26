package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class MovimientoAlertaTest {

    private final Categoria categoria = new Categoria(1, "Alimentación", true);

    private final LocalDate fecha = LocalDate.of(2026,12, 26);

    @Test
    void crearMovimientoValido() {
        MovimientoAlerta movimiento =
                new MovimientoAlerta(fecha, 25.0, categoria);

        assertEquals(fecha, movimiento.getFecha());
        assertEquals(25.0, movimiento.getImporte());
        assertEquals(categoria, movimiento.getCategoria());
    }

    @Test
    void rechazaFechaNula() {
        assertThrows(NullPointerException.class,
                () -> new MovimientoAlerta(null, 25.0, categoria));
    }

    @Test
    void rechazaImportesNoValidos() {
        assertThrows(IllegalArgumentException.class,
                () -> new MovimientoAlerta(fecha, 0, categoria));

        assertThrows(IllegalArgumentException.class,
                () -> new MovimientoAlerta(fecha, -10, categoria));

        assertThrows(IllegalArgumentException.class,
                () -> new MovimientoAlerta(
                        fecha, Double.NaN, categoria));

        assertThrows(IllegalArgumentException.class,
                () -> new MovimientoAlerta(
                        fecha, Double.POSITIVE_INFINITY, categoria));
    }

    @Test
    void rechazaCategoriaNula() {
        assertThrows(NullPointerException.class,
                () -> new MovimientoAlerta(fecha, 25.0, null));
    }
}