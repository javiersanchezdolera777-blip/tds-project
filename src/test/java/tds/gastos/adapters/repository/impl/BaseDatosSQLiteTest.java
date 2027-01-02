package tds.gastos.adapters.repository.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BaseDatosSQLiteTest {

    @TempDir
    Path directorioTemporal;

    @Test
    void creaLasTablasDeAlertasYNotificaciones() throws Exception {
        String url = obtenerUrl();

        BaseDatosSQLite baseDatos = new BaseDatosSQLite(url);

        try (Connection conexion = baseDatos.getConnection()) {
            assertTrue(existeTabla(conexion, "alerta"));
            assertTrue(existeTabla(conexion, "notificacion"));
        }
    }

    @Test
    void permiteInicializarLaBaseDeDatosVariasVeces() {
        String url = obtenerUrl();

        assertDoesNotThrow(() -> {
            new BaseDatosSQLite(url);
            new BaseDatosSQLite(url);
        });
    }

    private String obtenerUrl() {
        return "jdbc:sqlite:"
                + directorioTemporal.resolve("test.db");
    }

    private boolean existeTabla(Connection conexion, String nombre)
            throws SQLException {

        String sql = "SELECT name FROM sqlite_master "
                + "WHERE type = 'table' AND name = ?";

        try (PreparedStatement statement =
                conexion.prepareStatement(sql)) {

            statement.setString(1, nombre);

            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next();
            }
        }
    }
}