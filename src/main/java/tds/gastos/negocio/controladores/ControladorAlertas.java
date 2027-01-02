package tds.gastos.negocio.controladores;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import tds.gastos.adapters.repository.AlertaRepository;
import tds.gastos.adapters.repository.NotificacionRepository;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.estrategias.alertas.EstrategiaMensual;
import tds.gastos.negocio.estrategias.alertas.EstrategiaPeriodoAlerta;
import tds.gastos.negocio.estrategias.alertas.EstrategiaSemanal;
import tds.gastos.negocio.modelo.Alerta;
import tds.gastos.negocio.modelo.EvaluadorAlerta;
import tds.gastos.negocio.modelo.Gasto;
import tds.gastos.negocio.modelo.MovimientoAlerta;
import tds.gastos.negocio.modelo.Notificacion;
import tds.gastos.negocio.modelo.PeriodicidadAlerta;
import tds.gastos.negocio.modelo.Categoria;

public class ControladorAlertas {

    private final AlertaRepository alertaRepository;
    private final NotificacionRepository notificacionRepository;
    private final ControladorGastos controladorGastos;
    private final ControladorCuentas controladorCuentas;

    public ControladorAlertas(
            AlertaRepository alertaRepository,
            NotificacionRepository notificacionRepository,
            ControladorGastos controladorGastos,
            ControladorCuentas controladorCuentas) {
        if (alertaRepository == null || notificacionRepository == null
                || controladorGastos == null || controladorCuentas == null) {
            throw new NullPointerException(
                    "Las dependencias del controlador de alertas no pueden ser nulas");
        }

        this.alertaRepository = alertaRepository;
        this.notificacionRepository = notificacionRepository;
        this.controladorGastos = controladorGastos;
        this.controladorCuentas = controladorCuentas;
    }

    public List<Alerta> getAlertas() throws ErrorPersistenciaException {
        return alertaRepository.getAlertas();
    }

    public Alerta crearAlerta(
            double limite,
            PeriodicidadAlerta periodicidad,
            Categoria categoria) throws ErrorPersistenciaException {

        Alerta alerta = new Alerta(limite, periodicidad, categoria);
        alertaRepository.addAlerta(alerta);
        return alerta;
    }

    public void eliminarAlerta(Integer id)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {

        if (id == null) {
            throw new NullPointerException("El id de la alerta no puede ser nulo");
        }

        Alerta alerta = alertaRepository.findById(id);
        alertaRepository.removeAlerta(alerta);
    }

    public List<Notificacion> getNotificaciones()
            throws ErrorPersistenciaException {
        return notificacionRepository.getNotificaciones();
    }

    public List<Notificacion> getNotificacionesNoLeidas()
            throws ErrorPersistenciaException {

        return getNotificaciones().stream()
                .filter(notificacion -> !notificacion.isLeida())
                .toList();
    }

    public Notificacion marcarComoLeida(Integer id)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {

        if (id == null) {
            throw new NullPointerException(
                    "El id de la notificación no puede ser nulo");
        }

        Notificacion notificacion = getNotificaciones().stream()
                .filter(n -> id.equals(n.getId()))
                .findFirst()
                .orElseThrow(() -> new ElementoNoEncontradoException(
                        "No se ha encontrado la notificación con ID " + id));

        notificacion.marcarComoLeida();
        return notificacionRepository.updateNotificacion(notificacion);
    }

    /**
     * Reevalúa las alertas para el periodo al que pertenece la fecha indicada.
     * Debe llamarse después de registrar, modificar o importar gastos.
     */
    public List<Notificacion> evaluarAlertas(LocalDate fechaReferencia)
            throws ErrorPersistenciaException {

        if (fechaReferencia == null) {
            throw new NullPointerException(
                    "La fecha de referencia no puede ser nula");
        }

        List<MovimientoAlerta> movimientos = obtenerMovimientos();
        List<Notificacion> notificacionesExistentes =
                new ArrayList<>(getNotificaciones());
        List<Notificacion> nuevasNotificaciones = new ArrayList<>();

        for (Alerta alerta : getAlertas()) {

            EvaluadorAlerta evaluador =
                    new EvaluadorAlerta(crearEstrategia(alerta));

            double acumulado = evaluador.calcularImporteAcumulado(
                    alerta, movimientos, fechaReferencia);

            if (acumulado <= alerta.getLimite()) {
                continue;
            }

            String prefijo = crearPrefijoNotificacion(alerta, fechaReferencia);

            // Evita generar repetidamente la misma alerta durante un periodo.
            boolean yaNotificada = notificacionesExistentes.stream()
                    .anyMatch(n -> n.getDetalleAlerta().startsWith(prefijo));

            if (yaNotificada) {
                continue;
            }

            String ambito = alerta.getCategoria() == null
                    ? "todas las categorías"
                    : "categoría " + alerta.getCategoria().getNombre();

            String detalle = prefijo
                    + ": límite de "
                    + String.format(Locale.ROOT, "%.2f", alerta.getLimite())
                    + " € superado. Acumulado: "
                    + String.format(Locale.ROOT, "%.2f", acumulado)
                    + " €. Ámbito: " + ambito + ".";

            Notificacion notificacion = new Notificacion(
                    LocalDateTime.now(), detalle, acumulado);

            notificacionRepository.addNotificacion(notificacion);

            nuevasNotificaciones.add(notificacion);
            notificacionesExistentes.add(notificacion);
        }

        return List.copyOf(nuevasNotificaciones);
    }

    private List<MovimientoAlerta> obtenerMovimientos()
            throws ErrorPersistenciaException {

        List<MovimientoAlerta> movimientos = new ArrayList<>();

        // Gastos personales.
        for (Gasto gasto : controladorGastos.getGastos()) {
            movimientos.add(new MovimientoAlerta(
                    gasto.getFecha().toLocalDate(),
                    gasto.getImporte(),
                    gasto.getCategoria()));
        }

        // Solo se incorpora la parte proporcional del usuario en cuentas compartidas.
        for (Gasto gasto : controladorCuentas.getGastosProporcionalesUsuario()) {
            movimientos.add(new MovimientoAlerta(
                    gasto.getFecha().toLocalDate(),
                    gasto.getImporte(),
                    gasto.getCategoria()));
        }

        return movimientos;
    }

    private EstrategiaPeriodoAlerta crearEstrategia(Alerta alerta) {

        if (alerta.getPeriodicidad() == PeriodicidadAlerta.SEMANAL) {
            return new EstrategiaSemanal();
        }

        if (alerta.getPeriodicidad() == PeriodicidadAlerta.MENSUAL) {
            return new EstrategiaMensual();
        }

        throw new IllegalArgumentException("Periodicidad de alerta no válida");
    }

    private String crearPrefijoNotificacion(
            Alerta alerta, LocalDate fechaReferencia) {

        if (alerta.getId() == null) {
            throw new IllegalStateException(
                    "La alerta debe estar persistida antes de evaluarse");
        }

        String periodo;

        if (alerta.getPeriodicidad() == PeriodicidadAlerta.SEMANAL) {
            LocalDate inicioSemana = fechaReferencia.with(
                    TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            periodo = "semana del " + inicioSemana;
        } else {
            periodo = "mes " + YearMonth.from(fechaReferencia);
        }

        return "Alerta #" + alerta.getId() + " (" + periodo + ")";
    }
}