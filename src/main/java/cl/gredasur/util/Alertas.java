package cl.gredasur.util;

import cl.gredasur.App;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.util.Optional;

/** Diálogos reutilizables. También usan la hoja de estilos de la app (RF7). */
public final class Alertas {

    private Alertas() {
    }

    public static void informacion(String titulo, String mensaje) {
        crear(Alert.AlertType.INFORMATION, titulo, mensaje).showAndWait();
    }

    public static void error(String titulo, String mensaje) {
        crear(Alert.AlertType.ERROR, titulo, mensaje).showAndWait();
    }

    /** RF5: confirmación antes de eliminar. Devuelve true solo si el usuario presiona Aceptar. */
    public static boolean confirmar(String titulo, String mensaje) {
        Optional<ButtonType> respuesta = crear(Alert.AlertType.CONFIRMATION, titulo, mensaje).showAndWait();
        return respuesta.isPresent() && respuesta.get() == ButtonType.OK;
    }

    private static Alert crear(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.getDialogPane().getStylesheets().add(App.class.getResource(App.CSS).toExternalForm());
        return alerta;
    }
}
