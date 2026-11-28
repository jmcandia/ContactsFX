module cl.duoc.contactsfx {
    // Requerimientos de JavaFX
    requires javafx.controls;
    requires javafx.fxml;

    // Otras dependencias: BootstrapFX (estilos) y JDBC (acceso a la base de datos)
    requires org.kordamp.bootstrapfx.core;
    requires java.sql;

    // Apertura de paquetes para reflexión (necesario para JavaFX FXML)
    opens cl.duoc.contactsfx to javafx.fxml;
    opens cl.duoc.contactsfx.controller to javafx.fxml;

    // Exportación del paquete principal (necesario para que JavaFX pueda instanciar ContactsFXApplication)
    exports cl.duoc.contactsfx;
}