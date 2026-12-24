package tds.gastos.negocio.controladores;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.impl.BaseDatosSQLite;
import tds.gastos.adapters.repository.impl.CategoriaRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.CategoriaRepositorySQLiteImpl;
import tds.gastos.adapters.repository.impl.GastoRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.GastoRepositorySQLiteImpl;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.FiltroGastos;
import tds.gastos.negocio.modelo.Gasto;

class ControladorGastosTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 20, 10, 30);

    @TempDir
    Path directorioTemporal;

    private ControladorGastos controlador;
    private Categoria categoria;

    @BeforeEach
    void setUp() throws Exception {
        controlador = new ControladorGastos(new GastoRepositoryMemoriaImpl(), new CategoriaRepositoryMemoriaImpl());
        categoria = controlador.getCategorias().get(0);
    }

    @Test
    void alEmpezarExistenLasCategoriasPredefinidas() throws Exception {
        List<Categoria> categorias = controlador.getCategorias();

        assertEquals(List.of("Alimentación", "Entretenimiento", "Transporte"),
                categorias.stream().map(Categoria::getNombre).toList());
        assertTrue(categorias.stream().allMatch(Categoria::isPredefinida));
    }

    @Test
    void registrarGastoLoGuarda() throws Exception {
        Gasto gasto = controlador.registrarGasto(12.5, FECHA, categoria, "Compra");

        assertNotNull(gasto.getId());
        assertEquals(List.of(gasto), controlador.getGastos());
    }

    @Test
    void registrarGastoConImporteNoValidoNoGuardaNada() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> controlador.registrarGasto(0, FECHA, categoria, ""));

        assertTrue(controlador.getGastos().isEmpty());
    }

    @Test
    void getGastosDevuelvePrimeroElMasReciente() throws Exception {
        Gasto antiguo = controlador.registrarGasto(1, FECHA.minusDays(3), categoria, "");
        Gasto reciente = controlador.registrarGasto(2, FECHA, categoria, "");

        assertEquals(List.of(reciente, antiguo), controlador.getGastos());
    }

    @Test
    void getGastosConFiltroDevuelveSoloLosQueLoCumplen() throws Exception {
        Categoria transporte = controlador.getCategorias().get(2);
        controlador.registrarGasto(1, FECHA, categoria, "");
        Gasto metro = controlador.registrarGasto(2, FECHA, transporte, "Metro");

        FiltroGastos filtro = new FiltroGastos(Set.of(), null, null, Set.of(transporte));

        assertEquals(List.of(metro), controlador.getGastos(filtro));
        assertEquals(2, controlador.getGastos(FiltroGastos.sinFiltro()).size());
    }

    @Test
    void getTotalPorCategoriaSumaYOrdenaDeMayorAMenor() throws Exception {
        Categoria transporte = controlador.getCategorias().get(2);
        controlador.registrarGasto(10, FECHA, categoria, "");
        controlador.registrarGasto(20, FECHA, transporte, "");
        controlador.registrarGasto(5.5, FECHA, transporte, "");

        Map<Categoria, Double> totales = controlador.getTotalPorCategoria(FiltroGastos.sinFiltro());

        assertEquals(List.of(transporte, categoria), List.copyOf(totales.keySet()));
        assertEquals(25.5, totales.get(transporte), 0.001);
        assertEquals(10, totales.get(categoria), 0.001);
    }

    @Test
    void getTotalPorCategoriaRespetaElFiltro() throws Exception {
        Categoria transporte = controlador.getCategorias().get(2);
        controlador.registrarGasto(10, FECHA, categoria, "");
        controlador.registrarGasto(20, FECHA, transporte, "");

        FiltroGastos filtro = new FiltroGastos(Set.of(), null, null, Set.of(categoria));

        assertEquals(Map.of(categoria, 10.0), controlador.getTotalPorCategoria(filtro));
    }

    @Test
    void modificarGastoCambiaSusDatos() throws Exception {
        Integer id = controlador.registrarGasto(10, FECHA, categoria, "Antes").getId();

        controlador.modificarGasto(id, 20, FECHA.plusDays(1), categoria, "Después");

        Gasto modificado = controlador.getGasto(id);
        assertEquals(20, modificado.getImporte());
        assertEquals(FECHA.plusDays(1), modificado.getFecha());
        assertEquals("Después", modificado.getDescripcion());
        assertEquals(1, controlador.getGastos().size());
    }

    @Test
    void modificarConDatosNoValidosDejaElGastoComoEstaba() throws Exception {
        Integer id = controlador.registrarGasto(10, FECHA, categoria, "").getId();

        assertThrows(IllegalArgumentException.class,
                () -> controlador.modificarGasto(id, -5, FECHA, categoria, ""));

        assertEquals(10, controlador.getGasto(id).getImporte());
    }

    @Test
    void borrarGastoLoElimina() throws Exception {
        Integer id = controlador.registrarGasto(10, FECHA, categoria, "").getId();

        controlador.borrarGasto(id);

        assertTrue(controlador.getGastos().isEmpty());
    }

    @Test
    void modificarOBorrarUnGastoQueNoExisteLanzaExcepcion() {
        assertThrows(ElementoNoEncontradoException.class,
                () -> controlador.modificarGasto(99, 10, FECHA, categoria, ""));
        assertThrows(ElementoNoEncontradoException.class, () -> controlador.borrarGasto(99));
    }

    @Test
    void noSePuedeRepetirElNombreDeUnaCategoria() throws Exception {
        Categoria nueva = controlador.crearCategoria("Videojuegos");

        assertFalse(nueva.isPredefinida());
        assertThrows(ElementoExistenteException.class, () -> controlador.crearCategoria("  VIDEOJUEGOS "));
        assertThrows(ElementoExistenteException.class, () -> controlador.crearCategoria("transporte"));
    }

    @Test
    void conSQLiteLosDatosSiguenAlReiniciarYNoSeDuplicanLasCategorias() throws Exception {
        String url = "jdbc:sqlite:" + directorioTemporal.resolve("test.db");
        ControladorGastos primero = crearConSQLite(url);
        primero.registrarGasto(7.25, FECHA, primero.getCategorias().get(0), "Persistido");

        ControladorGastos segundo = crearConSQLite(url);

        assertEquals(3, segundo.getCategorias().size());
        assertEquals("Persistido", segundo.getGastos().get(0).getDescripcion());
    }

    private ControladorGastos crearConSQLite(String url) throws Exception {
        BaseDatosSQLite baseDatos = new BaseDatosSQLite(url);
        return new ControladorGastos(new GastoRepositorySQLiteImpl(baseDatos),
                new CategoriaRepositorySQLiteImpl(baseDatos));
    }
}
