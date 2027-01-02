package tds.gastos.negocio.servicios;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import tds.gastos.adapters.repository.exceptions.*;
import tds.gastos.adapters.importacion.MovimientoImportado;
import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.controladores.ControladorAlertas;
import tds.gastos.negocio.controladores.ControladorCuentas;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;

public class ServicioImportacionGastos {

    private static final String CUENTA_PERSONAL = "Personal";
    private static final String USUARIO_LOCAL_CSV = "Me";

    private final ControladorGastos controladorGastos;
    private final ControladorCuentas controladorCuentas;
    private final ControladorAlertas controladorAlertas;

    public ServicioImportacionGastos(
            ControladorGastos controladorGastos,
            ControladorCuentas controladorCuentas,
            ControladorAlertas controladorAlertas) {

        if (controladorGastos == null || controladorCuentas == null
                || controladorAlertas == null) {
            throw new IllegalArgumentException(
                    "Los controladores no pueden ser nulos");
        }

        this.controladorGastos = controladorGastos;
        this.controladorCuentas = controladorCuentas;
        this.controladorAlertas = controladorAlertas;
    }

    /**
     * Importa los movimientos.
     *
     * La presencia de una cuenta en participantesConfirmados significa
     * que el usuario ha confirmado que esa lista incluye a todos sus miembros.
     */
    public int importar(
            List<MovimientoImportado> movimientos,
            Map<String, List<String>> participantesConfirmados)
            throws ErrorImportacionException,
            ErrorPersistenciaException,
            ElementoExistenteException,
            ElementoNoEncontradoException {

        if (movimientos == null || movimientos.isEmpty()) {
            throw new IllegalArgumentException(
                    "No hay movimientos que importar");
        }

        validarMovimientos(movimientos);

        Map<String, List<MovimientoImportado>> movimientosCompartidos =
                agruparMovimientosCompartidos(movimientos);

        Map<String, CuentaCompartida> cuentasCompartidas =
                new LinkedHashMap<>();

        Map<String, List<String>> cuentasNuevas =
                validarCuentasCompartidas(
                        movimientosCompartidos,
                        participantesConfirmados,
                        cuentasCompartidas);

        Map<String, Categoria> categorias =
                resolverCategorias(movimientos);

        // Crear las cuentas nuevas una vez validadas todas.
        for (Map.Entry<String, List<String>> entrada
                : cuentasNuevas.entrySet()) {

            String nombreCuenta = entrada.getKey();
            List<String> participantes = entrada.getValue();

            String usuarioLocal = participantes.stream()
                    .filter(nombre -> nombre.equalsIgnoreCase(USUARIO_LOCAL_CSV))
                    .findFirst()
                    .orElse(null);

            CuentaCompartida cuenta =
                    controladorCuentas.crearCuentaEquitativa(
                            nombreCuenta, participantes, usuarioLocal);

            cuentasCompartidas.put(normalizar(nombreCuenta), cuenta);
        }

        // Registrar todos los movimientos.
        for (MovimientoImportado movimiento : movimientos) {

            Categoria categoria = categorias.get(
                    normalizar(movimiento.getNombreCategoria()));

            if (esCuentaPersonal(movimiento.getNombreCuenta())) {

                controladorGastos.registrarGasto(
                        movimiento.getImporte().doubleValue(),
                        movimiento.getFecha(),
                        categoria,
                        movimiento.getDescripcion());

            } else {

                CuentaCompartida cuenta = cuentasCompartidas.get(
                        normalizar(movimiento.getNombreCuenta()));

                controladorCuentas.registrarGastoCompartido(
                        cuenta.getId(),
                        movimiento.getImporte().doubleValue(),
                        movimiento.getFecha(),
                        categoria,
                        movimiento.getDescripcion(),
                        movimiento.getNombrePagador());
            }
        }

        // Las importaciones también pueden provocar alertas.
        List<LocalDate> fechasImportadas = movimientos.stream()
                .map(m -> m.getFecha().toLocalDate())
                .distinct()
                .sorted()
                .toList();

        for (LocalDate fecha : fechasImportadas) {
            controladorAlertas.evaluarAlertas(fecha);
        }

        return movimientos.size();
    }

    private void validarMovimientos(
            List<MovimientoImportado> movimientos)
            throws ErrorImportacionException {

        for (MovimientoImportado movimiento : movimientos) {

            if (movimiento == null) {
                throw new ErrorImportacionException(
                        "La lista contiene un movimiento nulo");
            }

            if (!"EUR".equalsIgnoreCase(movimiento.getMoneda())) {
                throw new ErrorImportacionException(
                        "Moneda no soportada: " + movimiento.getMoneda());
            }

            double importe = movimiento.getImporte().doubleValue();

            if (!Double.isFinite(importe) || importe <= 0) {
                throw new ErrorImportacionException(
                        "El importe no se puede representar correctamente");
            }
        }
    }

    private Map<String, List<MovimientoImportado>>
            agruparMovimientosCompartidos(
                    List<MovimientoImportado> movimientos) {

        Map<String, List<MovimientoImportado>> grupos =
                new LinkedHashMap<>();

        for (MovimientoImportado movimiento : movimientos) {

            if (!esCuentaPersonal(movimiento.getNombreCuenta())) {
                String clave = normalizar(movimiento.getNombreCuenta());

                grupos.computeIfAbsent(
                        clave, k -> new ArrayList<>()).add(movimiento);
            }
        }

        return grupos;
    }

