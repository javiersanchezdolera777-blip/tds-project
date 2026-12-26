package tds.gastos.negocio.estrategias.alertas;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;


// Estrategia que considera la semana de lunes a domingo.

public class EstrategiaSemanal implements EstrategiaPeriodoAlerta {

    @Override
    public boolean perteneceAlMismoPeriodo(
            LocalDate fechaMovimiento,
            LocalDate fechaReferencia) {

        if (fechaMovimiento == null || fechaReferencia == null) {
            throw new NullPointerException(
                    "Las fechas no pueden ser nulas");
        }

        LocalDate inicioSemana = fechaReferencia.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        LocalDate finSemana = inicioSemana.plusDays(6);

        return !fechaMovimiento.isBefore(inicioSemana)
                && !fechaMovimiento.isAfter(finSemana);
    }
}