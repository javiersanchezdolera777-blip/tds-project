package tds.gastos.negocio.servicios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tds.gastos.adapters.repository.exceptions.ErrorImportacionException;
import tds.gastos.adapters.importacion.MovimientoImportado;
import tds.gastos.adapters.repository.impl.AlertaRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.CategoriaRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.CuentaRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.GastoRepositoryMemoriaImpl;
import tds.gastos.adapters.repository.impl.NotificacionRepositoryMemoriaImpl;
import tds.gastos.negocio.controladores.ControladorAlertas;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.PeriodicidadAlerta;

class ServicioImportacionGastosTest {

    private ControladorGastos controladorGastos;
    private ControladorCuentas controladorCuentas;
    private ControladorAlertas controladorAlertas;
    private ServicioImportacionGastos servicio;

    @BeforeEach
    void setUp() throws Exception {

        controladorGastos = new ControladorGastos(
                new GastoRepositoryMemoriaImpl(),
                new CategoriaRepositoryMemoriaImpl());

        controladorCuentas = new ControladorCuentas(
                new CuentaRepositoryMemoriaImpl());

        controladorAlertas = new ControladorAlertas(
                new AlertaRepositoryMemoriaImpl(),
                new NotificacionRepositoryMemoriaImpl(),
                controladorGastos,
                controladorCuentas);

        servicio = new ServicioImportacionGastos(
                controladorGastos,
                controladorCuentas,
                controladorAlertas);
    }

    private MovimientoImportado movimiento(
            String cuenta,
            String categoria,
            String pagador,
            String importe) {

        return new MovimientoImportado(
                LocalDateTime.of(2022, 3, 2, 10, 11),
                cuenta,
                "con tarjeta",
                categoria,
                "Gasto importado",
                pagador,
                new BigDecimal(importe),
                "EUR");
    }

    @Test
    void importarGastoPersonalLoRegistraCorrectamente() throws Exception {

        int importados = servicio.importar(
                List.of(movimiento(
                        "Personal", "Comida", "Me", "12.50")),
                Map.of());

        assertEquals(1, importados);
        assertEquals(1, controladorGastos.getGastos().size());

        assertEquals("Comida",
                controladorGastos.getGastos().get(0)
                        .getCategoria().getNombre());

        assertEquals(12.50,
                controladorGastos.getGastos().get(0).getImporte(),
                0.001);
    }

    @Test
    void importarGastoCompartidoEnCuentaExistente() throws Exception {

        controladorCuentas.crearCuentaEquitativa(
                "Viaje", List.of("Ana", "Luis"));

        int importados = servicio.importar(
                List.of(movimiento(
                        "Viaje", "Comida", "Ana", "20.00")),
                Map.of());

        CuentaCompartida cuenta =
                controladorCuentas.buscarPorNombre("Viaje").orElseThrow();

        assertEquals(1, importados);
        assertEquals(1, cuenta.getGastos().size());
        assertEquals("Ana",
                cuenta.getGastos().get(0).getPagador().getNombre());
    }

    @Test
    void importarCuentaNuevaSinConfirmarParticipantesLanzaExcepcion()
            throws Exception {

        List<MovimientoImportado> movimientos = List.of(
                movimiento("Viaje", "Comida", "Ana", "20.00"));

        assertThrows(
                ErrorImportacionException.class,
                () -> servicio.importar(movimientos, Map.of()));

        assertTrue(controladorCuentas.getCuentas().isEmpty());
        assertTrue(controladorGastos.getGastos().isEmpty());
    }

    @Test
    void importarCuentaNuevaUtilizaParticipantesConfirmados()
            throws Exception {

        List<MovimientoImportado> movimientos = List.of(
                movimiento("Viaje", "Comida", "Ana", "20.00"),
                movimiento("Viaje", "Ocio", "Me", "15.00"));

        Map<String, List<String>> participantes = Map.of(
                "Viaje", List.of("Ana", "Luis", "Me"));

        int importados = servicio.importar(movimientos, participantes);

        CuentaCompartida cuenta =
                controladorCuentas.buscarPorNombre("Viaje").orElseThrow();

        assertEquals(2, importados);
        assertEquals(3, cuenta.getParticipantes().size());
        assertEquals(2, cuenta.getGastos().size());

        assertTrue(cuenta.getUsuarioLocal().isPresent());
        assertEquals("Me",
                cuenta.getUsuarioLocal().orElseThrow().getNombre());
    }

    @Test
    void importarCuentaNuevaRechazaPagadorNoConfirmado()
            throws Exception {

        List<MovimientoImportado> movimientos = List.of(
                movimiento("Viaje", "Comida", "Ana", "20.00"));

        Map<String, List<String>> participantes = Map.of(
                "Viaje", List.of("Luis", "Sofia"));

        assertThrows(
                ErrorImportacionException.class,
                () -> servicio.importar(movimientos, participantes));

        assertTrue(controladorCuentas.getCuentas().isEmpty());
        assertTrue(controladorGastos.getGastos().isEmpty());
    }

    @Test
    void importarCuentaExistenteRechazaPagadorDesconocido()
            throws Exception {

        controladorCuentas.crearCuentaEquitativa(
                "Viaje", List.of("Ana", "Luis"));

        List<MovimientoImportado> movimientos = List.of(
                movimiento("Viaje", "Comida", "Pedro", "20.00"));

        assertThrows(
                ErrorImportacionException.class,
                () -> servicio.importar(movimientos, Map.of()));

        CuentaCompartida cuenta =
                controladorCuentas.buscarPorNombre("Viaje").orElseThrow();

        assertTrue(cuenta.getGastos().isEmpty());
    }

    @Test
    void importarCategoriaExistenteNoCreaDuplicados() throws Exception {

        int categoriasIniciales =
                controladorGastos.getCategorias().size();

        servicio.importar(
                List.of(movimiento(
                        "Personal", "alimentación", "Me", "12.50")),
                Map.of());

        assertEquals(
                categoriasIniciales,
                controladorGastos.getCategorias().size());
    }

    @Test
    void importarMovimientosSuperaAlertaYGeneraNotificacion()
            throws Exception {

        Categoria categoria =
                controladorGastos.crearCategoria("Comida");

        controladorAlertas.crearAlerta(
                10.00,
                PeriodicidadAlerta.MENSUAL,
                categoria);

        servicio.importar(
                List.of(movimiento(
                        "Personal", "Comida", "Me", "15.00")),
                Map.of());

        assertEquals(
                1,
                controladorAlertas.getNotificaciones().size());

        assertFalse(
                controladorAlertas.getNotificaciones()
                        .get(0).isLeida());

        assertEquals(
                15.00,
                controladorAlertas.getNotificaciones()
                        .get(0).getImporteAcumulado(),
                0.001);
    }
}