    private Map<String, List<String>> validarCuentasCompartidas(
            Map<String, List<MovimientoImportado>> movimientosPorCuenta,
            Map<String, List<String>> participantesConfirmados,
            Map<String, CuentaCompartida> cuentasExistentes)
            throws ErrorImportacionException, ErrorPersistenciaException {

        Map<String, List<String>> cuentasNuevas =
                new LinkedHashMap<>();

        for (Map.Entry<String, List<MovimientoImportado>> entrada
                : movimientosPorCuenta.entrySet()) {

            String nombreCuenta =
                    entrada.getValue().get(0).getNombreCuenta();

            Optional<CuentaCompartida> existente =
                    controladorCuentas.buscarPorNombre(nombreCuenta);

            if (existente.isPresent()) {

                CuentaCompartida cuenta = existente.get();

                for (MovimientoImportado movimiento : entrada.getValue()) {

                    if (cuenta.buscarParticipante(
                            movimiento.getNombrePagador()).isEmpty()) {

                        throw new ErrorImportacionException(
                                "El pagador '" + movimiento.getNombrePagador()
                                        + "' no pertenece a la cuenta existente '"
                                        + nombreCuenta + "'.");
                    }
                }

                cuentasExistentes.put(
                        normalizar(nombreCuenta), cuenta);

            } else {

                List<String> participantes =
                        buscarParticipantesConfirmados(
                                nombreCuenta, participantesConfirmados);

                if (participantes == null) {

                    String pagadores = entrada.getValue().stream()
                            .map(MovimientoImportado::getNombrePagador)
                            .distinct()
                            .toList()
                            .toString();

                    throw new ErrorImportacionException(
                            "La cuenta compartida '" + nombreCuenta
                                    + "' no existe. Confirma su lista completa "
                                    + "de participantes. Pagadores detectados: "
                                    + pagadores);
                }

                validarParticipantes(
                        nombreCuenta, participantes, entrada.getValue());

                cuentasNuevas.put(nombreCuenta, participantes);
            }
        }

        return cuentasNuevas;
    }

    private List<String> buscarParticipantesConfirmados(
            String nombreCuenta,
            Map<String, List<String>> participantesConfirmados)
            throws ErrorImportacionException {

        if (participantesConfirmados == null) {
            return null;
        }

        List<String> encontrados = null;

        for (Map.Entry<String, List<String>> entrada
                : participantesConfirmados.entrySet()) {

            if (entrada.getKey().equalsIgnoreCase(nombreCuenta)) {

                if (encontrados != null) {
                    throw new ErrorImportacionException(
                            "Hay varias configuraciones para la cuenta "
                                    + nombreCuenta);
                }

                encontrados = entrada.getValue();
            }
        }

        return encontrados;
    }

    private void validarParticipantes(
            String nombreCuenta,
            List<String> participantes,
            List<MovimientoImportado> movimientos)
            throws ErrorImportacionException {

        if (participantes == null) {
            throw new ErrorImportacionException(
                    "La lista de participantes no puede ser nula");
        }

        Map<String, String> nombresNormalizados = new LinkedHashMap<>();

        for (String participante : participantes) {

            if (participante == null || participante.isBlank()) {
                throw new ErrorImportacionException(
                        "Hay un participante sin nombre en " + nombreCuenta);
            }

            String nombre = participante.trim();
            String clave = normalizar(nombre);

            if (nombresNormalizados.put(clave, nombre) != null) {
                throw new ErrorImportacionException(
                        "Hay participantes repetidos en " + nombreCuenta);
            }
        }

        if (nombresNormalizados.size() < 2) {
            throw new ErrorImportacionException(
                    "La cuenta compartida debe tener al menos dos participantes");
        }

        for (MovimientoImportado movimiento : movimientos) {

            String pagador = normalizar(movimiento.getNombrePagador());

            if (!nombresNormalizados.containsKey(pagador)) {
                throw new ErrorImportacionException(
                        "El pagador '" + movimiento.getNombrePagador()
                                + "' no está incluido entre los participantes "
                                + "confirmados de " + nombreCuenta);
            }
        }
    }

    private Map<String, Categoria> resolverCategorias(
            List<MovimientoImportado> movimientos)
            throws ErrorPersistenciaException, ElementoExistenteException {

        Map<String, Categoria> categorias = new LinkedHashMap<>();

        for (Categoria categoria : controladorGastos.getCategorias()) {
            categorias.put(normalizar(categoria.getNombre()), categoria);
        }

        for (MovimientoImportado movimiento : movimientos) {

            String nombre = movimiento.getNombreCategoria();
            String clave = normalizar(nombre);

            if (!categorias.containsKey(clave)) {
                Categoria categoria =
                        controladorGastos.crearCategoria(nombre);

                categorias.put(clave, categoria);
            }
        }

        return categorias;
    }

    private boolean esCuentaPersonal(String nombreCuenta) {
        return CUENTA_PERSONAL.equalsIgnoreCase(nombreCuenta.trim());
    }

    private String normalizar(String texto) {
        return texto.trim().toLowerCase(Locale.ROOT);
    }
}