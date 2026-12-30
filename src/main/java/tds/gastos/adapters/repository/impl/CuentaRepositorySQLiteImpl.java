package tds.gastos.adapters.repository.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.common.base.Preconditions;

import tds.gastos.adapters.repository.CuentaRepository;
import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.CuentaCompartida;
import tds.gastos.negocio.modelo.GastoCompartido;
import tds.gastos.negocio.modelo.Participante;
import tds.gastos.negocio.modelo.TipoReparto;

public class CuentaRepositorySQLiteImpl implements CuentaRepository {

    private final BaseDatosSQLite baseDatos;

    private record FilaCuenta(int id, String nombre, TipoReparto tipoReparto) {
    }

    public CuentaRepositorySQLiteImpl(BaseDatosSQLite baseDatos) {
        this.baseDatos = Preconditions.checkNotNull(baseDatos, "La base de datos no puede ser nula");
    }

    @Override
    public List<CuentaCompartida> getCuentas() throws ErrorPersistenciaException {
        String sql = "SELECT id, nombre, tipo_reparto FROM cuenta_compartida ORDER BY id";
        List<FilaCuenta> filas = new ArrayList<>();

        try (Connection conexion = baseDatos.getConnection()) {
            try (Statement statement = conexion.createStatement();
                 ResultSet resultado = statement.executeQuery(sql)) {
                while (resultado.next()) {
                    filas.add(mapearFilaCuenta(resultado));
                }
            }

            List<CuentaCompartida> cuentas = new ArrayList<>(filas.size());
            for (FilaCuenta fila : filas) {
                cuentas.add(construirCuentaCompleta(conexion, fila));
            }
            return cuentas;

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    @Override
    public CuentaCompartida findById(Integer id)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        if (id == null) {
            throw new ElementoNoEncontradoException("No se ha encontrado la cuenta con ID null");
        }

        String sql = "SELECT id, nombre, tipo_reparto FROM cuenta_compartida WHERE id = ?";

        try (Connection conexion = baseDatos.getConnection()) {
            FilaCuenta fila = null;
            try (PreparedStatement statement = conexion.prepareStatement(sql)) {
                statement.setInt(1, id);
                try (ResultSet resultado = statement.executeQuery()) {
                    if (resultado.next()) {
                        fila = mapearFilaCuenta(resultado);
                    }
                }
            }

            if (fila == null) {
                throw new ElementoNoEncontradoException("No se ha encontrado la cuenta con ID " + id);
            }
            return construirCuentaCompleta(conexion, fila);

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    @Override
    public Optional<CuentaCompartida> findByNombre(String nombre) throws ErrorPersistenciaException {
        if (nombre == null || nombre.isBlank()) {
            return Optional.empty();
        }

        String sql = "SELECT id, nombre, tipo_reparto FROM cuenta_compartida WHERE LOWER(nombre) = LOWER(?)";

        try (Connection conexion = baseDatos.getConnection()) {
            FilaCuenta fila = null;
            try (PreparedStatement statement = conexion.prepareStatement(sql)) {
                statement.setString(1, nombre.trim());
                try (ResultSet resultado = statement.executeQuery()) {
                    if (resultado.next()) {
                        fila = mapearFilaCuenta(resultado);
                    }
                }
            }

            if (fila == null) {
                return Optional.empty();
            }
            return Optional.of(construirCuentaCompleta(conexion, fila));

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    @Override
    public void addCuenta(CuentaCompartida cuenta)
            throws ElementoExistenteException, ErrorPersistenciaException {
        Preconditions.checkNotNull(cuenta, "La cuenta no puede ser nula");

        String sqlExiste = "SELECT 1 FROM cuenta_compartida WHERE LOWER(nombre) = LOWER(?)";
        String sqlCuenta = "INSERT INTO cuenta_compartida (nombre, tipo_reparto) VALUES (?, ?)";
        String sqlParticipante = "INSERT INTO participante (cuenta_id, nombre, porcentaje, usuario_local) "
                + "VALUES (?, ?, ?, ?)";
        String sqlGasto = "INSERT INTO gasto_compartido "
                + "(cuenta_id, importe, fecha, descripcion, categoria_id, pagador_id) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conexion = baseDatos.getConnection()) {
            conexion.setAutoCommit(false);

            try {
                try (PreparedStatement check = conexion.prepareStatement(sqlExiste)) {
                    check.setString(1, cuenta.getNombre());
                    try (ResultSet rs = check.executeQuery()) {
                        if (rs.next()) {
                            conexion.rollback();
                            throw new ElementoExistenteException(
                                    "Ya existe una cuenta compartida con el nombre '" + cuenta.getNombre() + "'");
                        }
                    }
                }

                int cuentaId;
                try (PreparedStatement psCuenta = conexion.prepareStatement(sqlCuenta)) {
                    psCuenta.setString(1, cuenta.getNombre());
                    psCuenta.setString(2, cuenta.getTipoReparto().name());
                    if (psCuenta.executeUpdate() != 1) {
                        throw new SQLException("No se ha podido insertar la cuenta compartida");
                    }
                    cuentaId = obtenerUltimoId(conexion);
                }

                Map<Participante, Integer> idsParticipantes = new LinkedHashMap<>();
                try (PreparedStatement psPart = conexion.prepareStatement(sqlParticipante)) {
                    for (Participante p : cuenta.getParticipantes()) {
                        psPart.setInt(1, cuentaId);
                        psPart.setString(2, p.getNombre());
                        psPart.setDouble(3, p.getPorcentaje());
                        psPart.setInt(4, p.isUsuarioLocal() ? 1 : 0);
                        if (psPart.executeUpdate() != 1) {
                            throw new SQLException("No se ha podido insertar el participante " + p.getNombre());
                        }
                        idsParticipantes.put(p, obtenerUltimoId(conexion));
                    }
                }

                List<Integer> idsGastos = new ArrayList<>();
                if (!cuenta.getGastos().isEmpty()) {
                    try (PreparedStatement psGasto = conexion.prepareStatement(sqlGasto)) {
                        for (GastoCompartido g : cuenta.getGastos()) {
                            if (g.getCategoria().getId() == null) {
                                throw new IllegalArgumentException(
                                        "No se puede registrar un gasto compartido con una categoría sin persistir");
                            }
                            Integer pagadorId = idsParticipantes.get(g.getPagador());
                            psGasto.setInt(1, cuentaId);
                            psGasto.setDouble(2, g.getImporte());
                            psGasto.setString(3, g.getFecha().toString());
                            psGasto.setString(4, g.getDescripcion());
                            psGasto.setInt(5, g.getCategoria().getId());
                            psGasto.setInt(6, pagadorId);
                            if (psGasto.executeUpdate() != 1) {
                                throw new SQLException("No se ha podido insertar el gasto compartido");
                            }
                            idsGastos.add(obtenerUltimoId(conexion));
                        }
                    }
                }

                conexion.commit();

                // Solo asignamos los IDs cuando la transacción se ha confirmado con éxito
                cuenta.setId(cuentaId);
                for (Map.Entry<Participante, Integer> entrada : idsParticipantes.entrySet()) {
                    entrada.getKey().setId(entrada.getValue());
                }
                List<GastoCompartido> gastos = cuenta.getGastos();
                for (int i = 0; i < idsGastos.size(); i++) {
                    gastos.get(i).setId(idsGastos.get(i));
                }

            } catch (ElementoExistenteException | IllegalArgumentException e) {
                rollbackSilencioso(conexion, e);
                throw e;
            } catch (SQLException e) {
                rollbackSilencioso(conexion, e);
                throw new ErrorPersistenciaException(e);
            }

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    @Override
    public void removeCuenta(CuentaCompartida cuenta)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        Preconditions.checkNotNull(cuenta, "La cuenta no puede ser nula");
        if (cuenta.getId() == null) {
            throw new ElementoNoEncontradoException("No se puede eliminar una cuenta sin identificador");
        }

        String sql = "DELETE FROM cuenta_compartida WHERE id = ?";

        try (Connection conexion = baseDatos.getConnection();
             PreparedStatement statement = conexion.prepareStatement(sql)) {

            statement.setInt(1, cuenta.getId());
            int filasEliminadas = statement.executeUpdate();
            if (filasEliminadas == 0) {
                throw new ElementoNoEncontradoException(
                        "No se ha encontrado la cuenta con ID " + cuenta.getId());
            }

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    @Override
    public void addGastoCompartido(Integer cuentaId, GastoCompartido gasto)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        Preconditions.checkNotNull(gasto, "El gasto compartido no puede ser nulo");
        if (cuentaId == null) {
            throw new ElementoNoEncontradoException("No se ha encontrado la cuenta con ID null");
        }
        if (gasto.getCategoria().getId() == null) {
            throw new IllegalArgumentException(
                    "No se puede registrar un gasto compartido con una categoría sin persistir");
        }
        if (gasto.getPagador().getId() == null) {
            throw new IllegalArgumentException(
                    "No se puede registrar un gasto compartido con un participante sin persistir");
        }

        String sql = "INSERT INTO gasto_compartido "
                + "(cuenta_id, importe, fecha, descripcion, categoria_id, pagador_id) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conexion = baseDatos.getConnection()) {
            if (!existeCuenta(conexion, cuentaId)) {
                throw new ElementoNoEncontradoException("No se ha encontrado la cuenta con ID " + cuentaId);
            }
            if (!perteneceParticipanteACuenta(conexion, gasto.getPagador().getId(), cuentaId)) {
                throw new IllegalArgumentException(
                        "El pagador '" + gasto.getPagador().getNombre()
                                + "' no pertenece a la cuenta con ID " + cuentaId);
            }

            try (PreparedStatement statement = conexion.prepareStatement(sql)) {
                statement.setInt(1, cuentaId);
                statement.setDouble(2, gasto.getImporte());
                statement.setString(3, gasto.getFecha().toString());
                statement.setString(4, gasto.getDescripcion());
                statement.setInt(5, gasto.getCategoria().getId());
                statement.setInt(6, gasto.getPagador().getId());

                if (statement.executeUpdate() != 1) {
                    throw new SQLException("No se ha podido insertar el gasto compartido");
                }
                gasto.setId(obtenerUltimoId(conexion));
            }

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    @Override
    public GastoCompartido updateGastoCompartido(Integer cuentaId, GastoCompartido gasto)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        Preconditions.checkNotNull(gasto, "El gasto compartido no puede ser nulo");
        if (cuentaId == null) {
            throw new ElementoNoEncontradoException("No se ha encontrado la cuenta con ID null");
        }
        if (gasto.getId() == null) {
            throw new ElementoNoEncontradoException("No se puede actualizar un gasto compartido sin identificador");
        }
        if (gasto.getCategoria().getId() == null) {
            throw new IllegalArgumentException(
                    "El gasto compartido debe tener una categoría persistida");
        }
        if (gasto.getPagador().getId() == null) {
            throw new IllegalArgumentException(
                    "El gasto compartido debe tener un pagador persistido");
        }

        String sql = "UPDATE gasto_compartido SET "
                + "importe = ?, fecha = ?, descripcion = ?, categoria_id = ?, pagador_id = ? "
                + "WHERE id = ? AND cuenta_id = ?";

        try (Connection conexion = baseDatos.getConnection()) {
            if (!existeCuenta(conexion, cuentaId)) {
                throw new ElementoNoEncontradoException("No se ha encontrado la cuenta con ID " + cuentaId);
            }
            if (!perteneceParticipanteACuenta(conexion, gasto.getPagador().getId(), cuentaId)) {
                throw new IllegalArgumentException(
                        "El pagador '" + gasto.getPagador().getNombre()
                                + "' no pertenece a la cuenta con ID " + cuentaId);
            }

            try (PreparedStatement statement = conexion.prepareStatement(sql)) {
                statement.setDouble(1, gasto.getImporte());
                statement.setString(2, gasto.getFecha().toString());
                statement.setString(3, gasto.getDescripcion());
                statement.setInt(4, gasto.getCategoria().getId());
                statement.setInt(5, gasto.getPagador().getId());
                statement.setInt(6, gasto.getId());
                statement.setInt(7, cuentaId);

                int filasActualizadas = statement.executeUpdate();
                if (filasActualizadas == 0) {
                    throw new ElementoNoEncontradoException(
                            "No se ha encontrado el gasto compartido con ID " + gasto.getId()
                                    + " en la cuenta " + cuentaId);
                }
                return gasto;
            }

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    @Override
    public void removeGastoCompartido(Integer cuentaId, GastoCompartido gasto)
            throws ElementoNoEncontradoException, ErrorPersistenciaException {
        Preconditions.checkNotNull(gasto, "El gasto compartido no puede ser nulo");
        if (cuentaId == null || gasto.getId() == null) {
            throw new ElementoNoEncontradoException(
                    "No se puede eliminar un gasto compartido sin identificador de cuenta o de gasto");
        }

        String sql = "DELETE FROM gasto_compartido WHERE id = ? AND cuenta_id = ?";

        try (Connection conexion = baseDatos.getConnection();
             PreparedStatement statement = conexion.prepareStatement(sql)) {

            statement.setInt(1, gasto.getId());
            statement.setInt(2, cuentaId);

            int filasEliminadas = statement.executeUpdate();
            if (filasEliminadas == 0) {
                throw new ElementoNoEncontradoException(
                        "No se ha encontrado el gasto compartido con ID " + gasto.getId()
                                + " en la cuenta " + cuentaId);
            }

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    private FilaCuenta mapearFilaCuenta(ResultSet resultado) throws SQLException {
        int id = resultado.getInt("id");
        String nombre = resultado.getString("nombre");
        String tipoTexto = resultado.getString("tipo_reparto");
        try {
            return new FilaCuenta(id, nombre, TipoReparto.valueOf(tipoTexto));
        } catch (IllegalArgumentException e) {
            throw new SQLException("Tipo de reparto almacenado no válido: " + tipoTexto, e);
        }
    }

    private CuentaCompartida construirCuentaCompleta(Connection conexion, FilaCuenta fila)
            throws SQLException {
        List<Participante> participantes = cargarParticipantes(conexion, fila.id());
        Map<Integer, Participante> participantesPorId = new LinkedHashMap<>();
        for (Participante p : participantes) {
            participantesPorId.put(p.getId(), p);
        }
        List<GastoCompartido> gastos = cargarGastos(conexion, fila.id(), participantesPorId);

        return new CuentaCompartida(
                fila.id(),
                fila.nombre(),
                fila.tipoReparto(),
                participantes,
                gastos);
    }

    private List<Participante> cargarParticipantes(Connection conexion, int cuentaId)
            throws SQLException {
        String sql = "SELECT id, nombre, porcentaje, usuario_local "
                + "FROM participante WHERE cuenta_id = ? ORDER BY id";
        List<Participante> participantes = new ArrayList<>();

        try (PreparedStatement statement = conexion.prepareStatement(sql)) {
            statement.setInt(1, cuentaId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    participantes.add(new Participante(
                            rs.getInt("id"),
                            rs.getString("nombre"),
                            rs.getDouble("porcentaje"),
                            rs.getInt("usuario_local") != 0));
                }
            }
        }
        return participantes;
    }

    private List<GastoCompartido> cargarGastos(Connection conexion, int cuentaId,
            Map<Integer, Participante> participantesPorId) throws SQLException {
        String sql = "SELECT g.id AS gasto_id, g.importe, g.fecha, g.descripcion, g.pagador_id, "
                + "c.id AS categoria_id, c.nombre AS categoria_nombre, "
                + "c.predefinida AS categoria_predefinida "
                + "FROM gasto_compartido g "
                + "INNER JOIN categoria c ON g.categoria_id = c.id "
                + "WHERE g.cuenta_id = ? ORDER BY g.id";
        List<GastoCompartido> gastos = new ArrayList<>();

        try (PreparedStatement statement = conexion.prepareStatement(sql)) {
            statement.setInt(1, cuentaId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    int pagadorId = rs.getInt("pagador_id");
                    Participante pagador = participantesPorId.get(pagadorId);
                    if (pagador == null) {
                        throw new SQLException(
                                "Pagador con ID " + pagadorId + " no encontrado en la cuenta " + cuentaId);
                    }

                    LocalDateTime fecha;
                    try {
                        fecha = LocalDateTime.parse(rs.getString("fecha"));
                    } catch (DateTimeParseException e) {
                        throw new SQLException(
                                "La fecha almacenada del gasto compartido no tiene un formato válido", e);
                    }

                    Categoria categoria = new Categoria(
                            rs.getInt("categoria_id"),
                            rs.getString("categoria_nombre"),
                            rs.getInt("categoria_predefinida") != 0);

                    gastos.add(new GastoCompartido(
                            rs.getInt("gasto_id"),
                            rs.getDouble("importe"),
                            fecha,
                            categoria,
                            rs.getString("descripcion"),
                            pagador));
                }
            }
        }
        return gastos;
    }

    private boolean existeCuenta(Connection conexion, int cuentaId) throws SQLException {
        String sql = "SELECT 1 FROM cuenta_compartida WHERE id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, cuentaId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean perteneceParticipanteACuenta(Connection conexion, int participanteId, int cuentaId)
            throws SQLException {
        String sql = "SELECT 1 FROM participante WHERE id = ? AND cuenta_id = ?";
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            ps.setInt(1, participanteId);
            ps.setInt(2, cuentaId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private int obtenerUltimoId(Connection conexion) throws SQLException {
        try (Statement consultaId = conexion.createStatement();
             ResultSet resultado = consultaId.executeQuery("SELECT last_insert_rowid()")) {
            if (resultado.next()) {
                return resultado.getInt(1);
            }
            throw new SQLException("No se ha podido recuperar el identificador generado");
        }
    }

    private void rollbackSilencioso(Connection conexion, Throwable causaPrincipal) {
        try {
            conexion.rollback();
        } catch (SQLException errorRollback) {
            causaPrincipal.addSuppressed(errorRollback);
        }
    }
}