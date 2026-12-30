package tds.gastos.negocio.modelo;

import java.util.Locale;
import java.util.Objects;

import com.google.common.base.Preconditions;

/**
 * Miembro de una cuenta compartida, identificado por su nombre dentro de la cuenta
 * y el porcentaje de gasto que asume.
 */
public class Participante {

    private Integer id;
    private final String nombre;
    private final double porcentaje;
    private final boolean usuarioLocal;

    public Participante(String nombre, double porcentaje) {
        this(null, nombre, porcentaje, false);
    }

    public Participante(String nombre, double porcentaje, boolean usuarioLocal) {
        this(null, nombre, porcentaje, usuarioLocal);
    }

    public Participante(Integer id, String nombre, double porcentaje, boolean usuarioLocal) {
        Preconditions.checkArgument(id == null || id > 0, "El id del participante debe ser positivo");
        Preconditions.checkNotNull(nombre, "El nombre del participante no puede ser nulo");

        String nombreNormalizado = nombre.trim();
        Preconditions.checkArgument(!nombreNormalizado.isEmpty(),
                "El nombre del participante no puede estar vacío");
        Preconditions.checkArgument(Double.isFinite(porcentaje) && porcentaje > 0 && porcentaje < 100,
                "El porcentaje de participación debe estar estrictamente entre 0 y 100");

        this.id = id;
        this.nombre = nombreNormalizado;
        this.porcentaje = porcentaje;
        this.usuarioLocal = usuarioLocal;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        Preconditions.checkNotNull(id, "El id no puede ser nulo");
        Preconditions.checkArgument(id > 0, "El id debe ser estrictamente positivo");
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public double getPorcentaje() {
        return porcentaje;
    }

    public boolean isUsuarioLocal() {
        return usuarioLocal;
    }

    private String getNombreNormalizado() {
        return nombre.toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Participante other)) {
            return false;
        }
        return Objects.equals(getNombreNormalizado(), other.getNombreNormalizado());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getNombreNormalizado());
    }

    @Override
    public String toString() {
        return nombre;
    }
}