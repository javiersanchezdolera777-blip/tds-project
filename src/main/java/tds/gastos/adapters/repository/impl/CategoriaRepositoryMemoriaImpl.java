package tds.gastos.adapters.repository.impl;

import java.util.ArrayList;
import java.util.List;

import tds.gastos.adapters.repository.CategoriaRepository;
import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.negocio.modelo.Categoria;

/**
 * Repositorio de categorías en memoria, para probar sin base de datos.
 */
public class CategoriaRepositoryMemoriaImpl implements CategoriaRepository {

    private final List<Categoria> categorias = new ArrayList<>();
    private int siguienteId = 1;

    @Override
    public List<Categoria> getCategorias() {
        return List.copyOf(categorias);
    }

    @Override
    public Categoria findById(Integer id) throws ElementoNoEncontradoException {
        return categorias.stream()
                .filter(c -> c.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new ElementoNoEncontradoException(
                        "No se ha encontrado la categoría con ID " + id));
    }

    @Override
    public Categoria findByNombre(String nombre) throws ElementoNoEncontradoException {
        return categorias.stream()
                .filter(c -> nombre != null && c.getNombre().equalsIgnoreCase(nombre.trim()))
                .findFirst()
                .orElseThrow(() -> new ElementoNoEncontradoException(
                        "No se ha encontrado la categoría " + nombre));
    }

    @Override
    public void addCategoria(Categoria categoria) throws ElementoExistenteException {
        // Dos categorías son iguales si tienen el mismo nombre (sin mirar mayúsculas)
        if (categorias.contains(categoria)) {
            throw new ElementoExistenteException(
                    "Ya existe una categoría con el nombre " + categoria.getNombre());
        }
        categoria.setId(siguienteId++);
        categorias.add(categoria);
    }
}
