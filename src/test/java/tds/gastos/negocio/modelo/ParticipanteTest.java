package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ParticipanteTest {

    @Test
    void crearParticipanteValidoNormalizaNombre() {
        Participante p = new Participante("  Raquel  ", 40.0, true);
        assertEquals("Raquel", p.getNombre());
        assertEquals(40.0, p.getPorcentaje(), 1e-6);
        assertTrue(p.isUsuarioLocal());
        assertEquals("Raquel", p.toString());
    }

    @Test
    void igualdadIgnoraMayusculasYEspacios() {
        Participante p1 = new Participante("Luis", 50.0);
        Participante p2 = new Participante("  luis ", 30.0);
        assertEquals(p1, p2);
        assertEquals(p1.hashCode(), p2.hashCode());
    }

    @Test
    void rechazaDatosInvalidos() {
        assertThrows(NullPointerException.class, () -> new Participante(null, 50.0));
        assertThrows(IllegalArgumentException.class, () -> new Participante("   ", 50.0));
        assertThrows(IllegalArgumentException.class, () -> new Participante("Ana", 0.0));
        assertThrows(IllegalArgumentException.class, () -> new Participante("Ana", -10.0));
        assertThrows(IllegalArgumentException.class, () -> new Participante("Ana", 100.0));
        assertThrows(IllegalArgumentException.class, () -> new Participante("Ana", Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new Participante(0, "Ana", 50.0, false));
    }

    @Test
    void setIdValidaPositivo() {
        Participante p = new Participante("María", 50.0);
        assertFalse(p.isUsuarioLocal());
        p.setId(5);
        assertEquals(5, p.getId());
        assertThrows(IllegalArgumentException.class, () -> p.setId(-1));
    }
}