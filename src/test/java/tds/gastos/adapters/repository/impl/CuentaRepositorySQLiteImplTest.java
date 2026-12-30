package tds.gastos.adapters.repository.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.GastoCompartido;
import tds.gastos.negocio.modelo.Participante;
import tds.gastos.negocio.modelo.TipoReparto;

class CuentaRepositorySQLiteImplTest {

    @TempDir
    Path directorioTemporal;

    private CuentaRepositorySQLiteImpl cuentaRepo;
    private Categoria comida;
    private Categoria ocio;

    @BeforeEach
    void setUp() throws Exception {
        String url = "jdbc:sqlite:" + directorioTemporal.resolve("test-cuentas.db");
        BaseDatosSQLite baseDatos = new BaseDatosSQLite(url);
        cuentaRepo = new CuentaRepositorySQLiteImpl(baseDatos);

        CategoriaRepositorySQLiteImpl categoriaRepo = new CategoriaRepositorySQLiteImpl(baseDatos);
        comida = new Categoria("Alimentación", true);
        ocio = new Categoria("Entretenimiento", true);
        categoriaRepo.addCategoria(comida);
        categoriaRepo.addCategoria(ocio);
    }

    @Test
    void guardarYRecuperarCuentaEquitativaConUsuarioLocal() throws Exception {
        CuentaCompartida cuenta = CuentaCompartida.crearEquitativa(
                "Piso", List.of("Me", "Raquel", "Luis"), "Me");

        cuentaRepo.addCuenta(cuenta);

        assertNotNull(cuenta.getId());
        cuenta.getParticipantes().forEach(p -> assertNotNull(p.getId()));

        CuentaCompartida recuperada = cuentaRepo.findById(cuenta.getId());
        assertEquals("Piso", recuperada.getNombre());
        assertEquals(TipoReparto.EQUITATIVO, recuperada.getTipoReparto());
        assertEquals(3, recuperada.getParticipantes().size());
        assertTrue(recuperada.getUsuarioLocal().isPresent());
        assertEquals("Me", recuperada.getUsuarioLocal().get().getNombre());
    }

    @Test
    void guardarYRecuperarCuentaPorPorcentajes() throws Exception {
        Map<String, Double> porcentajes = new LinkedHashMap<>();
        porcentajes.put("Raquel", 40.0);
        porcentajes.put("Luis", 30.0);
        porcentajes.put("María", 30.0);

        CuentaCompartida cuenta = CuentaCompartida.crearPorPorcentajes("Viaje", porcentajes);
        cuentaRepo.addCuenta(cuenta);

        Optional<CuentaCompartida> encontrada = cuentaRepo.findByNombre("viaje");
        assertTrue(encontrada.isPresent());
        assertEquals(TipoReparto.PORCENTAJES, encontrada.get().getTipoReparto());
        assertEquals(40.0, encontrada.get().buscarParticipante("Raquel").orElseThrow().getPorcentaje(), 1e-6);
        assertEquals(30.0, encontrada.get().buscarParticipante("Luis").orElseThrow().getPorcentaje(), 1e-6);
        assertTrue(cuentaRepo.findByNombre("Inexistente").isEmpty());
    }

    @Test
    void rechazaCuentaConNombreDuplicadoIgnorandoMayusculas() throws Exception {
        cuentaRepo.addCuenta(CuentaCompartida.crearEquitativa("Compartida 1", List.of("Ana", "Beto")));

        CuentaCompartida duplicada = CuentaCompartida.crearEquitativa("compartida 1", List.of("Carlos", "Dani"));
        assertThrows(ElementoExistenteException.class, () -> cuentaRepo.addCuenta(duplicada));
        assertEquals(1, cuentaRepo.getCuentas().size());
    }

