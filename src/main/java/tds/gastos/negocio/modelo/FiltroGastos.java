package tds.gastos.negocio.modelo;

import java.time.LocalDate;
import java.time.Month;
import java.util.Collection;
import java.util.Set;

import com.google.common.base.Preconditions;

/**
 * Condiciones para elegir gastos: meses, intervalo de fechas y categorías.
 * Un gasto tiene que cumplirlas todas. Las que están vacías no se miran.
 * No se puede modificar: para cambiar el filtro se crea otro.
 */
public class FiltroGastos {

    private final Set<Month> meses;
    private final LocalDate desde;
    private final LocalDate hasta;
    private final Set<Categoria> categorias;

    /**
     * @param meses      meses que se aceptan, de cualquier año (vacío = todos)
     * @param desde      primer día, incluido (null = sin límite)
     * @param hasta      último día, incluido (null = sin límite)
     * @param categorias categorías que se aceptan (vacío = todas)
     */
    public FiltroGastos(Collection<Month> meses, LocalDate desde, LocalDate hasta,
            Collection<Categoria> categorias) {
        Preconditions.checkNotNull(meses, "Los meses no pueden ser nulos");
        Preconditions.checkNotNull(categorias, "Las categorías no pueden ser nulas");
        Preconditions.checkArgument(desde == null || hasta == null || !desde.isAfter(hasta),
                "La fecha inicial no puede ser posterior a la final");
        this.meses = Set.copyOf(meses);
        this.desde = desde;
        this.hasta = hasta;
        this.categorias = Set.copyOf(categorias);
    }

    /** Filtro que deja pasar todos los gastos. */
    public static FiltroGastos sinFiltro() {
        return new FiltroGastos(Set.of(), null, null, Set.of());
    }

    public boolean estaVacio() {
        return meses.isEmpty() && desde == null && hasta == null && categorias.isEmpty();
    }

    /** Indica si el gasto cumple todas las condiciones. */
    public boolean cumple(Gasto gasto) {
        LocalDate dia = gasto.getFecha().toLocalDate();
        return cumpleMes(dia) && cumpleIntervalo(dia) && cumpleCategoria(gasto.getCategoria());
    }

    private boolean cumpleMes(LocalDate dia) {
        return meses.isEmpty() || meses.contains(dia.getMonth());
    }

    private boolean cumpleIntervalo(LocalDate dia) {
        return (desde == null || !dia.isBefore(desde)) && (hasta == null || !dia.isAfter(hasta));
    }

    private boolean cumpleCategoria(Categoria categoria) {
        return categorias.isEmpty() || categorias.contains(categoria);
    }
}
