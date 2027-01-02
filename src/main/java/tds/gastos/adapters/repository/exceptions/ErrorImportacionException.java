package tds.gastos.adapters.repository.exceptions;

public class ErrorImportacionException extends Exception {

    public ErrorImportacionException(String mensaje) {
        super(mensaje);
    }

    public ErrorImportacionException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}