package tds.gastos.adapters.repository.impl;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;

public class BaseDatosSQLite {

    private static final String URL_PREDETERMINADA =
            "jdbc:sqlite:gestion-gastos.db";

    private final String url;

    public BaseDatosSQLite() throws ErrorPersistenciaException {
        this(URL_PREDETERMINADA);
    }

    public BaseDatosSQLite(String url) throws ErrorPersistenciaException {

        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException(
                    "La URL de la base de datos no puede estar vacía"
            );
        }

        this.url = url;
        crearTablas();
    }

    public Connection getConnection() throws SQLException {

        Connection conexion = DriverManager.getConnection(url);

        try (Statement statement = conexion.createStatement()) {

            statement.execute("PRAGMA foreign_keys = ON");

            return conexion;

        } catch (SQLException e) {

            try {
                conexion.close();
            } catch (SQLException errorCierre) {
                e.addSuppressed(errorCierre);
            }

            throw e;
        }
    }

    private void crearTablas() throws ErrorPersistenciaException {

        String sqlCategoria = "CREATE TABLE IF NOT EXISTS categoria ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "nombre TEXT NOT NULL, "
                + "predefinida INTEGER NOT NULL"
                + ")";

        String sqlGasto = "CREATE TABLE IF NOT EXISTS gasto ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "importe REAL NOT NULL, "
                + "fecha TEXT NOT NULL, "
                + "descripcion TEXT NOT NULL, "
                + "categoria_id INTEGER NOT NULL, "
                + "FOREIGN KEY (categoria_id) REFERENCES categoria(id)"
                + ")";

        String sqlCuentaCompartida = "CREATE TABLE IF NOT EXISTS cuenta_compartida ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "nombre TEXT NOT NULL COLLATE NOCASE UNIQUE, "
                + "tipo_reparto TEXT NOT NULL"
                + ")";

        String sqlParticipante = "CREATE TABLE IF NOT EXISTS participante ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "cuenta_id INTEGER NOT NULL, "
                + "nombre TEXT NOT NULL COLLATE NOCASE, "
                + "porcentaje REAL NOT NULL, "
                + "usuario_local INTEGER NOT NULL, "
                + "FOREIGN KEY (cuenta_id) REFERENCES cuenta_compartida(id) ON DELETE CASCADE, "
                + "UNIQUE (cuenta_id, nombre)"
                + ")";

        String sqlGastoCompartido = "CREATE TABLE IF NOT EXISTS gasto_compartido ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "cuenta_id INTEGER NOT NULL, "
                + "importe REAL NOT NULL, "
                + "fecha TEXT NOT NULL, "
                + "descripcion TEXT NOT NULL, "
                + "categoria_id INTEGER NOT NULL, "
                + "pagador_id INTEGER NOT NULL, "
                + "FOREIGN KEY (cuenta_id) REFERENCES cuenta_compartida(id) ON DELETE CASCADE, "
                + "FOREIGN KEY (categoria_id) REFERENCES categoria(id), "
                + "FOREIGN KEY (pagador_id) REFERENCES participante(id)"
                + ")";
        
        String sqlAlerta = "CREATE TABLE IF NOT EXISTS alerta ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "limite REAL NOT NULL, "
                + "periodicidad TEXT NOT NULL, "
                + "categoria_id INTEGER, "
                + "FOREIGN KEY (categoria_id) REFERENCES categoria(id)"
                + ")";

        String sqlNotificacion = "CREATE TABLE IF NOT EXISTS notificacion ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "fecha TEXT NOT NULL, "
                + "detalle_alerta TEXT NOT NULL, "
                + "importe_acumulado REAL NOT NULL, "
                + "leida INTEGER NOT NULL"
                + ")";

        try (Connection conexion = getConnection();
             Statement statement = conexion.createStatement()) {

            statement.execute(sqlCategoria);
            statement.execute(sqlGasto);
            statement.execute(sqlCuentaCompartida);
            statement.execute(sqlParticipante);
            statement.execute(sqlGastoCompartido);
            statement.execute(sqlAlerta);
            statement.execute(sqlNotificacion);

        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }
}