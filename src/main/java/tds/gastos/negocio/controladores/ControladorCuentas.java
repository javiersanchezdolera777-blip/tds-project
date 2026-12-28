package tds.gastos.negocio.controladores;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.google.common.base.Preconditions;

import tds.gastos.adapters.repository.CuentaRepository;
import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.modelo.GastoCompartido;
import tds.gastos.negocio.modelo.Participante;

/**
 * Operaciones sobre cuentas compartidas y sus gastos.
 * No depende de JavaFX, así que lo usan la interfaz gráfica, la CLI y el importador.
 */
public class ControladorCuentas {

    private final CuentaRepository cuentaRepository;

    public ControladorCuentas(CuentaRepository cuentaRepository) {
        this.cuentaRepository = Preconditions.checkNotNull(
                cuentaRepository, "El repositorio de cuentas no puede ser nulo");
    }

    /** Devuelve todas las cuentas ordenadas alfabéticamente por nombre. */
    public List<CuentaCompartida> getCuentas() throws ErrorPersistenciaException {
        return cuentaRepository.getCuentas().stream()
                .sorted(Comparator.comparing(CuentaCompartida::getNombre, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** Busca una cuenta por su identificador. */
    public CuentaCompartida getCuenta(Integer id)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        Preconditions.checkNotNull(id, "El id de la cuenta no puede ser nulo");
        return cuentaRepository.findById(id);
    }

    /** Busca una cuenta por su nombre (sin distinguir mayúsculas/minúsculas). */
    public Optional<CuentaCompartida> buscarPorNombre(String nombre)
            throws ErrorPersistenciaException {
        return cuentaRepository.findByNombre(nombre);
    }

    /** Crea una cuenta compartida con reparto equitativo. */
    public CuentaCompartida crearCuentaEquitativa(String nombre, List<String> nombresParticipantes)
            throws ElementoExistenteException, ErrorPersistenciaException {
        return crearCuentaEquitativa(nombre, nombresParticipantes, null);
    }

    /** Crea una cuenta equitativa marcando opcionalmente qué participante es el usuario local. */
    public CuentaCompartida crearCuentaEquitativa(String nombre, List<String> nombresParticipantes,
            String nombreUsuarioLocal) throws ElementoExistenteException, ErrorPersistenciaException {
        CuentaCompartida cuenta = CuentaCompartida.crearEquitativa(
                nombre, nombresParticipantes, nombreUsuarioLocal);
        cuentaRepository.addCuenta(cuenta);
        return cuenta;
    }

    /** Crea una cuenta compartida con reparto por porcentajes (deben sumar 100%). */
    public CuentaCompartida crearCuentaPorPorcentajes(String nombre, Map<String, Double> porcentajesPorNombre)
            throws ElementoExistenteException, ErrorPersistenciaException {
        return crearCuentaPorPorcentajes(nombre, porcentajesPorNombre, null);
    }

    /** Crea una cuenta por porcentajes marcando opcionalmente qué participante es el usuario local. */
    public CuentaCompartida crearCuentaPorPorcentajes(String nombre, Map<String, Double> porcentajesPorNombre,
            String nombreUsuarioLocal) throws ElementoExistenteException, ErrorPersistenciaException {
        CuentaCompartida cuenta = CuentaCompartida.crearPorPorcentajes(
                nombre, porcentajesPorNombre, nombreUsuarioLocal);
        cuentaRepository.addCuenta(cuenta);
        return cuenta;
    }

    /** Elimina una cuenta compartida junto con sus participantes y gastos asociados. */
    public void borrarCuenta(Integer id)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        cuentaRepository.removeCuenta(getCuenta(id));
    }

    /** Devuelve los gastos de una cuenta, del más reciente al más antiguo. */
    public List<GastoCompartido> getGastosCuenta(Integer cuentaId)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        return getCuenta(cuentaId).getGastos().stream()
                .sorted(Comparator.comparing(GastoCompartido::getFecha).reversed())
                .toList();
    }

