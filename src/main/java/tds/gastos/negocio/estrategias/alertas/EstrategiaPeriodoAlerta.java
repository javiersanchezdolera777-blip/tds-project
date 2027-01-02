package tds.gastos.negocio.estrategias.alertas;

import java.time.LocalDate;

public interface EstrategiaPeriodoAlerta {
	 boolean perteneceAlMismoPeriodo(
	            LocalDate fechaMovimiento,
	            LocalDate fechaReferencia);
}
