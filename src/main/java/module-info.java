module cl.duoc.contactsfx {
    requires javafx.controls;
    requires javafx.fxml;

    requires org.kordamp.bootstrapfx.core;

    opens cl.duoc.contactsfx to javafx.fxml;
    exports cl.duoc.contactsfx;
}