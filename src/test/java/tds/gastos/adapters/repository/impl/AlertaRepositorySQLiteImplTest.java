package tds.gastos.adapters.repository.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.negocio.modelo.Alerta;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.PeriodicidadAlerta;

class AlertaRepositorySQLiteImplTest {

    @TempDir
    Path directorioTemporal;
    private BaseDatosSQLite baseDatos;
    private AlertaRepositorySQLiteImpl repositorio;
    private CategoriaRepositorySQLiteImpl categoriaRepository;
    private Categoria categoria;

    @BeforeEach
    void setUp() throws Exception {
        String url = "jdbc:sqlite:" + directorioTemporal.resolve("test.db");

        baseDatos = new BaseDatosSQLite(url);
        repositorio = new AlertaRepositorySQLiteImpl(baseDatos);
        categoriaRepository = new CategoriaRepositorySQLiteImpl(baseDatos);
        categoria = new Categoria(null, "Alimentación", false);
        categoriaRepository.addCategoria(categoria);
    }

    @Test
    void getAlertasInicialmenteDevuelveListaVacia() throws Exception {

        assertTrue(repositorio.getAlertas().isEmpty());
    }

    @Test
    void addAlertaSinCategoriaGuardaAlertaYAsignaId() throws Exception {

        Alerta alerta = new Alerta(
                500.0,
                PeriodicidadAlerta.SEMANAL,
                null
        );

        repositorio.addAlerta(alerta);
        assertNotNull(alerta.getId());
        Alerta recuperada = repositorio.findById(alerta.getId());
        assertEquals(500.0, recuperada.getLimite());
        assertEquals(PeriodicidadAlerta.SEMANAL,
                recuperada.getPeriodicidad());
        assertNull(recuperada.getCategoria());
    }

    @Test
    void addAlertaConCategoriaRecuperaLaCategoria() throws Exception {

        Alerta alerta = new Alerta(
                150.0,
                PeriodicidadAlerta.MENSUAL,
                categoria
        );

        repositorio.addAlerta(alerta);

        Alerta recuperada = repositorio.findById(alerta.getId());

        assertEquals(150.0, recuperada.getLimite());
        assertEquals(PeriodicidadAlerta.MENSUAL,
                recuperada.getPeriodicidad());

        assertNotNull(recuperada.getCategoria());
        assertEquals(categoria.getId(),
                recuperada.getCategoria().getId());
        assertEquals(categoria.getNombre(),
                recuperada.getCategoria().getNombre());
        assertEquals(categoria.isPredefinida(),
                recuperada.getCategoria().isPredefinida());
    }

    @Test
    void getAlertasRecuperaTodasLasAlertas() throws Exception {

        Alerta primera = new Alerta(
                100.0,
                PeriodicidadAlerta.SEMANAL,
                null
        );

        Alerta segunda = new Alerta(
                300.0,
                PeriodicidadAlerta.MENSUAL,
                categoria
        );

        repositorio.addAlerta(primera);
        repositorio.addAlerta(segunda);

        List<Alerta> alertas = repositorio.getAlertas();

        assertEquals(2, alertas.size());
        assertEquals(primera.getId(), alertas.get(0).getId());
        assertEquals(segunda.getId(), alertas.get(1).getId());
    }

    @Test
    void findByIdLanzaExcepcionCuandoNoExiste() {

        assertThrows(
                ElementoNoEncontradoException.class,
                () -> repositorio.findById(999)
        );
    }

    @Test
    void findByIdLanzaExcepcionCuandoIdEsNulo() {

        assertThrows(
                ElementoNoEncontradoException.class,
                () -> repositorio.findById(null)
        );
    }

    @Test
    void removeAlertaEliminaLaAlerta() throws Exception {

        Alerta alerta = new Alerta(
                200.0,
                PeriodicidadAlerta.MENSUAL,
                null
        );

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

        Alerta inexistente = new Alerta(
                200.0,
                PeriodicidadAlerta.MENSUAL,
                null
        );

        inexistente.setId(999);

        assertThrows(
                ElementoNoEncontradoException.class,
                () -> repositorio.removeAlerta(inexistente)
        );
    }

    @Test
    void addAlertaRechazaCategoriaSinPersistir() {

        Categoria categoriaNueva =
                new Categoria("Deporte", false);

        Alerta alerta = new Alerta(
                100.0,
                PeriodicidadAlerta.MENSUAL,
                categoriaNueva
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> repositorio.addAlerta(alerta)
        );
    }

    @Test
    void alertaPersisteAlCrearOtraInstanciaDelRepositorio()
            throws Exception {

        Alerta alerta = new Alerta(
                250.0,
                PeriodicidadAlerta.MENSUAL,
                categoria
        );

        repositorio.addAlerta(alerta);

        AlertaRepositorySQLiteImpl nuevoRepositorio =
                new AlertaRepositorySQLiteImpl(
                        new BaseDatosSQLite(
                                "jdbc:sqlite:"
                                        + directorioTemporal.resolve("test.db")
                        )
                );

        Alerta recuperada =
                nuevoRepositorio.findById(alerta.getId());

        assertEquals(alerta.getId(), recuperada.getId());
        assertEquals(alerta.getLimite(), recuperada.getLimite());
        assertEquals(alerta.getPeriodicidad(),
                recuperada.getPeriodicidad());
        assertEquals(alerta.getCategoria().getId(),
                recuperada.getCategoria().getId());
    }
}