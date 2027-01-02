package tds.gastos.adapters.importacion;
public class ImportadorCSVBancoFactory
        extends ImportadorGastosFactory {

    @Override
    public ImportadorGastos crearImportador() {
        return new AdaptadorCSVBanco();
    }
}