package tds.gastos.adapters.repository.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import tds.gastos.adapters.repository.NotificacionRepository;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.modelo.Notificacion;

/**
 * Implementación SQLite del repositorio de notificaciones.
 */
public class NotificacionRepositorySQLiteImpl
        implements NotificacionRepository {

    private final BaseDatosSQLite baseDatos;

    public NotificacionRepositorySQLiteImpl(BaseDatosSQLite baseDatos) {
        this.baseDatos = baseDatos;
    }

    @Override
    public List<Notificacion> getNotificaciones()
            throws ErrorPersistenciaException {

        String sql = "SELECT id, fecha, detalle_alerta, "
                + "importe_acumulado, leida "
                + "FROM notificacion ORDER BY id";

        List<Notificacion> notificaciones = new ArrayList<>();

        try (Connection conexion = baseDatos.getConnection();
             Statement statement = conexion.createStatement();
             ResultSet resultado = statement.executeQuery(sql)) {

            while (resultado.next()) {
                notificaciones.add(mapearNotificacion(resultado));
            }

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }

        return notificaciones;
    }

    @Override
    public void addNotificacion(Notificacion notificacion)
            throws ErrorPersistenciaException {

        String sql = "INSERT INTO notificacion "
                + "(fecha, detalle_alerta, importe_acumulado, leida) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection conexion = baseDatos.getConnection();
             PreparedStatement statement = conexion.prepareStatement(sql)) {

            statement.setString(1, notificacion.getFecha().toString());
            statement.setString(2, notificacion.getDetalleAlerta());
            statement.setDouble(3, notificacion.getImporteAcumulado());
            statement.setInt(4, notificacion.isLeida() ? 1 : 0);

            int filasInsertadas = statement.executeUpdate();

            if (filasInsertadas != 1) {
                throw new SQLException(
                        "No se ha podido insertar la notificación");
            }

            try (Statement consultaId = conexion.createStatement();
                 ResultSet resultado = consultaId.executeQuery(
                         "SELECT last_insert_rowid()")) {

                if (resultado.next()) {
                    notificacion.setId(resultado.getInt(1));
                } else {
                    throw new SQLException(
                            "No se ha podido recuperar el ID de la notificación");
                }
            }

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    @Override
    public Notificacion updateNotificacion(Notificacion notificacion)
            throws ElementoNoEncontradoException,
                   ErrorPersistenciaException {

        if (notificacion.getId() == null) {
            throw new ElementoNoEncontradoException(
                    "No se puede actualizar una notificación sin identificador");
        }

        String sql = "UPDATE notificacion SET leida = ? WHERE id = ?";

        try (Connection conexion = baseDatos.getConnection();
             PreparedStatement statement = conexion.prepareStatement(sql)) {

            statement.setInt(1, notificacion.isLeida() ? 1 : 0);
            statement.setInt(2, notificacion.getId());

            int filasActualizadas = statement.executeUpdate();

            if (filasActualizadas == 0) {
                throw new ElementoNoEncontradoException(
                        "No se ha encontrado la notificación con ID "
                                + notificacion.getId());
            }

            return notificacion;

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    private Notificacion mapearNotificacion(ResultSet resultado)
            throws SQLException {

        Integer id= resultado.getInt("id");
        String fechaTexto = resultado.getString("fecha");
        String detalle = resultado.getString("detalle_alerta");
        double importeAcumulado =resultado.getDouble("importe_acumulado");
        boolean leida = resultado.getInt("leida") != 0;
        LocalDateTime fecha;

        try {
            fecha = LocalDateTime.parse(fechaTexto);
        } catch (DateTimeParseException e) {
            throw new SQLException(
                    "La fecha almacenada de la notificación no tiene "+ "un formato válido",e);
        }

        return new Notificacion(
                id,
                fecha,
                detalle,
                importeAcumulado,
                leida);
    }
}