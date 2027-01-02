package tds.gastos.adapters.repository.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import tds.gastos.adapters.repository.AlertaRepository;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.modelo.Alerta;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.PeriodicidadAlerta;

public class AlertaRepositorySQLiteImpl implements AlertaRepository {

    private final BaseDatosSQLite baseDatos;
    private static final String CONSULTA_ALERTAS =
            "SELECT a.id AS alerta_id, a.limite, a.periodicidad, "
            + "c.id AS categoria_id, c.nombre AS categoria_nombre, "
            + "c.predefinida AS categoria_predefinida "
            + "FROM alerta a "
            + "LEFT JOIN categoria c ON a.categoria_id = c.id ";

    public AlertaRepositorySQLiteImpl(BaseDatosSQLite baseDatos) {
        this.baseDatos = baseDatos;
    }

    @Override
    public List<Alerta> getAlertas() throws ErrorPersistenciaException {

        String sql = CONSULTA_ALERTAS + "ORDER BY a.id";

        List<Alerta> alertas = new ArrayList<>();

        try (Connection conexion = baseDatos.getConnection();
             Statement statement = conexion.createStatement();
             ResultSet resultado = statement.executeQuery(sql)) {

            while (resultado.next()) {
                alertas.add(mapearAlerta(resultado));
            }

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }

        return alertas;
    }

    @Override
    public Alerta findById(Integer id)
            throws ElementoNoEncontradoException,
                   ErrorPersistenciaException {

        if (id == null) {
            throw new ElementoNoEncontradoException(
                    "No se puede buscar una alerta sin identificador");
        }

        String sql = CONSULTA_ALERTAS + "WHERE a.id = ?";

        try (Connection conexion = baseDatos.getConnection();
             PreparedStatement statement = conexion.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet resultado = statement.executeQuery()) {

                if (resultado.next()) {
                    return mapearAlerta(resultado);
                }
            }

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }

        throw new ElementoNoEncontradoException(
                "No se ha encontrado la alerta con ID " + id);
    }

    @Override
    public void addAlerta(Alerta alerta)
            throws ErrorPersistenciaException {

        Categoria categoria= alerta.getCategoria();
        if (categoria != null && categoria.getId() == null) {
            throw new IllegalArgumentException("No se puede registrar una alerta con una categoría sin persistir");
        }

        String sql = "INSERT INTO alerta "
                + "(limite, periodicidad, categoria_id) "
                + "VALUES (?, ?, ?)";

        try (Connection conexion = baseDatos.getConnection();
             PreparedStatement statement = conexion.prepareStatement(sql)) {

            statement.setDouble(1, alerta.getLimite());
            statement.setString(2, alerta.getPeriodicidad().name());

            if (categoria == null) {
                statement.setNull(3,Types.INTEGER);
            } else {
                statement.setInt(3,categoria.getId());
            }

            int filasInsertadas = statement.executeUpdate();

            if (filasInsertadas != 1) {
                throw new SQLException(
                        "No se ha podido insertar la alerta");
            }

            try (Statement consultaId= conexion.createStatement();
                 ResultSet resultado = consultaId.executeQuery(
                         "SELECT last_insert_rowid()")) {

                if (resultado.next()) {
                    alerta.setId(resultado.getInt(1));
                } else {
                    throw new SQLException(
                            "No seha podido recuperar el ID de la alerta");
                }
            }

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    @Override
    public void removeAlerta(Alerta alerta)
            throws ErrorPersistenciaException,
                   ElementoNoEncontradoException {

        if (alerta.getId() == null) {
            throw new ElementoNoEncontradoException(
                    "No se puede eliminar una alerta sin identificador");
        }

        String sql = "DELETE FROM alerta WHERE id = ?";

        try (Connection conexion = baseDatos.getConnection();
             PreparedStatement statement = conexion.prepareStatement(sql)) {

            statement.setInt(1, alerta.getId());

            int filasEliminadas = statement.executeUpdate();

            if (filasEliminadas == 0) {
                throw new ElementoNoEncontradoException(
                        "No se ha encontrado la alerta con ID "
                                + alerta.getId());
            }

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    private Alerta mapearAlerta(ResultSet resultado)
            throws SQLException {

        Integer id = resultado.getInt("alerta_id");
        double limite = resultado.getDouble("limite");

        PeriodicidadAlerta periodicidad;

        try {
            periodicidad = PeriodicidadAlerta.valueOf(
                    resultado.getString("periodicidad"));
        } catch (IllegalArgumentException e) {
            throw new SQLException(
                    "La periodicidad almacenada no es válida", e);
        }

        int idCategoria = resultado.getInt("categoria_id");

        Categoria categoria = null;

        if (!resultado.wasNull()) {
            String nombreCategoria =
                    resultado.getString("categoria_nombre");

            boolean predefinida =
                    resultado.getInt("categoria_predefinida") != 0;

            categoria = new Categoria(
                    idCategoria,
                    nombreCategoria,
                    predefinida);
        }

        return new Alerta(id, limite, periodicidad, categoria);
    }
}