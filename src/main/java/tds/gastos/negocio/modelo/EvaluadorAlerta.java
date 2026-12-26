package tds.gastos.negocio.modelo;

import java.time.LocalDate;
import java.util.List;

import tds.gastos.negocio.estrategias.alertas.EstrategiaPeriodoAlerta;

public class EvaluadorAlerta {

    private final EstrategiaPeriodoAlerta estrategia;
    
    public EvaluadorAlerta(EstrategiaPeriodoAlerta estrategia) {
        if (estrategia ==null) {
            throw new NullPointerException(
                    "La estrategia de periodo no puede ser nula");
        }

        this.estrategia = estrategia;
    }

     // Calcula el importe acumulado de una alerta en el periodo indicado.
    public double calcularImporteAcumulado( Alerta alerta, List<MovimientoAlerta> movimientos, LocalDate fechaReferencia) {

        if (alerta == null) {
            throw new NullPointerException(
                    "La alerta no puede ser nula");
        }

        if (movimientos == null) {
            throw new NullPointerException(
                    "La lista de movimientos no puede ser nula");
        }

        if (fechaReferencia ==null) {
            throw new NullPointerException(
                    "La fecha de referencia no puede ser nula");
        }

        return movimientos.stream()
                .filter(movimiento ->
                        estrategia.perteneceAlMismoPeriodo(
                                movimiento.getFecha(),
                                fechaReferencia))
                .filter(movimiento ->
                        alerta.getCategoria() == null
                        || alerta.getCategoria().equals(
                                movimiento.getCategoria()))
                .mapToDouble(MovimientoAlerta::getImporte)
                .sum();
    }

    public boolean haSuperadoLimite(Alerta alerta, List<MovimientoAlerta> movimientos, LocalDate fechaReferencia) {
        return calcularImporteAcumulado(alerta, movimientos,fechaReferencia) > alerta.getLimite();
    }
}