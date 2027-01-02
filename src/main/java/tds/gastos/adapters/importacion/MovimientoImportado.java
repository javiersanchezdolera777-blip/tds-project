package tds.gastos.adapters.importacion;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class MovimientoImportado {

    private final LocalDateTime fecha;
    private final String nombreCuenta;
    private final String medioPago;
    private final String nombreCategoria;
    private final String descripcion;
    private final String nombrePagador;
    private final BigDecimal importe;
    private final String moneda;

    public MovimientoImportado(
            LocalDateTime fecha,
            String nombreCuenta,
            String medioPago,
            String nombreCategoria,
            String descripcion,
            String nombrePagador,
            BigDecimal importe,
            String moneda) {

        if (fecha == null || nombreCuenta == null || nombreCuenta.isBlank()
                || medioPago == null || medioPago.isBlank()
                || nombreCategoria == null || nombreCategoria.isBlank()
                || nombrePagador == null || nombrePagador.isBlank()
                || importe == null || importe.signum() <= 0
                || moneda == null || moneda.isBlank()) {
            throw new IllegalArgumentException(
                    "Los datos del movimiento importado no son válidos");
        }

        this.fecha = fecha;
        this.nombreCuenta = nombreCuenta.trim();
        this.medioPago = medioPago.trim();
        this.nombreCategoria = nombreCategoria.trim();
        this.descripcion = descripcion == null ? "" : descripcion.trim();
        this.nombrePagador = nombrePagador.trim();
        this.importe = importe;
        this.moneda = moneda.trim();
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getNombreCuenta() {
        return nombreCuenta;
    }

    public String getMedioPago() {
        return medioPago;
    }

    public String getNombreCategoria() {
        return nombreCategoria;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getNombrePagador() {
        return nombrePagador;
    }

    public BigDecimal getImporte() {
        return importe;
    }

    public String getMoneda() {
        return moneda;
    }
}