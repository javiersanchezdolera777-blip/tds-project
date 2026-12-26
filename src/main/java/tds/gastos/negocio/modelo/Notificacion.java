package tds.gastos.negocio.modelo;

import java.time.LocalDateTime;

public class Notificacion {

    private Integer id;
    private final LocalDateTime fecha;
    private final String detalleAlerta;
    private final double importeAcumulado;
    private boolean leida;

    public Notificacion(LocalDateTime fecha, String detalleAlerta,double importeAcumulado) {
        this(null, fecha, detalleAlerta, importeAcumulado, false);
    }

    // Constructor completo
    public Notificacion(Integer id, LocalDateTime fecha,
            String detalleAlerta, double importeAcumulado,
            boolean leida) {

        if (id != null && id <= 0) {
            throw new IllegalArgumentException(
                    "El id de la notificación debe ser positivo");
        }

        if (fecha == null) {
            throw new NullPointerException(
                    "La fecha de la notificación no puede ser nula");
        }

        if (detalleAlerta == null) {
            throw new NullPointerException(
                    "El detalle de la alerta no puede ser nulo");
        }

        String detalleNormalizado = detalleAlerta.trim();

        if (detalleNormalizado.isEmpty()) {
            throw new IllegalArgumentException(
                    "El detalle de la alerta no puede estar vacío");
        }

        if (!Double.isFinite(importeAcumulado)
                || importeAcumulado <= 0) {
            throw new IllegalArgumentException(
                    "El importe acumulado debe ser un número mayor que 0");
        }

        this.id = id;
        this.fecha = fecha;
        this.detalleAlerta = detalleNormalizado;
        this.importeAcumulado = importeAcumulado;
        this.leida = leida;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        if (id == null) {
            throw new NullPointerException(
                    "El id no puede ser nulo"
            );
        }

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "El id debe ser estrictamente positivo"
            );
        }

        this.id = id;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getDetalleAlerta() {
        return detalleAlerta;
    }

    public double getImporteAcumulado() {
        return importeAcumulado;
    }

    public boolean isLeida() {
        return leida;
    }

    public void marcarComoLeida() {
        this.leida = true;
    }
}