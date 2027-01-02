package tds.gastos.adapters.importacion;

import java.nio.file.Path;
import java.util.List;

import tds.gastos.adapters.repository.exceptions.ErrorImportacionException;

public interface ImportadorGastos {

    List<MovimientoImportado> importar(Path fichero)
            throws ErrorImportacionException;
}