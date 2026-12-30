package tds.gastos.negocio.controladores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tds.gastos.ConfiguracionMemoriaImpl;
import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.impl.CuentaRepositoryMemoriaImpl;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.modelo.GastoCompartido;
import tds.gastos.negocio.modelo.Participante;
import tds.gastos.negocio.modelo.TipoReparto;

class ControladorCuentasTest {

    private ControladorCuentas controlador;
    private Categoria comida;
    private Categoria ocio;

    @BeforeEach
    void setUp() {
        controlador = new ControladorCuentas(new CuentaRepositoryMemoriaImpl());
        comida = new Categoria(1, "Alimentación", true);
        ocio = new Categoria(2, "Entretenimiento", true);
    }

    @Test
    void crearYListarCuentasOrdenadasAlfabeticamente() throws Exception {
        CuentaCompartida viaje = controlador.crearCuentaEquitativa("Viaje", List.of("Ana", "Luis"));
        CuentaCompartida alquiler = controlador.crearCuentaEquitativa("alquiler", List.of("Ana", "Luis"));

        assertNotNull(viaje.getId());
        assertNotNull(alquiler.getId());

        List<CuentaCompartida> cuentas = controlador.getCuentas();
        assertEquals(2, cuentas.size());
        assertEquals("alquiler", cuentas.get(0).getNombre());
        assertEquals("Viaje", cuentas.get(1).getNombre());

        assertThrows(ElementoExistenteException.class,
                () -> controlador.crearCuentaEquitativa("VIAJE", List.of("Carlos", "Dani")));
    }

    @Test
    void buscarPorNombreEncuentraIgnorandoMayusculas() throws Exception {
        controlador.crearCuentaEquitativa("Compartida 1", List.of("Me", "Anthony", "Stephani"), "Me");

        Optional<CuentaCompartida> encontrada = controlador.buscarPorNombre("compartida 1");
        assertTrue(encontrada.isPresent());
        assertEquals("Compartida 1", encontrada.get().getNombre());
        assertTrue(controlador.buscarPorNombre("Inexistente").isEmpty());
    }

    @Test
    void registrarModificarYBorrarGastoCompartidoRecalculaSaldos() throws Exception {
        CuentaCompartida cuenta = controlador.crearCuentaEquitativa(
                "Piso", List.of("Raquel", "Luis", "María"));
        Participante raquel = cuenta.buscarParticipante("Raquel").orElseThrow();
        Participante maria = cuenta.buscarParticipante("María").orElseThrow();

        LocalDateTime fecha1 = LocalDateTime.of(2026, 12, 20, 10, 0);
        LocalDateTime fecha2 = LocalDateTime.of(2026, 12, 22, 18, 0);

        GastoCompartido g1 = controlador.registrarGastoCompartido(
                cuenta.getId(), 30.0, fecha1, comida, "Compra", raquel);
        GastoCompartido g2 = controlador.registrarGastoCompartido(
                cuenta.getId(), 9.0, fecha2, ocio, "Café", "Luis");

        // Ordenados del más reciente al más antiguo
        List<GastoCompartido> gastos = controlador.getGastosCuenta(cuenta.getId());
        assertEquals(2, gastos.size());
        assertEquals(g2.getId(), gastos.get(0).getId());
        assertEquals(g1.getId(), gastos.get(1).getId());

        Map<Participante, Double> saldos = controlador.getSaldos(cuenta.getId());
        assertEquals(17.0, saldos.get(raquel), 1e-6);
        assertEquals(-4.0, saldos.get(new Participante("Luis", 33.33)), 1e-6);
        assertEquals(-13.0, saldos.get(maria), 1e-6);

        // Modificar g2: 15 € pagado por María -> Raquel +15, Luis -15, María 0
        controlador.modificarGastoCompartido(
                cuenta.getId(), g2.getId(), 15.0, fecha2, comida, "Merienda", maria);
        saldos = controlador.getSaldos(cuenta.getId());
        assertEquals(15.0, saldos.get(raquel), 1e-6);
        assertEquals(-15.0, saldos.get(new Participante("Luis", 33.33)), 1e-6);
        assertEquals(0.0, saldos.get(maria), 1e-6);

        // Borrar g1: queda solo 15 € de María -> Raquel -5, Luis -5, María +10
        controlador.borrarGastoCompartido(cuenta.getId(), g1.getId());
        saldos = controlador.getSaldos(cuenta.getId());
        assertEquals(-5.0, saldos.get(raquel), 1e-6);
        assertEquals(-5.0, saldos.get(new Participante("Luis", 33.33)), 1e-6);
        assertEquals(10.0, saldos.get(maria), 1e-6);
    }

