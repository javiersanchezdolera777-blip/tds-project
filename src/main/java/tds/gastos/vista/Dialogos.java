package tds.gastos.vista;

import java.util.Optional;

import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;

/**
 * Diálogos sencillos que se repiten en varias ventanas.
 */
public final class Dialogos {

    private Dialogos() {
    }

    public static void mostrarError(String mensaje) {
        Alert alerta = new Alert(AlertType.ERROR, mensaje);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    public static void mostrarInformacion(String titulo, String mensaje) {
        Alert alerta = new Alert(AlertType.INFORMATION, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(titulo);
        alerta.showAndWait();
    }

    public static boolean confirmar(String mensaje) {
        Alert alerta = new Alert(AlertType.CONFIRMATION, mensaje);
        alerta.setHeaderText(null);
        return alerta.showAndWait().filter(boton -> boton == ButtonType.OK).isPresent();
    }

    // Devuelve vacío si el usuario cancela
    public static Optional<String> pedirTexto(String titulo, String etiqueta) {
        TextInputDialog dialogo = new TextInputDialog();
        dialogo.setTitle(titulo);
        dialogo.setHeaderText(null);
        dialogo.setContentText(etiqueta);
        return dialogo.showAndWait();
    }
}
