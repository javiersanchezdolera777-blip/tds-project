package tds.gastos.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tds.gastos.adapters.repository.impl.CategoriaRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.GastoRepositoryMemoriaImpl;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Gasto;

class ConsolaGastosTest {

    private ControladorGastos controlador;

    @BeforeEach
    void setUp() throws Exception {
        controlador = new ControladorGastos(
                new GastoRepositoryMemoriaImpl(),
                new CategoriaRepositoryMemoriaImpl());
    }

    private String ejecutarSesion(String... lineas) {
        String entrada = String.join(System.lineSeparator(), lineas) + System.lineSeparator();
        StringWriter bufferSalida = new StringWriter();
        ConsolaGastos consola = new ConsolaGastos(
                controlador,
                new StringReader(entrada),
                new PrintWriter(bufferSalida, true));
        consola.ejecutar();
        return bufferSalida.toString();
    }

    @Test
    void registrarYListarGasto() throws Exception {
        String salida = ejecutarSesion(
                "nuevo",
                "15,50",
                "10/12/2026",
                "Alimentación",
                "Menú del día",
                "listar",
                "salir");

        List<Gasto> gastos = controlador.getGastos();
        assertEquals(1, gastos.size());
        Gasto g = gastos.get(0);
        assertEquals(15.50, g.getImporte(), 0.001);
        assertEquals(LocalDate.of(2026, 12, 10), g.getFecha().toLocalDate());
        assertEquals("Alimentación", g.getCategoria().getNombre());
        assertEquals("Menú del día", g.getDescripcion());

        assertTrue(salida.contains("Gasto registrado correctamente"));
        assertTrue(salida.contains("Menú del día"));
        assertTrue(salida.contains("10/12/2026"));
    }

    @Test
    void registrarGastoConFechaHoyYCategoriaPorNumero() throws Exception {
        ejecutarSesion(
                "nuevo",
                "20",
                "",
                "1",
                "",
                "salir");

        List<Gasto> gastos = controlador.getGastos();
        assertEquals(1, gastos.size());
        assertEquals(LocalDate.now(), gastos.get(0).getFecha().toLocalDate());
        // Alfabéticamente, la 1ª categoría predefinida es Alimentación
        assertEquals("Alimentación", gastos.get(0).getCategoria().getNombre());
        assertEquals("", gastos.get(0).getDescripcion());
    }

    @Test
    void editarGastoManteniendoCamposYModificandoOtros() throws Exception {
        Categoria transporte = controlador.getCategorias().stream()
                .filter(c -> c.getNombre().equals("Transporte"))
                .findFirst().orElseThrow();
        Gasto original = controlador.registrarGasto(
                10.0, LocalDateTime.of(2026, 11, 5, 0, 0), transporte, "Bono bus");

        String salida = ejecutarSesion(
                "editar " + original.getId(),
                "12.75",
                "",
                "",
                "Bono bus mensual",
                "salir");

        Gasto modificado = controlador.getGasto(original.getId());
        assertEquals(12.75, modificado.getImporte(), 0.001);
        assertEquals(LocalDate.of(2026, 11, 5), modificado.getFecha().toLocalDate());
        assertEquals("Transporte", modificado.getCategoria().getNombre());
        assertEquals("Bono bus mensual", modificado.getDescripcion());
        assertTrue(salida.contains("Gasto actualizado correctamente"));
    }

    @Test
    void borrarGastoRespetaConfirmacionYCancelacion() throws Exception {
        Categoria cat = controlador.getCategorias().get(0);
        Gasto creado = controlador.registrarGasto(
                8.0, LocalDateTime.of(2026, 12, 1, 0, 0), cat, "Café");

        String salida = ejecutarSesion(
                "borrar " + creado.getId(),
                "n",
                "borrar " + creado.getId(),
                "s",
                "salir");

        assertTrue(controlador.getGastos().isEmpty());
        assertTrue(salida.contains("Borrado cancelado"));
        assertTrue(salida.contains("eliminado correctamente"));
    }

    @Test
    void crearCategoriaYRechazarDuplicada() throws Exception {
        String salida = ejecutarSesion(
                "nueva-categoria Salud",
                "nueva-categoria salud",
                "categorias",
                "salir");

        assertTrue(controlador.getCategorias().stream()
                .anyMatch(c -> c.getNombre().equals("Salud")));
        assertTrue(salida.contains("Categoría creada: Salud"));
        assertTrue(salida.contains("ya existe una categoría"));
    }

    @Test
    void comandosYParametrosErroneosNoCierranLaConsola() throws Exception {
        String salida = ejecutarSesion(
                "comandoInventado",
                "editar",
                "editar abc",
                "borrar 999",
                "nuevo",
                "-5",
                "salir");

        assertTrue(controlador.getGastos().isEmpty());
        assertTrue(salida.contains("Comando no reconocido"));
        assertTrue(salida.contains("falta el identificador"));
        assertTrue(salida.contains("no es un ID válido"));
        assertTrue(salida.contains("no existe ningún gasto con ID 999"));
        assertTrue(salida.contains("mayor que 0"));
        assertTrue(salida.contains("Saliendo de Gestión de Gastos"));
    }
}