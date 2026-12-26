package tds.gastos.negocio.modelo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.google.common.base.Preconditions;

/**
 * Cuenta de gasto compartida entre dos o más participantes.
 * Una vez creada, su lista de participantes es inmutable.
 */
public class CuentaCompartida {

    private static final double TOLERANCIA_PORCENTAJE = 1e-4;
    private static final double TOLERANCIA_CERO = 1e-9;

    private Integer id;
    private final String nombre;
    private final TipoReparto tipoReparto;
    private final List<Participante> participantes;
    private final List<GastoCompartido> gastos;

    /** Constructor completo (útil para reconstruir una cuenta desde persistencia). */
    public CuentaCompartida(Integer id, String nombre, TipoReparto tipoReparto,
            List<Participante> participantes, List<GastoCompartido> gastos) {
        Preconditions.checkArgument(id == null || id > 0, "El id de la cuenta debe ser positivo");
        Preconditions.checkNotNull(nombre, "El nombre de la cuenta no puede ser nulo");
        String nombreNormalizado = nombre.trim();
        Preconditions.checkArgument(!nombreNormalizado.isEmpty(),
                "El nombre de la cuenta no puede estar vacío");
        Preconditions.checkNotNull(tipoReparto, "El tipo de reparto no puede ser nulo");
        Preconditions.checkNotNull(participantes, "La lista de participantes no puede ser nula");
        Preconditions.checkArgument(participantes.size() >= 2,
                "Una cuenta compartida debe tener al menos 2 participantes");

        Set<Participante> unicos = new HashSet<>();
        double sumaPorcentajes = 0.0;
        int usuariosLocales = 0;
        for (Participante p : participantes) {
            Preconditions.checkNotNull(p, "Ningún participante puede ser nulo");
            Preconditions.checkArgument(unicos.add(p),
                    "No puede haber participantes repetidos en la cuenta: %s", p.getNombre());
            sumaPorcentajes += p.getPorcentaje();
            if (p.isUsuarioLocal()) {
                usuariosLocales++;
            }
        }
        Preconditions.checkArgument(usuariosLocales <= 1,
                "Como máximo puede haber un participante marcado como usuario local");
        Preconditions.checkArgument(Math.abs(sumaPorcentajes - 100.0) <= TOLERANCIA_PORCENTAJE,
                "La suma de porcentajes debe ser 100%% (actual: %.4f%%)", sumaPorcentajes);

        this.id = id;
        this.nombre = nombreNormalizado;
        this.tipoReparto = tipoReparto;
        this.participantes = List.copyOf(participantes);
        this.gastos = new ArrayList<>();

        if (gastos != null) {
            for (GastoCompartido gasto : gastos) {
                agregarGasto(gasto);
            }
        }
    }

    /** Crea una cuenta con reparto equitativo (100 / N para cada persona). */
    public static CuentaCompartida crearEquitativa(String nombre, List<String> nombresParticipantes) {
        return crearEquitativa(nombre, nombresParticipantes, null);
    }

    /** Crea una cuenta equitativa marcando opcionalmente qué participante es el usuario local. */
    public static CuentaCompartida crearEquitativa(String nombre, List<String> nombresParticipantes,
            String nombreUsuarioLocal) {
        Preconditions.checkNotNull(nombresParticipantes, "La lista de nombres no puede ser nula");
        Preconditions.checkArgument(nombresParticipantes.size() >= 2,
                "Una cuenta compartida debe tener al menos 2 participantes");

        String usuarioObjetivo = normalizarOpcional(nombreUsuarioLocal);
        double porcentaje = 100.0 / nombresParticipantes.size();
        List<Participante> lista = new ArrayList<>(nombresParticipantes.size());
        boolean usuarioEncontrado = false;

        for (String nombreParticipante : nombresParticipantes) {
            Preconditions.checkNotNull(nombreParticipante, "El nombre del participante no puede ser nulo");
            boolean esLocal = usuarioObjetivo != null
                    && nombreParticipante.trim().equalsIgnoreCase(usuarioObjetivo);
            if (esLocal) {
                usuarioEncontrado = true;
            }
            lista.add(new Participante(nombreParticipante, porcentaje, esLocal));
        }

        Preconditions.checkArgument(usuarioObjetivo == null || usuarioEncontrado,
                "El usuario local '%s' debe figurar entre los participantes", usuarioObjetivo);

        return new CuentaCompartida(null, nombre, TipoReparto.EQUITATIVO, lista, List.of());
    }

