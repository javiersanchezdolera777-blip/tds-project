package tds.gastos.adapters.importacion;

import java.nio.file.Path;
import java.util.List;

import tds.gastos.adapters.repository.exceptions.ErrorImportacionException;

/**
 * Creador abstracto del patrón Factory Method.
 */
public abstract class ImportadorGastosFactory {
    public abstract ImportadorGastos crearImportador();
    public List<MovimientoImportado> importar(Path fichero)
            throws ErrorImportacionException {

        ImportadorGastos importador = crearImportador();

        return importador.importar(fichero);
    }
}