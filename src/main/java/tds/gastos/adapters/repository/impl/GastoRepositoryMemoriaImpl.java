package tds.gastos.adapters.repository.impl;

import java.util.ArrayList;
import java.util.List;

import tds.gastos.adapters.repository.GastoRepository;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.negocio.modelo.Gasto;

/**
 * Repositorio de gastos en memoria, para probar sin base de datos.
 */
public class GastoRepositoryMemoriaImpl implements GastoRepository {

    private final List<Gasto> gastos = new ArrayList<>();
    private int siguienteId = 1;

    @Override
    public List<Gasto> getGastos() {
        return List.copyOf(gastos);
    }

    @Override
    public Gasto findById(Integer id) throws ElementoNoEncontradoException {
        return gastos.stream()
                .filter(g -> g.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new ElementoNoEncontradoException(
                        "No se ha encontrado el gasto con ID " + id));
    }

    @Override
    public void addGasto(Gasto gasto) {
        gasto.setId(siguienteId++);
        gastos.add(gasto);
    }

    @Override
    public void removeGasto(Gasto gasto) throws ElementoNoEncontradoException {
        gastos.remove(findById(gasto.getId()));
    }

    @Override
    public Gasto updateGasto(Gasto gasto) throws ElementoNoEncontradoException {
        gastos.set(gastos.indexOf(findById(gasto.getId())), gasto);
        return gasto;
    }
}