    @Test
    void rechazaPagadorInexistenteYElementosNoEncontrados() throws Exception {
        CuentaCompartida cuenta = controlador.crearCuentaEquitativa("Grupo", List.of("Ana", "Luis"));
        LocalDateTime fecha = LocalDateTime.of(2026, 12, 23, 12, 0);

        assertThrows(IllegalArgumentException.class,
                () -> controlador.registrarGastoCompartido(
                        cuenta.getId(), 10.0, fecha, comida, "Error", "Fantasma"));

        assertThrows(ElementoNoEncontradoException.class,
                () -> controlador.getCuenta(999));
        assertThrows(ElementoNoEncontradoException.class,
                () -> controlador.borrarCuenta(999));
        assertThrows(ElementoNoEncontradoException.class,
                () -> controlador.borrarGastoCompartido(cuenta.getId(), 999));
        assertThrows(ElementoNoEncontradoException.class,
                () -> controlador.modificarGastoCompartido(
                        cuenta.getId(), 999, 20.0, fecha, comida, "Nada", "Ana"));
    }

    @Test
    void crearCuentaPorPorcentajesYProyectarGastosProporcionalesUsuario() throws Exception {
        Map<String, Double> porcentajes = new LinkedHashMap<>();
        porcentajes.put("Me", 40.0);
        porcentajes.put("Ana", 60.0);

        CuentaCompartida cuentaPorcentajes = controlador.crearCuentaPorPorcentajes(
                "Compartida Porcentajes", porcentajes, "Me");
        assertEquals(TipoReparto.PORCENTAJES, cuentaPorcentajes.getTipoReparto());

        CuentaCompartida cuentaEquitativa = controlador.crearCuentaEquitativa(
                "Compartida Equitativa", List.of("Me", "Luis", "Pedro", "Carlos"), "Me");

        // 40% de 50 € = 20 € (más antigua)
        controlador.registrarGastoCompartido(
                cuentaPorcentajes.getId(), 50.0,
                LocalDateTime.of(2026, 12, 10, 12, 0), ocio, "Cine", "Ana");
        // 100 € / 4 = 25 € (más reciente)
        controlador.registrarGastoCompartido(
                cuentaEquitativa.getId(), 100.0,
                LocalDateTime.of(2026, 12, 15, 20, 0), comida, "Super", "Luis");

        List<Gasto> proporcionales = controlador.getGastosProporcionalesUsuario();
        assertEquals(2, proporcionales.size());
        assertEquals(25.0, proporcionales.get(0).getImporte(), 1e-6);
        assertEquals(20.0, proporcionales.get(1).getImporte(), 1e-6);
    }

    @Test
    void borrarCuentaEliminaSusGastos() throws Exception {
        CuentaCompartida cuenta = controlador.crearCuentaEquitativa("Temporal", List.of("Ana", "Luis"));
        controlador.registrarGastoCompartido(
                cuenta.getId(), 20.0, LocalDateTime.of(2026, 12, 20, 9, 0), comida, "Café", "Ana");

        controlador.borrarCuenta(cuenta.getId());

        assertTrue(controlador.getCuentas().isEmpty());
        assertThrows(ElementoNoEncontradoException.class, () -> controlador.getCuenta(cuenta.getId()));
    }

    @Test
    void configuracionMemoriaExponeControladorCuentas() throws Exception {
        ConfiguracionMemoriaImpl configuracion = new ConfiguracionMemoriaImpl();
        assertNotNull(configuracion.getControladorCuentas());
        assertTrue(configuracion.getControladorCuentas().getCuentas().isEmpty());
    }
}