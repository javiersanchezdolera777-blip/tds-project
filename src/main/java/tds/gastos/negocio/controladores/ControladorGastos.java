package tds.gastos.negocio.controladores;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.google.common.base.Preconditions;

import tds.gastos.adapters.repository.CategoriaRepository;
import tds.gastos.adapters.repository.GastoRepository;
import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.FiltroGastos;
import tds.gastos.negocio.modelo.Gasto;

/**
 * Operaciones sobre gastos y categorías. No sabe nada de JavaFX, así que lo
 * usan igual la interfaz gráfica y la línea de comandos.
 */
public class ControladorGastos {

    private static final List<String> CATEGORIAS_PREDEFINIDAS =
            List.of("Alimentación", "Transporte", "Entretenimiento");

    private final GastoRepository gastoRepository;
    private final CategoriaRepository categoriaRepository;

    // Los repositorios llegan de fuera (los crea Configuracion)
    public ControladorGastos(GastoRepository gastoRepository, CategoriaRepository categoriaRepository)
            throws ErrorPersistenciaException {
        this.gastoRepository = Preconditions.checkNotNull(gastoRepository);
        this.categoriaRepository = Preconditions.checkNotNull(categoriaRepository);
        crearCategoriasPredefinidas();
    }

    /** Devuelve los gastos, del más reciente al más antiguo. */
    public List<Gasto> getGastos() throws ErrorPersistenciaException {
        return gastoRepository.getGastos().stream()
                .sorted(Comparator.comparing(Gasto::getFecha).reversed())
                .toList();
    }

    /** Devuelve solo los gastos que cumplen el filtro, en el mismo orden. */
    public List<Gasto> getGastos(FiltroGastos filtro) throws ErrorPersistenciaException {
        Preconditions.checkNotNull(filtro, "El filtro no puede ser nulo");
        return getGastos().stream()
                .filter(filtro::cumple)
                .toList();
    }

    /** Suma lo gastado en cada categoría, de la que más a la que menos, con los gastos del filtro. */
    public Map<Categoria, Double> getTotalPorCategoria(FiltroGastos filtro) throws ErrorPersistenciaException {
        Map<Categoria, Double> totales = getGastos(filtro).stream()
                .collect(Collectors.groupingBy(Gasto::getCategoria, Collectors.summingDouble(Gasto::getImporte)));
        // LinkedHashMap conserva el orden en que se añaden
        Map<Categoria, Double> ordenados = new LinkedHashMap<>();
        totales.entrySet().stream()
                .sorted(Map.Entry.<Categoria, Double>comparingByValue().reversed())
                .forEach(e -> ordenados.put(e.getKey(), e.getValue()));
        return ordenados;
    }

    /** Busca un gasto por su id (lo necesita la línea de comandos). */
    public Gasto getGasto(Integer id) throws ElementoNoEncontradoException, ErrorPersistenciaException {
        Preconditions.checkNotNull(id, "El id no puede ser nulo");
        return gastoRepository.findById(id);
    }

    /** Registra un gasto nuevo. Las precondiciones de los datos las comprueba Gasto. */
    public Gasto registrarGasto(double importe, LocalDateTime fecha, Categoria categoria, String descripcion)
            throws ErrorPersistenciaException {
        Gasto gasto = new Gasto(importe, fecha, categoria, descripcion);
        gastoRepository.addGasto(gasto);
        return gasto;
    }

    /** Cambia los datos de un gasto que ya existe. */
    public Gasto modificarGasto(Integer id, double importe, LocalDateTime fecha, Categoria categoria,
            String descripcion) throws ElementoNoEncontradoException, ErrorPersistenciaException {
        Preconditions.checkNotNull(id, "El id no puede ser nulo");
        // Se crea otro objeto con el mismo id: si algo falla, el original no se queda a medias
        return gastoRepository.updateGasto(new Gasto(id, importe, fecha, categoria, descripcion));
    }

    public void borrarGasto(Integer id) throws ElementoNoEncontradoException, ErrorPersistenciaException {
        gastoRepository.removeGasto(getGasto(id));
    }

    /** Devuelve las categorías ordenadas por nombre. */
    public List<Categoria> getCategorias() throws ErrorPersistenciaException {
        return categoriaRepository.getCategorias().stream()
                .sorted(Comparator.comparing(Categoria::getNombre, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** Crea una categoría del usuario. No puede repetir el nombre de otra. */
    public Categoria crearCategoria(String nombre) throws ElementoExistenteException, ErrorPersistenciaException {
        Categoria categoria = new Categoria(nombre);
        categoriaRepository.addCategoria(categoria);
        return categoria;
    }

    // Solo añade las que falten, así que se puede llamar en cada arranque
    private void crearCategoriasPredefinidas() throws ErrorPersistenciaException {
        List<Categoria> existentes = categoriaRepository.getCategorias();
        for (String nombre : CATEGORIAS_PREDEFINIDAS) {
            Categoria categoria = new Categoria(nombre, true);
            if (!existentes.contains(categoria)) {
                try {
                    categoriaRepository.addCategoria(categoria);
                } catch (ElementoExistenteException e) {
                    throw new IllegalStateException("Se acaba de comprobar que no existía " + nombre, e);
                }
            }
        }
    }
}
