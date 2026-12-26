package tds.gastos.negocio.modelo;

import java.time.LocalDateTime;
import java.util.Objects;

import com.google.common.base.Preconditions;

/**
 * Gasto registrado dentro de una cuenta compartida y asociado al participante que lo pagó.
 */
public class GastoCompartido {

    private Integer id;
    private double importe;
    private LocalDateTime fecha;
    private Categoria categoria;
    private String descripcion;
    private Participante pagador;

    public GastoCompartido(double importe, LocalDateTime fecha, Categoria categoria, Participante pagador) {
        this(null, importe, fecha, categoria, "", pagador);
    }

    public GastoCompartido(double importe, LocalDateTime fecha, Categoria categoria,
            String descripcion, Participante pagador) {
        this(null, importe, fecha, categoria, descripcion, pagador);
    }

    public GastoCompartido(Integer id, double importe, LocalDateTime fecha, Categoria categoria,
            String descripcion, Participante pagador) {
        Preconditions.checkArgument(id == null || id > 0, "El id del gasto compartido debe ser positivo");
        this.id = id;
        setImporte(importe);
        setFecha(fecha);
        setCategoria(categoria);
        setDescripcion(descripcion);
        setPagador(pagador);
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        Preconditions.checkNotNull(id, "El id no puede ser nulo");
        Preconditions.checkArgument(id > 0, "El id debe ser estrictamente positivo");
        this.id = id;
    }

    public double getImporte() {
        return importe;
    }

    public void setImporte(double importe) {
        Preconditions.checkArgument(Double.isFinite(importe) && importe > 0,
                "El importe del gasto compartido debe ser un número estrictamente mayor que 0");
        this.importe = importe;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        Preconditions.checkNotNull(fecha, "La fecha del gasto compartido no puede ser nula");
        this.fecha = fecha;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        Preconditions.checkNotNull(categoria, "La categoría del gasto compartido no puede ser nula");
        this.categoria = categoria;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = (descripcion == null) ? "" : descripcion.trim();
    }

    public Participante getPagador() {
        return pagador;
    }

    public void setPagador(Participante pagador) {
        Preconditions.checkNotNull(pagador, "El pagador del gasto compartido no puede ser nulo");
        this.pagador = pagador;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof GastoCompartido other)) {
            return false;
        }
        if (this.id == null || other.id == null) {
            return false;
        }
        return Objects.equals(this.id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return String.format("GastoCompartido[id=%s, fecha=%s, pagador=%s, categoria=%s, importe=%.2f€, descripcion='%s']",
                id, fecha, pagador.getNombre(), categoria.getNombre(), importe, descripcion);
    }
}