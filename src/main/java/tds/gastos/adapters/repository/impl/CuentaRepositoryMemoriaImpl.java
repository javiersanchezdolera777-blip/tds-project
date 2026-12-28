package tds.gastos.adapters.repository.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.common.base.Preconditions;

import tds.gastos.adapters.repository.CuentaRepository;
import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.GastoCompartido;
import tds.gastos.negocio.modelo.Participante;

public class CuentaRepositoryMemoriaImpl implements CuentaRepository {

    private final Map<Integer, CuentaCompartida> cuentas = new LinkedHashMap<>();
    private int siguienteIdCuenta = 1;
    private int siguienteIdParticipante = 1;
    private int siguienteIdGasto = 1;

    @Override
    public List<CuentaCompartida> getCuentas() {
        return cuentas.values().stream()
                .map(this::copiarCuenta)
                .toList();
    }

    @Override
    public CuentaCompartida findById(Integer id) throws ElementoNoEncontradoException {
        if (id == null || !cuentas.containsKey(id)) {
            throw new ElementoNoEncontradoException("No se ha encontrado la cuenta con ID " + id);
        }
        return copiarCuenta(cuentas.get(id));
    }

    @Override
    public Optional<CuentaCompartida> findByNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return Optional.empty();
        }
        String buscado = nombre.trim();
        return cuentas.values().stream()
                .filter(c -> c.getNombre().equalsIgnoreCase(buscado))
                .findFirst()
                .map(this::copiarCuenta);
    }

    @Override
    public void addCuenta(CuentaCompartida cuenta) throws ElementoExistenteException {
        Preconditions.checkNotNull(cuenta, "La cuenta no puede ser nula");

        boolean existe = cuentas.values().stream().anyMatch(c -> c.equals(cuenta));
        if (existe) {
            throw new ElementoExistenteException(
                    "Ya existe una cuenta compartida con el nombre '" + cuenta.getNombre() + "'");
        }

        cuenta.setId(siguienteIdCuenta++);
        for (Participante p : cuenta.getParticipantes()) {
            p.setId(siguienteIdParticipante++);
        }
        for (GastoCompartido g : cuenta.getGastos()) {
            g.setId(siguienteIdGasto++);
        }

        cuentas.put(cuenta.getId(), copiarCuenta(cuenta));
    }

    @Override
    public void removeCuenta(CuentaCompartida cuenta) throws ElementoNoEncontradoException {
        Preconditions.checkNotNull(cuenta, "La cuenta no puede ser nula");
        if (cuenta.getId() == null || cuentas.remove(cuenta.getId()) == null) {
            throw new ElementoNoEncontradoException(
                    "No se ha encontrado la cuenta con ID " + cuenta.getId());
        }
    }

    @Override
    public void addGastoCompartido(Integer cuentaId, GastoCompartido gasto)
            throws ElementoNoEncontradoException {
        Preconditions.checkNotNull(gasto, "El gasto compartido no puede ser nulo");
        CuentaCompartida almacenada = obtenerAlmacenada(cuentaId);

        Participante pagador = almacenada.buscarParticipante(gasto.getPagador().getNombre())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El pagador '" + gasto.getPagador().getNombre()
                                + "' no pertenece a la cuenta '" + almacenada.getNombre() + "'"));

        gasto.setId(siguienteIdGasto++);
        almacenada.agregarGasto(new GastoCompartido(
                gasto.getId(),
                gasto.getImporte(),
                gasto.getFecha(),
                gasto.getCategoria(),
                gasto.getDescripcion(),
                pagador));
    }

    @Override
    public GastoCompartido updateGastoCompartido(Integer cuentaId, GastoCompartido gasto)
            throws ElementoNoEncontradoException {
        Preconditions.checkNotNull(gasto, "El gasto compartido no puede ser nulo");
        if (gasto.getId() == null) {
            throw new ElementoNoEncontradoException("No se puede actualizar un gasto compartido sin identificador");
        }

        CuentaCompartida almacenada = obtenerAlmacenada(cuentaId);
        Participante pagador = almacenada.buscarParticipante(gasto.getPagador().getNombre())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El pagador '" + gasto.getPagador().getNombre()
                                + "' no pertenece a la cuenta '" + almacenada.getNombre() + "'"));

        GastoCompartido copia = new GastoCompartido(
                gasto.getId(),
                gasto.getImporte(),
                gasto.getFecha(),
                gasto.getCategoria(),
                gasto.getDescripcion(),
                pagador);

        if (!almacenada.actualizarGasto(copia)) {
            throw new ElementoNoEncontradoException(
                    "No se ha encontrado el gasto compartido con ID " + gasto.getId()
                            + " en la cuenta " + cuentaId);
        }
        return gasto;
    }

    @Override
    public void removeGastoCompartido(Integer cuentaId, GastoCompartido gasto)
            throws ElementoNoEncontradoException {
        Preconditions.checkNotNull(gasto, "El gasto compartido no puede ser nulo");
        if (gasto.getId() == null) {
            throw new ElementoNoEncontradoException("No se puede eliminar un gasto compartido sin identificador");
        }

        CuentaCompartida almacenada = obtenerAlmacenada(cuentaId);
        if (!almacenada.eliminarGasto(gasto)) {
            throw new ElementoNoEncontradoException(
                    "No se ha encontrado el gasto compartido con ID " + gasto.getId()
                            + " en la cuenta " + cuentaId);
        }
    }

    private CuentaCompartida obtenerAlmacenada(Integer cuentaId) throws ElementoNoEncontradoException {
        if (cuentaId == null || !cuentas.containsKey(cuentaId)) {
            throw new ElementoNoEncontradoException("No se ha encontrado la cuenta con ID " + cuentaId);
        }
        return cuentas.get(cuentaId);
    }

    private CuentaCompartida copiarCuenta(CuentaCompartida origen) {
        List<Participante> participantesCopia = origen.getParticipantes().stream()
                .map(p -> new Participante(p.getId(), p.getNombre(), p.getPorcentaje(), p.isUsuarioLocal()))
                .toList();

        List<GastoCompartido> gastosCopia = origen.getGastos().stream()
                .map(g -> {
                    Participante pagador = participantesCopia.stream()
                            .filter(p -> p.equals(g.getPagador()))
                            .findFirst()
                            .orElseThrow();
                    return new GastoCompartido(
                            g.getId(),
                            g.getImporte(),
                            g.getFecha(),
                            g.getCategoria(),
                            g.getDescripcion(),
                            pagador);
                })
                .toList();

        return new CuentaCompartida(
                origen.getId(),
                origen.getNombre(),
                origen.getTipoReparto(),
                participantesCopia,
                gastosCopia);
    }
}