    /** Crea una cuenta con porcentajes personalizados (deben sumar exactamente 100%). */
    public static CuentaCompartida crearPorPorcentajes(String nombre, Map<String, Double> porcentajesPorNombre) {
        return crearPorPorcentajes(nombre, porcentajesPorNombre, null);
    }

    /** Crea una cuenta por porcentajes marcando opcionalmente qué participante es el usuario local. */
    public static CuentaCompartida crearPorPorcentajes(String nombre, Map<String, Double> porcentajesPorNombre,
            String nombreUsuarioLocal) {
        Preconditions.checkNotNull(porcentajesPorNombre, "El mapa de porcentajes no puede ser nulo");
        Preconditions.checkArgument(porcentajesPorNombre.size() >= 2,
                "Una cuenta compartida debe tener al menos 2 participantes");

        String usuarioObjetivo = normalizarOpcional(nombreUsuarioLocal);
        List<Participante> lista = new ArrayList<>(porcentajesPorNombre.size());
        boolean usuarioEncontrado = false;

        for (Map.Entry<String, Double> entrada : porcentajesPorNombre.entrySet()) {
            String nombreParticipante = Preconditions.checkNotNull(
                    entrada.getKey(), "El nombre del participante no puede ser nulo");
            Double porcentaje = Preconditions.checkNotNull(
                    entrada.getValue(), "El porcentaje del participante '%s' no puede ser nulo", nombreParticipante);

            boolean esLocal = usuarioObjetivo != null
                    && nombreParticipante.trim().equalsIgnoreCase(usuarioObjetivo);
            if (esLocal) {
                usuarioEncontrado = true;
            }
            lista.add(new Participante(nombreParticipante, porcentaje, esLocal));
        }

        Preconditions.checkArgument(usuarioObjetivo == null || usuarioEncontrado,
                "El usuario local '%s' debe figurar entre los participantes", usuarioObjetivo);

        return new CuentaCompartida(null, nombre, TipoReparto.PORCENTAJES, lista, List.of());
    }

