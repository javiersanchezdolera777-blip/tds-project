package tds.gastos.negocio.modelo;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import tds.gastos.negocio.estrategias.alertas.EstrategiaMensual;
import tds.gastos.negocio.estrategias.alertas.EstrategiaPeriodoAlerta;
import tds.gastos.negocio.estrategias.alertas.EstrategiaSemanal;

class EvaluadorAlertaTest {

    private final Categoria alimentacion =new Categoria(1, "Alimentación", true);
    private final Categoria transporte = new Categoria(2, "Transporte", true);

    @Test
    void calculaTodosLosGastosDelPeriodoEnAlertaGeneral() {

        EvaluadorAlerta evaluador = new EvaluadorAlerta(new EstrategiaSemanal());

        Alerta alerta = new Alerta(100, PeriodicidadAlerta.SEMANAL,null);

        List<MovimientoAlerta> movimientos = List.of(
                new MovimientoAlerta( LocalDate.of(2026, 12, 28), 25, alimentacion),
                new MovimientoAlerta(LocalDate.of(2026, 12, 30), 15, transporte),
                new MovimientoAlerta(LocalDate.of(2027, 1, 3), 10, alimentacion),
                new MovimientoAlerta(LocalDate.of(2027, 1, 4), 50, transporte));

        double acumulado = evaluador.calcularImporteAcumulado(
                alerta,
                movimientos,
                LocalDate.of(2026, 12, 30)
        );

        assertEquals(50.0, acumulado);
    }

    @Test
    void calculaSoloLosGastosDeLaCategoriaSeleccionada() {

        EvaluadorAlerta evaluador =
                new EvaluadorAlerta(new EstrategiaSemanal());

        Alerta alerta = new Alerta(
                100,
                PeriodicidadAlerta.SEMANAL,
                alimentacion
        );

        List<MovimientoAlerta> movimientos = List.of(
                new MovimientoAlerta(
                        LocalDate.of(2026, 12, 28), 25, alimentacion),
                new MovimientoAlerta(
                        LocalDate.of(2026, 12, 29), 40, transporte),
                new MovimientoAlerta(
                        LocalDate.of(2026, 12, 30), 15, alimentacion)
        );

        double acumulado = evaluador.calcularImporteAcumulado(
                alerta,
                movimientos,
                LocalDate.of(2026, 12, 30)
        );

        assertEquals(40.0, acumulado);
    }

    @Test
    void comparaCategoriasUtilizandoSuIgualdadDeDominio() {

        EvaluadorAlerta evaluador =
                new EvaluadorAlerta(new EstrategiaSemanal());

        Categoria categoriaEquivalente =
                new Categoria(5, "  ALIMENTACIÓN  ", false);

        Alerta alerta = new Alerta(
                100,
                PeriodicidadAlerta.SEMANAL,
                alimentacion
        );

        List<MovimientoAlerta> movimientos = List.of(
                new MovimientoAlerta(
                        LocalDate.of(2026, 12, 29),
                        30,
                        categoriaEquivalente)
        );

        assertEquals(30.0, evaluador.calcularImporteAcumulado(
                alerta,
                movimientos,
                LocalDate.of(2026, 12, 30)
        ));
    }

    @Test
    void calculaAcumuladoMensual() {

        EvaluadorAlerta evaluador =
                new EvaluadorAlerta(new EstrategiaMensual());

        Alerta alerta = new Alerta(
                100,
                PeriodicidadAlerta.MENSUAL,
                null
        );

        List<MovimientoAlerta> movimientos = List.of(
                new MovimientoAlerta(
                        LocalDate.of(2026, 12, 1), 30, alimentacion),
                new MovimientoAlerta(
                        LocalDate.of(2026, 12, 31), 20, transporte),
                new MovimientoAlerta(
                        LocalDate.of(2027, 1, 1), 50, alimentacion)
        );

        double acumulado = evaluador.calcularImporteAcumulado(
                alerta,
                movimientos,
                LocalDate.of(2026, 12, 15)
        );

        assertEquals(50.0, acumulado);
    }

    @Test
    void listaVaciaDevuelveAcumuladoCero() {

        EvaluadorAlerta evaluador =
                new EvaluadorAlerta(new EstrategiaSemanal());

        Alerta alerta = new Alerta(
                100,
                PeriodicidadAlerta.SEMANAL,
                null
        );

        assertEquals(0.0, evaluador.calcularImporteAcumulado(
                alerta,
                List.of(),
                LocalDate.of(2026, 12, 30)
        ));
    }

    @Test
    void noConsideraSuperadoUnLimiteCuandoElImporteEsIgual() {

        EvaluadorAlerta evaluador =
                new EvaluadorAlerta(new EstrategiaSemanal());

        Alerta alerta = new Alerta(
                100,
                PeriodicidadAlerta.SEMANAL,
                null
        );

        List<MovimientoAlerta> movimientos = List.of(
                new MovimientoAlerta(
                        LocalDate.of(2026, 12, 29), 60, alimentacion),
                new MovimientoAlerta(
                        LocalDate.of(2026, 12, 30), 40, transporte)
        );

        assertFalse(evaluador.haSuperadoLimite(
                alerta,
                movimientos,
                LocalDate.of(2026, 12, 30)
        ));
    }

    @Test
    void consideraSuperadoUnLimiteCuandoElImporteEsMayor() {

        EvaluadorAlerta evaluador =
                new EvaluadorAlerta(new EstrategiaSemanal());

        Alerta alerta = new Alerta(
                100,
                PeriodicidadAlerta.SEMANAL,
                null
        );

        List<MovimientoAlerta> movimientos = List.of(
                new MovimientoAlerta(
                        LocalDate.of(2026, 12, 29), 60, alimentacion),
                new MovimientoAlerta(
                        LocalDate.of(2026, 12, 30), 41, transporte)
        );

        assertTrue(evaluador.haSuperadoLimite(
                alerta,
                movimientos,
                LocalDate.of(2026, 12, 30)
        ));
    }

    @Test
    void rechazaEstrategiaNula() {

        assertThrows(NullPointerException.class,
                () -> new EvaluadorAlerta(null));
    }

    @Test
    void rechazaParametrosNulos() {

        EvaluadorAlerta evaluador =
                new EvaluadorAlerta(new EstrategiaSemanal());

        Alerta alerta = new Alerta(
                100,
                PeriodicidadAlerta.SEMANAL,
                null
        );

        LocalDate referencia = LocalDate.of(2026, 12, 30);

        assertThrows(NullPointerException.class,
                () -> evaluador.calcularImporteAcumulado(
                        null, List.of(), referencia));

        assertThrows(NullPointerException.class,
                () -> evaluador.calcularImporteAcumulado(
                        alerta, null, referencia));

        assertThrows(NullPointerException.class,
                () -> evaluador.calcularImporteAcumulado(
                        alerta, List.of(), null));
    }
}