package tds.gastos.adapters.importacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tds.gastos.adapters.repository.exceptions.ErrorImportacionException;

class ImportadorCSVBancoFactoryTest {
    @TempDir
    Path directorioTemporal;
    private final ImportadorCSVBancoFactory factory =new ImportadorCSVBancoFactory();

    @Test
    void crearImportadorDevuelveAdaptadorCSVBanco() {
        ImportadorGastos importador= factory.crearImportador();
        assertInstanceOf(AdaptadorCSVBanco.class, importador);
    }

    @Test
    void importarDelegaEnElAdaptadorCreado() throws Exception {
        String csv= "Date,Account,Category,Subcategory,Note,"
                + "Payer,Amount,Currency\n"
                + "2/28/2022 11:56,Personal,con tarjeta,Comida,"
                + "Compra,Me,18.50,EUR\n";

        Path fichero = directorioTemporal.resolve("gastos.csv");

        Files.writeString(fichero, csv, StandardCharsets.UTF_8);

        List<MovimientoImportado> movimientos =
                factory.importar(fichero);

        assertEquals(1,movimientos.size());
        assertEquals("Personal",
                movimientos.get(0).getNombreCuenta());
        assertEquals("Comida",
                movimientos.get(0).getNombreCategoria());
        assertEquals("18.50",
                movimientos.get(0).getImporte().toPlainString());
    }

    @Test
    void importarPropagaLosErroresDelAdaptador() throws Exception {
        Path fichero =  directorioTemporal.resolve("vacio.csv");

        Files.writeString(fichero, "", StandardCharsets.UTF_8);

        assertThrows(
                ErrorImportacionException.class,
                () -> factory.importar(fichero));
    }
}