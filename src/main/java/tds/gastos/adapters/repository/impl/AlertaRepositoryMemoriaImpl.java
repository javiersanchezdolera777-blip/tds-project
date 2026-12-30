package tds.gastos.adapters.repository.impl;

import java.util.ArrayList;
import java.util.List;

import tds.gastos.adapters.repository.AlertaRepository;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.negocio.modelo.Alerta;

public class AlertaRepositoryMemoriaImpl implements AlertaRepository {

    private final List<Alerta> alertas = new ArrayList<>();
    private int siguienteId = 1;

    @Override
    public List<Alerta> getAlertas() {
        return List.copyOf(alertas);
    }

    @Override
    public Alerta findById(Integer id)
            throws ElementoNoEncontradoException {

        return alertas.stream()
                .filter(alerta -> alerta.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new ElementoNoEncontradoException(
                        "No se ha encontrado la alerta con ID " + id));
    }

    @Override
    public void addAlerta(Alerta alerta) {
        alerta.setId(siguienteId++);
        alertas.add(alerta);
    }

    @Override
    public void removeAlerta(Alerta alerta)
            throws ElementoNoEncontradoException {

        alertas.remove(findById(alerta.getId()));
    }
}