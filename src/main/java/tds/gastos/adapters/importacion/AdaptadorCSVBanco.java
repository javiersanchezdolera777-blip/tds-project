package tds.gastos.adapters.importacion;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import tds.gastos.adapters.repository.exceptions.ErrorImportacionException;

public class AdaptadorCSVBanco implements ImportadorGastos {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("M/d/uuuu H:mm", Locale.US);

    private static final List<String> COLUMNAS_REQUERIDAS = List.of(
            "date", "account", "category", "subcategory",
            "note", "payer", "amount", "currency");

    @Override
    public List<MovimientoImportado> importar(Path fichero)
            throws ErrorImportacionException {

        if (fichero == null) {
            throw new IllegalArgumentException(
                    "El fichero no puede ser nulo");
        }

        List<MovimientoImportado> movimientos = new ArrayList<>();

        try (BufferedReader lector = Files.newBufferedReader(
                fichero, StandardCharsets.UTF_8)) {

            String cabecera = lector.readLine();

            if (cabecera == null) {
                throw new ErrorImportacionException(
                        "El fichero está vacío");
            }

            Map<String, Integer> indices = obtenerIndices(cabecera);

            String linea;
            int numeroLinea = 1;

            while ((linea = lector.readLine()) != null) {
                numeroLinea++;

                if (linea.isBlank()) {
                    continue;
                }

                try {
                    List<String> campos = separarCampos(linea);

                    if (campos.size() != indices.size()) {
                        throw new IllegalArgumentException(
                                "Número de columnas incorrecto");
                    }

                    movimientos.add(mapearMovimiento(campos, indices));

                } catch (IllegalArgumentException
                        | DateTimeParseException e) {
                    throw new ErrorImportacionException(
                            "Error en la línea " + numeroLinea
                                    + ": " + e.getMessage(), e);
                }
            }

        } catch (IOException e) {
            throw new ErrorImportacionException(
                    "No se ha podido leer el fichero", e);
        }

        return List.copyOf(movimientos);
    }

    private Map<String, Integer> obtenerIndices(String cabecera)
            throws ErrorImportacionException {

        List<String> columnas = separarCampos(cabecera);

        Map<String, Integer> indices = new HashMap<>();

        for (int i = 0; i < columnas.size(); i++) {
            String nombre = columnas.get(i).trim()
                    .toLowerCase(Locale.ROOT);

            if (i == 0) {
                nombre = nombre.replace("\uFEFF", "");
            }

            if (indices.put(nombre, i) != null) {
                throw new ErrorImportacionException(
                        "La cabecera contiene columnas duplicadas");
            }
        }

        for (String columna : COLUMNAS_REQUERIDAS) {
            if (!indices.containsKey(columna)) {
                throw new ErrorImportacionException(
                        "Falta la columna obligatoria: " + columna);
            }
        }

        return indices;
    }

    private MovimientoImportado mapearMovimiento(
            List<String> campos,
            Map<String, Integer> indices) {

        String fechaTexto = campo(campos, indices, "date");
        String cuenta = campo(campos, indices, "account");
        String medioPago = campo(campos, indices, "category");
        String categoria = campo(campos, indices, "subcategory");
        String descripcion = campo(campos, indices, "note");
        String pagador = campo(campos, indices, "payer");
        String importeTexto = campo(campos, indices, "amount");
        String moneda = campo(campos, indices, "currency");

        LocalDateTime fecha = LocalDateTime.parse(
                fechaTexto, FORMATO_FECHA);

        BigDecimal importe = new BigDecimal(importeTexto);

        if (importe.signum() <= 0) {
            throw new IllegalArgumentException(
                    "El importe debe ser mayor que cero");
        }

        if (!"EUR".equalsIgnoreCase(moneda)) {
            throw new IllegalArgumentException(
                    "Moneda no soportada: " + moneda
                            + ". Solo se admiten euros");
        }

        return new MovimientoImportado(
                fecha,
                cuenta,
                medioPago,
                categoria,
                descripcion,
                pagador,
                importe,
                moneda.toUpperCase(Locale.ROOT));
    }

    private String campo(
            List<String> campos,
            Map<String, Integer> indices,
            String nombre) {

        return campos.get(indices.get(nombre)).trim();
    }

    private List<String> separarCampos(String linea) {

        List<String> campos = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean entreComillas = false;

        for (int i = 0; i < linea.length(); i++) {
            char caracter = linea.charAt(i);

            if (caracter == '"') {
                if (entreComillas
                        && i + 1 < linea.length()
                        && linea.charAt(i + 1) == '"') {
                    campo.append('"');
                    i++;
                } else {
                    entreComillas = !entreComillas;
                }

            } else if (caracter == ',' && !entreComillas) {
                campos.add(campo.toString());
                campo.setLength(0);

            } else {
                campo.append(caracter);
            }
        }

        if (entreComillas) {
            throw new IllegalArgumentException(
                    "Hay comillas sin cerrar en una fila");
        }

        campos.add(campo.toString());

        return campos;
    }
}