    private static String normalizarOpcional(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        Preconditions.checkNotNull(id, "El id no puede ser nulo");
        Preconditions.checkArgument(id > 0, "El id debe ser estrictamente positivo");
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public TipoReparto getTipoReparto() {
        return tipoReparto;
    }

    /** Devuelve la lista inmutable de participantes de la cuenta. */
    public List<Participante> getParticipantes() {
        return participantes;
    }

    /** Devuelve una copia inmutable de los gastos registrados en la cuenta. */
    public List<GastoCompartido> getGastos() {
        return List.copyOf(gastos);
    }

    public Optional<Participante> buscarParticipante(String nombreParticipante) {
        if (nombreParticipante == null || nombreParticipante.isBlank()) {
            return Optional.empty();
        }
        String buscado = nombreParticipante.trim();
        return participantes.stream()
                .filter(p -> p.getNombre().equalsIgnoreCase(buscado))
                .findFirst();
    }

    public Optional<Participante> getUsuarioLocal() {
        return participantes.stream()
                .filter(Participante::isUsuarioLocal)
                .findFirst();
    }

    public void agregarGasto(GastoCompartido gasto) {
        Preconditions.checkNotNull(gasto, "El gasto compartido no puede ser nulo");
        Preconditions.checkArgument(participantes.contains(gasto.getPagador()),
                "El pagador '%s' no pertenece a la cuenta '%s'",
                gasto.getPagador().getNombre(), nombre);
        gastos.add(gasto);
    }

    public boolean actualizarGasto(GastoCompartido gastoActualizado) {
        Preconditions.checkNotNull(gastoActualizado, "El gasto actualizado no puede ser nulo");
        Preconditions.checkNotNull(gastoActualizado.getId(), "El gasto a actualizar debe tener identificador");
        Preconditions.checkArgument(participantes.contains(gastoActualizado.getPagador()),
                "El pagador '%s' no pertenece a la cuenta '%s'",
                gastoActualizado.getPagador().getNombre(), nombre);

        for (int i = 0; i < gastos.size(); i++) {
            if (Objects.equals(gastos.get(i).getId(), gastoActualizado.getId())) {
                gastos.set(i, gastoActualizado);
                return true;
            }
        }
        return false;
    }

    public boolean eliminarGasto(GastoCompartido gasto) {
        Preconditions.checkNotNull(gasto, "El gasto a eliminar no puede ser nulo");
        return gastos.remove(gasto);
    }

    /** Calcula la cuota que le corresponde asumir a un participante por un gasto concreto. */
    public double calcularParte(GastoCompartido gasto, Participante participante) {
        Preconditions.checkNotNull(gasto, "El gasto no puede ser nulo");
        Preconditions.checkNotNull(participante, "El participante no puede ser nulo");
        Participante miembro = buscarParticipante(participante.getNombre())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El participante '" + participante.getNombre() + "' no pertenece a la cuenta '" + nombre + "'"));

        if (tipoReparto == TipoReparto.EQUITATIVO) {
            return gasto.getImporte() / participantes.size();
        }
        return gasto.getImporte() * (miembro.getPorcentaje() / 100.0);
    }

    /**
     * Calcula el saldo pendiente de cada participante a partir de los gastos registrados.
     * Saldo positivo: le deben dinero. Saldo negativo: debe dinero al grupo.
     */
    public Map<Participante, Double> calcularSaldos() {
        Map<Participante, Double> saldos = new LinkedHashMap<>();
        for (Participante p : participantes) {
            saldos.put(p, 0.0);
        }

        for (GastoCompartido gasto : gastos) {
            saldos.merge(gasto.getPagador(), gasto.getImporte(), Double::sum);
            for (Participante p : participantes) {
                saldos.merge(p, -calcularParte(gasto, p), Double::sum);
            }
        }

        // Evita valores residuales tipo -0.0 por aritmética en coma flotante
        saldos.replaceAll((p, saldo) -> Math.abs(saldo) < TOLERANCIA_CERO ? 0.0 : saldo);
        return saldos;
    }

    public double getSaldo(Participante participante) {
        Preconditions.checkNotNull(participante, "El participante no puede ser nulo");
        Preconditions.checkArgument(participantes.contains(participante),
                "El participante '%s' no pertenece a la cuenta '%s'",
                participante.getNombre(), nombre);
        return calcularSaldos().get(participante);
    }

    public double getTotalGastado() {
        return gastos.stream().mapToDouble(GastoCompartido::getImporte).sum();
    }

    /**
     * Proyecta únicamente la parte proporcional que corresponde al usuario local de cada gasto,
     * para poder incluirla en gráficas y alertas personales sin duplicar importes.
     */
    public List<Gasto> getGastosProporcionalesUsuario() {
        Optional<Participante> local = getUsuarioLocal();
        if (local.isEmpty()) {
            return List.of();
        }
        Participante usuario = local.get();
        return gastos.stream()
                .map(g -> new Gasto(
                        calcularParte(g, usuario),
                        g.getFecha(),
                        g.getCategoria(),
                        g.getDescripcion()))
                .toList();
    }

    private String getNombreNormalizado() {
        return nombre.toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof CuentaCompartida other)) {
            return false;
        }
        return Objects.equals(getNombreNormalizado(), other.getNombreNormalizado());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getNombreNormalizado());
    }

    @Override
    public String toString() {
        return nombre;
    }
}