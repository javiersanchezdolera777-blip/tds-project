package tds.gastos.adapters.repository.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.negocio.modelo.Alerta;
import tds.gastos.negocio.modelo.PeriodicidadAlerta;

class AlertaRepositoryMemoriaImplTest {

    private AlertaRepositoryMemoriaImpl repositorio;

    @BeforeEach
    void setUp() {
        repositorio = new AlertaRepositoryMemoriaImpl();
    }

    @Test
    void getAlertasInicialmenteDevuelveListaVacia() {
        assertTrue(repositorio.getAlertas().isEmpty());
    }

    @Test
    void addAlertaAsignaIdYPermiteRecuperarla() throws Exception {
        Alerta alerta = crearAlerta(100);

        repositorio.addAlerta(alerta);

        assertEquals(Integer.valueOf(1), alerta.getId());
        assertSame(alerta, repositorio.findById(alerta.getId()));
    }

    @Test
    void addAlertaAsignaIdentificadoresConsecutivos() {
        Alerta primera = crearAlerta(100);
        Alerta segunda = crearAlerta(200);

        repositorio.addAlerta(primera);
        repositorio.addAlerta(segunda);

        assertEquals(Integer.valueOf(1), primera.getId());
        assertEquals(Integer.valueOf(2), segunda.getId());
    }

    @Test
    void findByIdLanzaExcepcionCuandoNoExiste() {
        assertThrows(
                ElementoNoEncontradoException.class,
                () -> repositorio.findById(99)
        );
    }

    @Test
    void getAlertasDevuelveTodasLasAlertas() {
        repositorio.addAlerta(crearAlerta(100));
        repositorio.addAlerta(crearAlerta(200));

        List<Alerta> alertas = repositorio.getAlertas();

        assertEquals(2, alertas.size());

        assertThrows(
                UnsupportedOperationException.class,
                () -> alertas.add(crearAlerta(300))
        );

        assertEquals(2, repositorio.getAlertas().size());
    }

    @Test
    void removeAlertaEliminaLaAlerta() throws Exception {
        Alerta alerta = crearAlerta(100);
        repositorio.addAlerta(alerta);

        repositorio.removeAlerta(alerta);

        assertTrue(repositorio.getAlertas().isEmpty());
        assertThrows(
                ElementoNoEncontradoException.class,
                () -> repositorio.findById(alerta.getId())
        );
    }

    @Test
    void removeAlertaLanzaExcepcionCuandoNoExiste() {
        Alerta alerta = crearAlerta(100);

        assertThrows(
                ElementoNoEncontradoException.class,
                () -> repositorio.removeAlerta(alerta)
        );
    }

    private Alerta crearAlerta(double limite) {
        return new Alerta(
                limite,
                PeriodicidadAlerta.SEMANAL,
                null
        );
    }
}