    /** Devuelve el saldo pendiente de cada participante en una cuenta. */
    public Map<Participante, Double> getSaldos(Integer cuentaId)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        return getCuenta(cuentaId).calcularSaldos();
    }

    /** Registra un gasto compartido indicando el pagador por su objeto Participante. */
    public GastoCompartido registrarGastoCompartido(Integer cuentaId, double importe, LocalDateTime fecha,
            Categoria categoria, String descripcion, Participante pagador)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        Preconditions.checkNotNull(pagador, "El pagador no puede ser nulo");
        return registrarGastoCompartido(cuentaId, importe, fecha, categoria, descripcion, pagador.getNombre());
    }

    /** Registra un gasto compartido indicando el pagador por nombre (útil para importación CSV). */
    public GastoCompartido registrarGastoCompartido(Integer cuentaId, double importe, LocalDateTime fecha,
            Categoria categoria, String descripcion, String nombrePagador)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        CuentaCompartida cuenta = getCuenta(cuentaId);
        Participante pagadorPersistido = obtenerParticipante(cuenta, nombrePagador);
        GastoCompartido gasto = new GastoCompartido(importe, fecha, categoria, descripcion, pagadorPersistido);
        cuentaRepository.addGastoCompartido(cuentaId, gasto);
        return gasto;
    }

    /** Modifica un gasto compartido existente indicando el pagador por su objeto Participante. */
    public GastoCompartido modificarGastoCompartido(Integer cuentaId, Integer gastoId, double importe,
            LocalDateTime fecha, Categoria categoria, String descripcion, Participante pagador)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        Preconditions.checkNotNull(pagador, "El pagador no puede ser nulo");
        return modificarGastoCompartido(cuentaId, gastoId, importe, fecha, categoria, descripcion, pagador.getNombre());
    }

    /** Modifica un gasto compartido existente creando una nueva instancia para no dejar estado corrupto. */
    public GastoCompartido modificarGastoCompartido(Integer cuentaId, Integer gastoId, double importe,
            LocalDateTime fecha, Categoria categoria, String descripcion, String nombrePagador)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        Preconditions.checkNotNull(gastoId, "El id del gasto compartido no puede ser nulo");
        CuentaCompartida cuenta = getCuenta(cuentaId);
        Participante pagadorPersistido = obtenerParticipante(cuenta, nombrePagador);
        GastoCompartido actualizado = new GastoCompartido(
                gastoId, importe, fecha, categoria, descripcion, pagadorPersistido);
        return cuentaRepository.updateGastoCompartido(cuentaId, actualizado);
    }

    /** Elimina un gasto compartido de una cuenta. */
    public void borrarGastoCompartido(Integer cuentaId, Integer gastoId)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        Preconditions.checkNotNull(gastoId, "El id del gasto compartido no puede ser nulo");
        CuentaCompartida cuenta = getCuenta(cuentaId);
        GastoCompartido gasto = cuenta.getGastos().stream()
                .filter(g -> Objects.equals(g.getId(), gastoId))
                .findFirst()
                .orElseThrow(() -> new ElementoNoEncontradoException(
                        "No se ha encontrado el gasto compartido con ID " + gastoId
                                + " en la cuenta " + cuentaId));
        cuentaRepository.removeGastoCompartido(cuentaId, gasto);
    }

    /**
     * Devuelve la parte proporcional del usuario local de todos los gastos compartidos,
     * del más reciente al más antiguo, lista para integrarse en gráficas y alertas personales.
     */
    public List<Gasto> getGastosProporcionalesUsuario() throws ErrorPersistenciaException {
        return cuentaRepository.getCuentas().stream()
                .flatMap(cuenta -> cuenta.getGastosProporcionalesUsuario().stream())
                .sorted(Comparator.comparing(Gasto::getFecha).reversed())
                .toList();
    }

    private Participante obtenerParticipante(CuentaCompartida cuenta, String nombrePagador) {
        Preconditions.checkNotNull(nombrePagador, "El nombre del pagador no puede ser nulo");
        Preconditions.checkArgument(!nombrePagador.isBlank(), "El nombre del pagador no puede estar vacío");
        return cuenta.buscarParticipante(nombrePagador)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El pagador '" + nombrePagador.trim()
                                + "' no pertenece a la cuenta '" + cuenta.getNombre() + "'"));
    }
}