package tds.gastos.adapters.importacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import tds.gastos.adapters.repository.exceptions.ErrorImportacionException;

class AdaptadorCSVBancoTest {

    @TempDir
    Path directorioTemporal;

    private AdaptadorCSVBanco adaptador;

    private static final String CABECERA =
            "Date,Account,Category,Subcategory,Note,Payer,Amount,Currency";

    @BeforeEach
    void setUp() {
        adaptador = new AdaptadorCSVBanco();
    }

    private Path crearCSV(String contenido) throws Exception {
        Path fichero = directorioTemporal.resolve("gastos.csv");

        Files.writeString(
                fichero,
                contenido,
                StandardCharsets.UTF_8);

        return fichero;
    }

    @Test
    void importarCSVRecuperaTodosLosCamposDelMovimiento() throws Exception {

        String csv = CABECERA + "\n"
                + "3/2/2022 10:11,Personal,con tarjeta,Comida,"
                + "Desayuno en cafetería,Me,4.50,EUR\n";

        List<MovimientoImportado> movimientos =
                adaptador.importar(crearCSV(csv));

        assertEquals(1, movimientos.size());

        MovimientoImportado movimiento = movimientos.get(0);

        assertEquals(
                LocalDateTime.of(2022, 3, 2, 10, 11),
                movimiento.getFecha());

        assertEquals("Personal", movimiento.getNombreCuenta());
        assertEquals("con tarjeta", movimiento.getMedioPago());
        assertEquals("Comida", movimiento.getNombreCategoria());
        assertEquals("Desayuno en cafetería", movimiento.getDescripcion());
        assertEquals("Me", movimiento.getNombrePagador());
        assertEquals(new BigDecimal("4.50"), movimiento.getImporte());
        assertEquals("EUR", movimiento.getMoneda());
    }

    @Test
    void importarCSVIdentificaCorrectamenteUnaCuentaCompartida()
            throws Exception {

        String csv = CABECERA + "\n"
                + "3/2/2022 10:11,Compartida 1,efectivo,"
                + "Transporte Público,Billetes de metro,"
                + "Anthony,6.00,EUR\n";

        List<MovimientoImportado> movimientos =
                adaptador.importar(crearCSV(csv));

        MovimientoImportado movimiento = movimientos.get(0);

        assertEquals("Compartida 1", movimiento.getNombreCuenta());
        assertEquals("Anthony", movimiento.getNombrePagador());
        assertEquals("Transporte Público", movimiento.getNombreCategoria());
        assertEquals(new BigDecimal("6.00"), movimiento.getImporte());
    }

    @Test
    void importarCSVRespetaComasYComillasDentroDeLosCampos()
            throws Exception {

        String csv = CABECERA + "\n"
                + "3/2/2022 10:11,Personal,con tarjeta,Comida,"
                + "\"Compra, con \"\"detalle\"\"\",Me,12.50,EUR\n";

        List<MovimientoImportado> movimientos =
                adaptador.importar(crearCSV(csv));

        assertEquals(
                "Compra, con \"detalle\"",
                movimientos.get(0).getDescripcion());
    }

    @Test
    void importarCSVIgnoraLineasVacias() throws Exception {

        String csv = CABECERA + "\n\n"
                + "3/2/2022 10:11,Personal,con tarjeta,Comida,"
                + "Desayuno,Me,4.50,EUR\n\n";

        List<MovimientoImportado> movimientos =
                adaptador.importar(crearCSV(csv));

        assertEquals(1, movimientos.size());
    }

    @Test
    void importarCSVPermiteCabecerasEnDistintoOrden() throws Exception {

        String csv = "Amount,Currency,Date,Account,Category,"
                + "Subcategory,Note,Payer\n"
                + "12.75,EUR,3/2/2022 10:11,Personal,"
                + "con tarjeta,Comida,Desayuno,Me\n";

        List<MovimientoImportado> movimientos =
                adaptador.importar(crearCSV(csv));

        assertEquals(new BigDecimal("12.75"),
                movimientos.get(0).getImporte());

        assertEquals("Comida",
                movimientos.get(0).getNombreCategoria());
    }

    @Test
    void importarCSVDevuelveUnaListaInmodificable() throws Exception {

        String csv = CABECERA + "\n"
                + "3/2/2022 10:11,Personal,con tarjeta,Comida,"
                + "Desayuno,Me,4.50,EUR\n";

        List<MovimientoImportado> movimientos =
                adaptador.importar(crearCSV(csv));

        assertThrows(
                UnsupportedOperationException.class,
                () -> movimientos.add(null));
    }

    @Test
    void importarCSVConFechaIncorrectaIndicaLaLineaDelError()
            throws Exception {

        String csv = CABECERA + "\n"
                + "fecha-invalida,Personal,con tarjeta,Comida,"
                + "Desayuno,Me,4.50,EUR\n";

        ErrorImportacionException excepcion = assertThrows(
                ErrorImportacionException.class,
                () -> adaptador.importar(crearCSV(csv)));

        assertTrue(excepcion.getMessage().contains("línea 2"));
    }

    @Test
    void importarCSVConImporteIncorrectoLanzaExcepcion()
            throws Exception {

        String csv = CABECERA + "\n"
                + "3/2/2022 10:11,Personal,con tarjeta,Comida,"
                + "Desayuno,Me,importe-invalido,EUR\n";

        assertThrows(
                ErrorImportacionException.class,
                () -> adaptador.importar(crearCSV(csv)));
    }

    @Test
    void importarCSVConMonedaNoSoportadaLanzaExcepcion()
            throws Exception {

        String csv = CABECERA + "\n"
                + "3/2/2022 10:11,Personal,con tarjeta,Comida,"
                + "Desayuno,Me,4.50,USD\n";

        assertThrows(
                ErrorImportacionException.class,
                () -> adaptador.importar(crearCSV(csv)));
    }

    @Test
    void importarCSVConColumnaObligatoriaAusenteLanzaExcepcion()
            throws Exception {

        String csv = "Date,Account,Category,Note,Payer,Amount,Currency\n";

        assertThrows(
                ErrorImportacionException.class,
                () -> adaptador.importar(crearCSV(csv)));
    }

    @Test
    void importarCSVConComillasSinCerrarLanzaExcepcion()
            throws Exception {

        String csv = CABECERA + "\n"
                + "3/2/2022 10:11,Personal,con tarjeta,Comida,"
                + "\"Desayuno,Me,4.50,EUR\n";

        assertThrows(
                ErrorImportacionException.class,
                () -> adaptador.importar(crearCSV(csv)));
    }
}