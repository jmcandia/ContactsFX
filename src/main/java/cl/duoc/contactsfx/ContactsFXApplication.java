package cl.duoc.contactsfx;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.kordamp.bootstrapfx.BootstrapFX;

import java.io.IOException;
import java.net.URL;

/**
 * Clase principal de JavaFX. Construye la ventana a partir de la vista FXML y le aplica los estilos.
 */
public class ContactsFXApplication extends Application {
    /**
     * Carga la vista principal, aplica los estilos y muestra la ventana.
     *
     * @param stage Ventana principal que entrega JavaFX.
     * @throws IOException Si no se puede cargar el archivo FXML de la vista.
     */
    @Override
    public void start(Stage stage) throws IOException {
        // La ruta es relativa al paquete de esta clase (src/main/resources/cl/duoc/contactsfx/)
        FXMLLoader fxmlLoader = new FXMLLoader(ContactsFXApplication.class.getResource("view/main-view.fxml"));
        // Al cargar el FXML se crea el controlador declarado en fx:controller (MainController)
        Scene scene = new Scene(fxmlLoader.load(), 1024, 768);

        // Establece el estilo de BootstrapFX
        scene.getStylesheets().add(BootstrapFX.bootstrapFXStylesheet());

        // Carga el CSS personalizado después de BootstrapFX para que sus reglas tengan prioridad.
        // Si el archivo no existe, la aplicación sigue funcionando solo con BootstrapFX.
        URL url = ContactsFXApplication.class.getResource("css/application.css");
        if (url != null) {
            scene.getStylesheets().add(url.toExternalForm());
        }

        stage.setTitle("AgendaFX");
        stage.setScene(scene);
        stage.show();
    }
}
