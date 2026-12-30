package tds.gastos.negocio.modelo;

public class Alerta {
	private Integer id;
    private final double limite;
    private final PeriodicidadAlerta periodicidad;
    private final Categoria categoria;
    
    public Alerta(double limite, PeriodicidadAlerta periodicidad,
            Categoria categoria) {
        this(null, limite, periodicidad, categoria);
    }
    
    
    public Alerta(Integer id, double limite, PeriodicidadAlerta periodicidad, Categoria categoria) {

        if (id != null && id <= 0) {
            throw new IllegalArgumentException(
                    "El id de la alerta debe ser positivo");
        }

        if (!Double.isFinite(limite) || limite <= 0) {
            throw new IllegalArgumentException(
                    "El limite de gasto debe ser un número estrictamente mayor que 0");
        }
        if (periodicidad ==null) {
            throw new NullPointerException(
                    "La periodicidad de la alerta no puede ser nula");
        }

        this.id = id;
        this.limite = limite;
        this.periodicidad = periodicidad;
        this.categoria = categoria;
    }

    public Integer getId() {
        return id;
    }
    
    public void setId(Integer id) {
        if (id == null) {
            throw new NullPointerException("El id no puede ser nulo");}
        if (id <= 0) {
            throw new IllegalArgumentException(
                    "El id debe ser estrictamente positivo");
        }
        this.id = id;
    }

    public double getLimite() {
        return limite;
    }

    public PeriodicidadAlerta getPeriodicidad() {
        return periodicidad;
    }

    public Categoria getCategoria() {
        return categoria;
    }
}
