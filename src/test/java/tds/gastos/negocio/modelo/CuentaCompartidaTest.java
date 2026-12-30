package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class CuentaCompartidaTest {

    private final Categoria comida = new Categoria(1, "Alimentación", true);
    private final Categoria ocio = new Categoria(2, "Entretenimiento", true);
    private final LocalDateTime fecha1 = LocalDateTime.of(2026, 12, 10, 12, 0);
    private final LocalDateTime fecha2 = LocalDateTime.of(2026, 12, 11, 20, 0);

    @Test
    void cuentaEquitativaSaldosInicialesCeroYListaInmutable() {
        CuentaCompartida cuenta = CuentaCompartida.crearEquitativa(
                "Piso", List.of("Raquel", "Luis", "María"));

        assertEquals(TipoReparto.EQUITATIVO, cuenta.getTipoReparto());
        assertEquals(3, cuenta.getParticipantes().size());

        Map<Participante, Double> saldos = cuenta.calcularSaldos();
        saldos.values().forEach(saldo -> assertEquals(0.0, saldo, 1e-6));

        // La lista de participantes no puede modificarse tras crear la cuenta
        assertThrows(UnsupportedOperationException.class,
                () -> cuenta.getParticipantes().add(new Participante("Pepe", 25.0)));
    }

    @Test
    void calculoSaldosCuentaEquitativaConVariosGastos() {
        CuentaCompartida cuenta = CuentaCompartida.crearEquitativa(
                "Viaje", List.of("Raquel", "Luis", "María"));

        Participante raquel = cuenta.buscarParticipante("Raquel").orElseThrow();
        Participante luis = cuenta.buscarParticipante("Luis").orElseThrow();
        Participante maria = cuenta.buscarParticipante("María").orElseThrow();

        // Gasto 1: 30 € pagado por Raquel -> Raquel +20, Luis -10, María -10
        cuenta.agregarGasto(new GastoCompartido(1, 30.0, fecha1, comida, "Compra", raquel));
        assertEquals(20.0, cuenta.getSaldo(raquel), 1e-6);
        assertEquals(-10.0, cuenta.getSaldo(luis), 1e-6);
        assertEquals(-10.0, cuenta.getSaldo(maria), 1e-6);

        // Gasto 2: 9 € pagado por Luis -> cada uno asume 3 €; Raquel +17, Luis -4, María -13
        cuenta.agregarGasto(new GastoCompartido(2, 9.0, fecha2, ocio, "Café", luis));
        Map<Participante, Double> saldos = cuenta.calcularSaldos();
        assertEquals(17.0, saldos.get(raquel), 1e-6);
        assertEquals(-4.0, saldos.get(luis), 1e-6);
        assertEquals(-13.0, saldos.get(maria), 1e-6);

        // La suma de saldos del grupo siempre es 0
        double sumaSaldos = saldos.values().stream().mapToDouble(Double::doubleValue).sum();
        assertEquals(0.0, sumaSaldos, 1e-6);
    }

    @Test
    void calculoSaldosCuentaPorPorcentajes() {
        Map<String, Double> porcentajes = new LinkedHashMap<>();
        porcentajes.put("Raquel", 40.0);
        porcentajes.put("Luis", 30.0);
        porcentajes.put("María", 30.0);

        CuentaCompartida cuenta = CuentaCompartida.crearPorPorcentajes("Alquiler", porcentajes);
        Participante raquel = cuenta.buscarParticipante("Raquel").orElseThrow();
        Participante luis = cuenta.buscarParticipante("Luis").orElseThrow();
        Participante maria = cuenta.buscarParticipante("María").orElseThrow();

        // 100 € pagado por Raquel -> Raquel +60, Luis -30, María -30
        cuenta.agregarGasto(new GastoCompartido(1, 100.0, fecha1, comida, "Compra", raquel));
        // 50 € pagado por María -> cuotas: Raquel 20, Luis 15, María 15 -> Raquel +40, Luis -45, María +5
        cuenta.agregarGasto(new GastoCompartido(2, 50.0, fecha2, ocio, "Cena", maria));

        Map<Participante, Double> saldos = cuenta.calcularSaldos();
        assertEquals(40.0, saldos.get(raquel), 1e-6);
        assertEquals(-45.0, saldos.get(luis), 1e-6);
        assertEquals(5.0, saldos.get(maria), 1e-6);

        double sumaSaldos = saldos.values().stream().mapToDouble(Double::doubleValue).sum();
        assertEquals(0.0, sumaSaldos, 1e-6);
    }

    @Test
    void editarYEliminarGastoRecalculaSaldos() {
        CuentaCompartida cuenta = CuentaCompartida.crearEquitativa("Cena", List.of("Ana", "Beto"));
        Participante ana = cuenta.buscarParticipante("Ana").orElseThrow();
        Participante beto = cuenta.buscarParticipante("Beto").orElseThrow();

        GastoCompartido gasto = new GastoCompartido(1, 40.0, fecha1, comida, "Pizza", ana);
        cuenta.agregarGasto(gasto);
        assertEquals(20.0, cuenta.getSaldo(ana), 1e-6);

        // Editamos el gasto a 60 €
        assertTrue(cuenta.actualizarGasto(new GastoCompartido(1, 60.0, fecha1, comida, "Pizza grande", ana)));
        assertEquals(30.0, cuenta.getSaldo(ana), 1e-6);
        assertEquals(-30.0, cuenta.getSaldo(beto), 1e-6);

        // Eliminamos el gasto -> vuelven a 0
        assertTrue(cuenta.eliminarGasto(gasto));
        assertEquals(0.0, cuenta.getSaldo(ana), 1e-6);
        assertEquals(0.0, cuenta.getSaldo(beto), 1e-6);
    }

    @Test
    void proyectaSoloLaParteProporcionalDelUsuarioLocal() {
        CuentaCompartida cuenta = CuentaCompartida.crearEquitativa(
                "Compartida 1", List.of("Me", "Anthony", "Stephani", "Carlos"), "Me");
        Participante anthony = cuenta.buscarParticipante("Anthony").orElseThrow();

        // 100 € entre 4 -> al usuario local le corresponden 25 €
        cuenta.agregarGasto(new GastoCompartido(1, 100.0, fecha1, comida, "Supermercado", anthony));

        List<Gasto> proporcionales = cuenta.getGastosProporcionalesUsuario();
        assertEquals(1, proporcionales.size());
        assertEquals(25.0, proporcionales.get(0).getImporte(), 1e-6);
        assertEquals(comida, proporcionales.get(0).getCategoria());

        // Compatible directamente con FiltroGastos
        FiltroGastos filtroDiciembre = new FiltroGastos(
                Set.of(Month.DECEMBER), LocalDate.of(2026, 12, 1), null, Set.of(comida));
        assertTrue(filtroDiciembre.cumple(proporcionales.get(0)));
    }

    @Test
    void cuentaSinUsuarioLocalNoProyectaGastosPersonales() {
        CuentaCompartida cuenta = CuentaCompartida.crearEquitativa("Grupo", List.of("Ana", "Luis"));
        Participante ana = cuenta.buscarParticipante("Ana").orElseThrow();
        cuenta.agregarGasto(new GastoCompartido(1, 50.0, fecha1, comida, "Comida", ana));

        assertTrue(cuenta.getGastosProporcionalesUsuario().isEmpty());
    }

    @Test
    void rechazaConfiguracionesYOperacionesInvalidas() {
        // Menos de 2 participantes
        assertThrows(IllegalArgumentException.class,
                () -> CuentaCompartida.crearEquitativa("Sola", List.of("Ana")));

        // Participantes duplicados (ignorando mayúsculas/espacios)
        assertThrows(IllegalArgumentException.class,
                () -> CuentaCompartida.crearEquitativa("Duplicados", List.of("Ana", " ana ")));

        // Porcentajes que no suman 100 %
        assertThrows(IllegalArgumentException.class,
                () -> CuentaCompartida.crearPorPorcentajes("Mal", Map.of("Ana", 40.0, "Luis", 59.99)));

        // Usuario local que no pertenece a la cuenta
        assertThrows(IllegalArgumentException.class,
                () -> CuentaCompartida.crearEquitativa("Viaje", List.of("Ana", "Luis"), "Me"));

        // Más de un usuario local en el constructor directo
        assertThrows(IllegalArgumentException.class,
                () -> new CuentaCompartida(null, "Mal", TipoReparto.EQUITATIVO,
                        List.of(new Participante("Ana", 50.0, true), new Participante("Luis", 50.0, true)),
                        List.of()));

        // Gasto con un pagador que no pertenece a la cuenta
        CuentaCompartida cuenta = CuentaCompartida.crearEquitativa("Viaje", List.of("Ana", "Luis"));
        Participante externo = new Participante("Carlos", 50.0);
        assertThrows(IllegalArgumentException.class,
                () -> cuenta.agregarGasto(new GastoCompartido(20.0, fecha1, comida, externo)));
    }
}