package tds.gastos.negocio.modelo;

import java.time.LocalDate;

//movimiento economico
public class MovimientoAlerta {

    private final LocalDate fecha;
    private final double importe;
    private final Categoria categoria;

    public MovimientoAlerta(LocalDate fecha,double importe, Categoria categoria) {

        if (fecha == null) {
            throw new NullPointerException(
                    "La fecha del movimiento no puede ser nula");
        }

        if (!Double.isFinite(importe) || importe<= 0) {
            throw new IllegalArgumentException(
                    "El importe debe ser un número estrictamente mayor que 0");
        }

        if (categoria == null) {
            throw new NullPointerException(
                    "La categoría del movimiento no puede ser nula");
        }

        this.fecha = fecha;
        this.importe= importe;
        this.categoria = categoria;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public double getImporte() {
        return importe;
    }

    public Categoria getCategoria() {
        return categoria;
    }
}