package tds.gastos.negocio.estrategias.alertas;

import java.time.LocalDate;
import java.time.YearMonth;

public class EstrategiaMensual implements EstrategiaPeriodoAlerta {

    @Override
    public boolean perteneceAlMismoPeriodo(
            LocalDate fechaMovimiento,
            LocalDate fechaReferencia) {

        if (fechaMovimiento == null || fechaReferencia  == null) {
            throw new NullPointerException(
                    "Las fechas no pueden ser nulas");
        }

        YearMonth mesMovimiento = YearMonth.from(fechaMovimiento);
        YearMonth mesReferencia = YearMonth.from(fechaReferencia);
        return mesMovimiento.equals(mesReferencia);
    }
}