package cl.duoc.contactsfx;

import javafx.application.Application;

/**
 * Punto de entrada de la aplicación.
 * <p>
 * Esta clase no extiende {@link Application}. Así se puede iniciar la aplicación desde un JAR
 * o un IDE sin que la JVM exija que los módulos de JavaFX estén cargados al arrancar.
 */
public class Launcher {
    /**
     * Inicia el ciclo de vida de JavaFX con {@link ContactsFXApplication} como clase principal.
     *
     * @param args Argumentos de la línea de comandos, reenviados a JavaFX.
     */
    public static void main(String[] args) {
        Application.launch(ContactsFXApplication.class, args);
    }
}