    @Test
    void crudGastosCompartidosYPersistenciaDeSaldos() throws Exception {
        CuentaCompartida cuenta = CuentaCompartida.crearEquitativa("Cena", List.of("Raquel", "Luis", "María"));
        cuentaRepo.addCuenta(cuenta);

        Participante raquel = cuenta.buscarParticipante("Raquel").orElseThrow();
        Participante luis = cuenta.buscarParticipante("Luis").orElseThrow();
        Participante maria = cuenta.buscarParticipante("María").orElseThrow();

        GastoCompartido g1 = new GastoCompartido(
                30.0, LocalDateTime.of(2026, 12, 20, 14, 0), comida, "Compra", raquel);
        GastoCompartido g2 = new GastoCompartido(
                9.0, LocalDateTime.of(2026, 12, 21, 18, 30), ocio, "Café", luis);

        cuentaRepo.addGastoCompartido(cuenta.getId(), g1);
        cuentaRepo.addGastoCompartido(cuenta.getId(), g2);
        assertNotNull(g1.getId());
        assertNotNull(g2.getId());

        // Recargamos desde SQLite y comprobamos saldos exactos
        CuentaCompartida recargada = cuentaRepo.findById(cuenta.getId());
        assertEquals(2, recargada.getGastos().size());
        assertEquals(17.0, recargada.getSaldo(raquel), 1e-6);
        assertEquals(-4.0, recargada.getSaldo(luis), 1e-6);
        assertEquals(-13.0, recargada.getSaldo(maria), 1e-6);

        // Editamos g2 de 9 € a 15 € pagado por María
        GastoCompartido g2Editado = new GastoCompartido(
                g2.getId(), 15.0, g2.getFecha(), comida, "Merienda", maria);
        cuentaRepo.updateGastoCompartido(cuenta.getId(), g2Editado);

        CuentaCompartida trasEditar = cuentaRepo.findById(cuenta.getId());
        // Total 45 € -> 15 € cada uno: Raquel pagó 30 (+15), Luis pagó 0 (-15), María pagó 15 (0)
        assertEquals(15.0, trasEditar.getSaldo(raquel), 1e-6);
        assertEquals(-15.0, trasEditar.getSaldo(luis), 1e-6);
        assertEquals(0.0, trasEditar.getSaldo(maria), 1e-6);

        // Eliminamos g1
        cuentaRepo.removeGastoCompartido(cuenta.getId(), g1);
        CuentaCompartida trasBorrar = cuentaRepo.findById(cuenta.getId());
        assertEquals(1, trasBorrar.getGastos().size());
        assertEquals("Merienda", trasBorrar.getGastos().get(0).getDescripcion());
    }

    @Test
    void eliminarCuentaBorraEnCascadaYLanzaExcepcionSiNoExiste() throws Exception {
        CuentaCompartida cuenta = CuentaCompartida.crearEquitativa("Temporal", List.of("Ana", "Luis"));
        cuentaRepo.addCuenta(cuenta);

        Participante ana = cuenta.buscarParticipante("Ana").orElseThrow();
        cuentaRepo.addGastoCompartido(cuenta.getId(),
                new GastoCompartido(20.0, LocalDateTime.of(2026, 12, 22, 10, 0), comida, "Desayuno", ana));

        cuentaRepo.removeCuenta(cuenta);

        assertTrue(cuentaRepo.getCuentas().isEmpty());
        assertThrows(ElementoNoEncontradoException.class, () -> cuentaRepo.findById(cuenta.getId()));
        assertThrows(ElementoNoEncontradoException.class, () -> cuentaRepo.removeCuenta(cuenta));
    }

    @Test
    void rechazaOperacionesSobreElementosInexistentesOPagadorDeOtraCuenta() throws Exception {
        CuentaCompartida c1 = CuentaCompartida.crearEquitativa("Cuenta 1", List.of("Ana", "Luis"));
        CuentaCompartida c2 = CuentaCompartida.crearEquitativa("Cuenta 2", List.of("Pedro", "Sofía"));
        cuentaRepo.addCuenta(c1);
        cuentaRepo.addCuenta(c2);

        Participante pedro = c2.buscarParticipante("Pedro").orElseThrow();
        GastoCompartido gastoAjeno = new GastoCompartido(
                10.0, LocalDateTime.of(2026, 12, 22, 12, 0), comida, "Error", pedro);

        // Pagador de Cuenta 2 intentando registrar en Cuenta 1
        assertThrows(IllegalArgumentException.class,
                () -> cuentaRepo.addGastoCompartido(c1.getId(), gastoAjeno));

        // Cuenta inexistente
        assertThrows(ElementoNoEncontradoException.class,
                () -> cuentaRepo.addGastoCompartido(999, gastoAjeno));

        // Actualizar o borrar gasto inexistente
        Participante ana = c1.buscarParticipante("Ana").orElseThrow();
        GastoCompartido inexistente = new GastoCompartido(
                999, 10.0, LocalDateTime.of(2026, 12, 22, 12, 0), comida, "No existe", ana);
        assertThrows(ElementoNoEncontradoException.class,
                () -> cuentaRepo.updateGastoCompartido(c1.getId(), inexistente));
        assertThrows(ElementoNoEncontradoException.class,
                () -> cuentaRepo.removeGastoCompartido(c1.getId(), inexistente));
    }
}