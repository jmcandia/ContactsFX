package cl.duoc.contactsfx.utils;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.util.Optional;

/**
 * Muestra cuadros de diálogo modales ({@link Alert}) con un formato uniforme.
 * <p>
 * Todos los métodos bloquean hasta que el usuario cierra el diálogo y deben llamarse
 * desde el hilo de la interfaz de JavaFX.
 */
public class Notification {
    /**
     * Constructor privado: es una clase de utilidad y no debe instanciarse.
     */
    private Notification() {
    }

    /**
     * Muestra un diálogo de confirmación con los botones Aceptar y Cancelar.
     *
     * @param title   Título de la ventana.
     * @param message Pregunta que se muestra al usuario.
     * @return Botón presionado; vacío si el usuario cierra el diálogo sin elegir.
     */
    public static Optional<ButtonType> showConfirmation(String title, String message) {
        return showDialog(title, message, Alert.AlertType.CONFIRMATION);
    }

    /**
     * Muestra un diálogo de advertencia.
     *
     * @param title   Título de la ventana.
     * @param message Mensaje que se muestra al usuario.
     */
    public static void showWarning(String title, String message) {
        showDialog(title, message, Alert.AlertType.WARNING);
    }

    /**
     * Muestra un diálogo de error.
     *
     * @param title   Título de la ventana.
     * @param message Mensaje que se muestra al usuario.
     */
    public static void showError(String title, String message) {
        showDialog(title, message, Alert.AlertType.ERROR);
    }

    /**
     * Muestra un diálogo informativo.
     *
     * @param title   Título de la ventana.
     * @param message Mensaje que se muestra al usuario.
     */
    public static void showInformation(String title, String message) {
        showDialog(title, message, Alert.AlertType.INFORMATION);
    }

    /**
     * Crea, configura y muestra un diálogo del tipo indicado.
     *
     * @param title   Título de la ventana.
     * @param message Mensaje que se muestra al usuario.
     * @param type    Tipo de diálogo, que define el ícono y los botones.
     * @return Botón presionado; vacío si el usuario cierra el diálogo sin elegir.
     */
    private static Optional<ButtonType> showDialog(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null); // Sin encabezado: el mensaje va directo en el contenido
        alert.setContentText(message);
        return alert.showAndWait(); // Bloquea hasta que el usuario cierra el diálogo
    }
}
