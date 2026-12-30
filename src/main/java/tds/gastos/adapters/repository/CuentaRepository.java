package tds.gastos.adapters.repository;

import java.util.List;
import java.util.Optional;

import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.GastoCompartido;

public interface CuentaRepository {

    /** Devuelve todas las cuentas compartidas con sus participantes y gastos. */
    List<CuentaCompartida> getCuentas() throws ErrorPersistenciaException;

    /** Busca una cuenta compartida por su identificador. */
    CuentaCompartida findById(Integer id)
            throws ElementoNoEncontradoException, ErrorPersistenciaException;

    /** Busca una cuenta compartida por su nombre (ignorando mayúsculas/minúsculas). */
    Optional<CuentaCompartida> findByNombre(String nombre)
            throws ErrorPersistenciaException;

    /** Persiste una cuenta compartida nueva junto con sus participantes (y gastos iniciales si los hubiera). */
    void addCuenta(CuentaCompartida cuenta)
            throws ElementoExistenteException, ErrorPersistenciaException;

    /** Elimina una cuenta compartida y todos sus participantes y gastos asociados. */
    void removeCuenta(CuentaCompartida cuenta)
            throws ElementoNoEncontradoException, ErrorPersistenciaException;

    /** Añade un gasto compartido a una cuenta existente. */
    void addGastoCompartido(Integer cuentaId, GastoCompartido gasto)
            throws ElementoNoEncontradoException, ErrorPersistenciaException;

    /** Actualiza un gasto compartido existente dentro de una cuenta. */
    GastoCompartido updateGastoCompartido(Integer cuentaId, GastoCompartido gasto)
            throws ElementoNoEncontradoException, ErrorPersistenciaException;

    /** Elimina un gasto compartido existente dentro de una cuenta. */
    void removeGastoCompartido(Integer cuentaId, GastoCompartido gasto)
            throws ElementoNoEncontradoException, ErrorPersistenciaException;
}