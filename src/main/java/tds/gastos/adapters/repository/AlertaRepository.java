package tds.gastos.adapters.repository;

import java.util.List;

import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.modelo.Alerta;

public interface AlertaRepository {

    List<Alerta> getAlertas()
            throws ErrorPersistenciaException;

    Alerta findById(Integer id)
            throws ElementoNoEncontradoException, ErrorPersistenciaException;

    void addAlerta(Alerta alerta)
            throws ErrorPersistenciaException;

    void removeAlerta(Alerta alerta)
            throws ErrorPersistenciaException, ElementoNoEncontradoException;
}