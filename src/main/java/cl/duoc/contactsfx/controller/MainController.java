package cl.duoc.contactsfx.controller;

import cl.duoc.contactsfx.database.DbConnection;
import cl.duoc.contactsfx.model.Contact;
import cl.duoc.contactsfx.utils.EmailValidator;
import cl.duoc.contactsfx.utils.Notification;
import cl.duoc.contactsfx.utils.PhoneValidator;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Controlador de la vista principal ({@code main-view.fxml}).
 * <p>
 * Gestiona el formulario de contactos, la tabla de contactos registrados y las operaciones
 * CRUD contra la base de datos. El mismo formulario sirve para crear y para editar:
 * si {@link #editingContact} es {@code null} se inserta un contacto nuevo; si no, se actualiza ese contacto.
 */
public class MainController {
    /** Código de error de MySQL/MariaDB para una violación de restricción UNIQUE (ER_DUP_ENTRY). */
    private static final int MYSQL_DUPLICATE_ENTRY = 1062;
    /** Contactos que se muestran en la tabla. La tabla se actualiza sola cuando cambia esta lista. */
    private final ObservableList<Contact> contacts = FXCollections.observableArrayList();
    /** Contacto que se está editando; {@code null} cuando el formulario está en modo "nuevo contacto". */
    private Contact editingContact;

    // Componentes de la vista. FXMLLoader los inyecta según el fx:id declarado en main-view.fxml.
    @FXML
    private BorderPane bpMainContainer;
    @FXML
    private Label lblFormTitle;

    // Campos del formulario
    @FXML
    private TextField txtFirstName;
    @FXML
    private TextField txtLastName;
    @FXML
    private TextField txtEmail;
    @FXML
    private TextField txtPhone;
    @FXML
    private TextField txtAddress;
    @FXML
    private TextField txtCity;

    // Mensajes de error de validación, uno por campo. Están ocultos hasta que la validación falla.
    @FXML
    private Label lblFirstNameError;
    @FXML
    private Label lblLastNameError;
    @FXML
    private Label lblEmailError;
    @FXML
    private Label lblPhoneError;
    @FXML
    private Label lblAddressError;
    @FXML
    private Label lblCityError;

    // Tabla de contactos y sus columnas
    @FXML
    private TableView<Contact> tblContacts;
    @FXML
    private TableColumn<Contact, String> colFirstName;
    @FXML
    private TableColumn<Contact, String> colLastName;
    @FXML
    private TableColumn<Contact, String> colEmail;
    @FXML
    private TableColumn<Contact, String> colPhone;
    @FXML
    private TableColumn<Contact, String> colAddress;
    @FXML
    private TableColumn<Contact, String> colCity;

    // Barra inferior de la tabla
    @FXML
    private Label lblTotal;
    @FXML
    private Button btnEdit;
    @FXML
    private Button btnDelete;

    /**
     * Constructor vacío que usa FXMLLoader para crear el controlador.
     * Aquí todavía no están inyectados los componentes {@code @FXML}; la inicialización
     * de la vista se hace en {@link #initialize()}.
     */
    public MainController() {
    }

    /**
     * FXMLLoader lo llama automáticamente después de inyectar los componentes {@code @FXML}.
     * Prepara el formulario, la tabla y los eventos, y carga los contactos desde la base de datos.
     */
    @FXML
    protected void initialize() {
        cleanFields();         // Limpia el formulario
        configTableView();     // Configura las columnas de la tabla
        loadData();            // Carga datos desde la DB
        setEventsAndBindings(); // Configura eventos y enlaces de datos
    }

    /**
     * Manejador del botón "Limpiar".
     * Vacía el formulario y vuelve al modo de nuevo contacto.
     */
    @FXML
    protected void onCleanClick() {
        cleanFields();
    }

    /**
     * Manejador del botón "Guardar".
     * Valida el formulario y luego inserta un contacto nuevo o actualiza el que se está editando.
     * Si ocurre un error, muestra un mensaje y conserva los datos del formulario.
     */
    @FXML
    protected void onSaveClick() {
        // Valida todos los campos; cada validación muestra su propio mensaje de error
        if (!validateFields()) {
            Notification.showWarning(
                    "Error de validación",
                    "El formulario tiene errores y no se puede guardar."
            );
            return;
        }

        // Elige la sentencia según el modo del formulario: UPDATE si se está editando, INSERT si no
        boolean isUpdate = editingContact != null;
        String sql = isUpdate
                ? """
                UPDATE contacts
                SET first_name = ?, last_name = ?, email = ?, phone = ?, address = ?, city = ?
                WHERE id = ?
                """
                : """
                INSERT INTO contacts (first_name, last_name, email, phone, address, city
                ) VALUES (?, ?, ?, ?, ?, ?)
                """;
        // try-with-resources cierra la sentencia y la conexión al terminar, incluso si hay errores
        try (
                Connection conn = DbConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)
        ) {
            try {
                conn.setAutoCommit(false); // Inicia transacción
                // Los parámetros (?) evitan la inyección SQL: el driver escapa los valores
                stmt.setString(1, txtFirstName.getText());
                stmt.setString(2, txtLastName.getText());
                stmt.setString(3, txtEmail.getText());
                stmt.setString(4, txtPhone.getText());
                stmt.setString(5, txtAddress.getText());
                stmt.setString(6, txtCity.getText());
                if (isUpdate) {
                    stmt.setInt(7, editingContact.getId()); // Solo el UPDATE tiene el parámetro del WHERE
                }
                if (stmt.executeUpdate() == 0) {
                    // Ninguna fila afectada: el contacto pudo haber sido eliminado mientras se editaba
                    throw new SQLException("No se encontró el contacto a actualizar");
                }
                conn.commit(); // Confirma cambios
            } catch (SQLException e) {
                conn.rollback(); // Deshace cambios en caso de error
                throw e;         // Lo relanza para que lo maneje el catch exterior
            }
        } catch (SQLException e) {
            e.printStackTrace();
            // MySQL/MariaDB informan la violación de una restricción UNIQUE con el código 1062 (ER_DUP_ENTRY).
            // El correo es la única columna UNIQUE de la tabla (además de la clave primaria autogenerada).
            boolean duplicateEmail = e.getErrorCode() == MYSQL_DUPLICATE_ENTRY;
            Notification.showError(
                    "Error al guardar",
                    duplicateEmail
                            ? "Ya existe un contacto con ese correo electrónico."
                            : "No se pudo guardar el contacto. Inténtelo nuevamente."
            );
            return; // Conserva los datos del formulario para que el usuario pueda corregirlos
        }

        cleanFields(); // Limpia el formulario tras guardar
        loadData();    // Refresca la tabla
    }

    /**
     * Manejador del botón "Editar".
     * Carga en el formulario el contacto seleccionado y activa el modo de edición.
     */
    @FXML
    protected void onEditClick() {
        Contact selectedContact = tblContacts.getSelectionModel().getSelectedItem();
        if (selectedContact == null) {
            Notification.showInformation(
                    "Editar contacto",
                    "Debe seleccionar un contacto para editarlo."
            );
            return;
        }

        fillForm(selectedContact);
        txtFirstName.requestFocus(); // Pone el foco en el primer campo para empezar a editar
    }

    /**
     * Manejador del botón "Eliminar".
     * Pide confirmación y elimina de la base de datos el contacto seleccionado.
     */
    @FXML
    protected void onDeleteClick() {
        Contact selectedContact = tblContacts.getSelectionModel().getSelectedItem();
        if (selectedContact == null) {
            Notification.showInformation(
                    "Eliminar contacto",
                    "Debe seleccionar un contacto para eliminarlo."
            );
            return;
        }

        Optional<ButtonType> result = Notification.showConfirmation(
                "Eliminar contacto",
                "¿Está seguro de eliminar a " +
                        selectedContact.getFirstName() + " " +
                        selectedContact.getLastName() + "? Esta acción no se puede deshacer."
        );

        // Solo elimina si el usuario presionó Aceptar; cerrar el diálogo o Cancelar no hace nada
        if (result.isPresent() && result.get() == ButtonType.OK) {
            String sql = "DELETE FROM contacts WHERE id = ?";
            try (
                    Connection conn = DbConnection.getConnection();
                    PreparedStatement stmt = conn.prepareStatement(sql)
            ) {
                try {
                    conn.setAutoCommit(false); // Inicia transacción
                    stmt.setInt(1, selectedContact.getId());
                    stmt.executeUpdate();
                    conn.commit(); // Confirma cambios
                    // Si se eliminó el contacto que se estaba editando, sale del modo de edición
                    if (editingContact != null && editingContact.getId() == selectedContact.getId()) {
                        cleanFields();
                    }
                } catch (SQLException e) {
                    conn.rollback(); // Deshace cambios en caso de error
                    throw e;         // Lo relanza para que lo maneje el catch exterior
                }
            } catch (SQLException e) {
                e.printStackTrace();
                Notification.showError(
                        "Error al eliminar",
                        "No se pudo eliminar el contacto. Inténtelo nuevamente."
                );
            }
        }

        loadData(); // Refresca la tabla
    }

    /**
     * Manejador del botón "Refrescar".
     * Vuelve a cargar los contactos desde la base de datos, por ejemplo para ver cambios hechos fuera de la aplicación.
     */
    @FXML
    protected void onRefreshClick() {
        loadData();
    }

    /**
     * Restablece todos los campos del formulario a su estado inicial y vuelve al modo
     * de creación de un nuevo contacto.
     */
    private void cleanFields() {
        // Limpia los TextField
        List<TextField> textFields = List.of(txtFirstName, txtLastName, txtEmail, txtPhone, txtAddress, txtCity);
        for (TextField textField : textFields) {
            textField.clear();
        }
        // Oculta todas las etiquetas de error
        List<Label> labels = List.of(lblFirstNameError, lblLastNameError, lblEmailError, lblAddressError, lblCityError);
        for (Label label : labels) {
            label.setVisible(false);
            label.setManaged(false); // Sin managed, la etiqueta oculta tampoco ocupa espacio en el layout
        }
        // Vuelve al modo de creación de un nuevo contacto
        editingContact = null;
        lblFormTitle.setText("Nuevo contacto");
        // Pone el foco en el primer campo
        txtFirstName.requestFocus();
    }

    /**
     * Carga los datos de un contacto en el formulario y activa el modo de edición.
     *
     * @param contact Contacto a editar.
     */
    private void fillForm(Contact contact) {
        txtFirstName.setText(contact.getFirstName());
        txtLastName.setText(contact.getLastName());
        txtEmail.setText(contact.getEmail());
        // El teléfono es opcional y puede venir null desde la base de datos
        txtPhone.setText(Objects.requireNonNullElse(contact.getPhone(), ""));
        txtAddress.setText(contact.getAddress());
        txtCity.setText(contact.getCity());
        // Oculta los errores de validación que hubiera en el formulario
        for (Label errorLabel : List.of(lblFirstNameError, lblLastNameError, lblEmailError,
                lblPhoneError, lblAddressError, lblCityError)) {
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
        }
        // Guarda el contacto para que "Guardar" haga un UPDATE en vez de un INSERT
        editingContact = contact;
        lblFormTitle.setText("Editar contacto");
    }

    /**
     * Asocia cada columna de la tabla con una propiedad del modelo {@link Contact}
     * y conecta la tabla con la lista observable de contactos.
     */
    private void configTableView() {
        // Cada columna obtiene su valor de la propiedad JavaFX correspondiente de cada fila
        colFirstName.setCellValueFactory(
                cellData -> cellData.getValue().firstNameProperty());
        colLastName.setCellValueFactory(
                cellData -> cellData.getValue().lastNameProperty());
        colEmail.setCellValueFactory(
                cellData -> cellData.getValue().emailProperty());
        colPhone.setCellValueFactory(
                cellData -> cellData.getValue().phoneProperty());
        colAddress.setCellValueFactory(
                cellData -> cellData.getValue().addressProperty());
        colCity.setCellValueFactory(
                cellData -> cellData.getValue().cityProperty());
        tblContacts.setItems(contacts);
    }

    /**
     * Carga todos los contactos de la base de datos en la lista observable,
     * en el orden que entregue la base de datos. Reemplaza el contenido actual de la lista.
     * Si ocurre un error al consultar la base de datos, muestra un mensaje y la lista queda vacía.
     */
    private void loadData() {
        String sql = """
                SELECT id, first_name, last_name, email, phone, address, city
                FROM contacts
                """;
        contacts.clear();
        try (
                Connection conn = DbConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()
        ) {
            // Convierte cada fila del resultado en un objeto Contact
            while (rs.next()) {
                Contact contact = new Contact(
                        rs.getInt("id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("address"),
                        rs.getString("city")
                );
                contacts.add(contact);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            contacts.clear(); // Evita mostrar una lista cargada a medias
            Notification.showError(
                    "Error al cargar",
                    "No se pudieron cargar los contactos desde la base de datos."
            );
        }
    }

    /**
     * Valida que el nombre no esté vacío y muestra u oculta su mensaje de error.
     *
     * @param firstName Nombre ingresado.
     * @return {@code true} si el nombre es válido.
     */
    private boolean validateFirstName(String firstName) {
        boolean valid = (firstName != null && !firstName.isBlank());
        lblFirstNameError.setVisible(!valid);
        lblFirstNameError.setManaged(!valid);
        return valid;
    }

    /**
     * Valida que el apellido no esté vacío y muestra u oculta su mensaje de error.
     *
     * @param lastName Apellido ingresado.
     * @return {@code true} si el apellido es válido.
     */
    private boolean validateLastName(String lastName) {
        boolean valid = (lastName != null && !lastName.isBlank());
        lblLastNameError.setVisible(!valid);
        lblLastNameError.setManaged(!valid);
        return valid;
    }

    /**
     * Valida que el correo esté presente y tenga un formato correcto.
     * Muestra el mensaje de error que corresponda o lo oculta si el correo es válido.
     * No revisa si el correo ya existe: eso lo detecta la base de datos al guardar.
     *
     * @param email Correo ingresado.
     * @return {@code true} si el correo es válido.
     */
    private boolean validateEmail(String email) {
        // El texto del error depende de la causa: campo vacío o formato inválido
        String message = "";
        if (email == null || email.isBlank()) {
            message = "El correo es obligatorio";
        } else if (!EmailValidator.isValid(email)) {
            message = "El correo no es válido";
        }
        boolean valid = message.isEmpty();
        lblEmailError.setText(message);
        lblEmailError.setVisible(!valid);
        lblEmailError.setManaged(!valid);
        return valid;
    }

    /**
     * Valida el formato del teléfono si se ha ingresado alguno.
     * El teléfono es opcional, por lo que un valor vacío se considera válido.
     *
     * @param phone Teléfono ingresado.
     * @return {@code true} si el teléfono está vacío o tiene formato E.164.
     */
    private boolean validatePhone(String phone) {
        boolean valid = phone == null || phone.isBlank() // Es opcional
                || PhoneValidator.isValid(phone);
        lblPhoneError.setVisible(!valid);
        lblPhoneError.setManaged(!valid);
        return valid;
    }

    /**
     * Valida que la dirección no esté vacía y muestra u oculta su mensaje de error.
     *
     * @param address Dirección ingresada.
     * @return {@code true} si la dirección es válida.
     */
    private boolean validateAddress(String address) {
        boolean valid = (address != null && !address.isBlank());
        lblAddressError.setVisible(!valid);
        lblAddressError.setManaged(!valid);
        return valid;
    }

    /**
     * Valida que la ciudad no esté vacía y muestra u oculta su mensaje de error.
     *
     * @param city Ciudad ingresada.
     * @return {@code true} si la ciudad es válida.
     */
    private boolean validateCity(String city) {
        boolean valid = (city != null && !city.isBlank());
        lblCityError.setVisible(!valid);
        lblCityError.setManaged(!valid);
        return valid;
    }

    /**
     * Ejecuta todas las validaciones del formulario.
     * Las ejecuta todas aunque una falle, para mostrar a la vez todos los errores del formulario.
     *
     * @return {@code true} si todos los campos son válidos.
     */
    private boolean validateFields() {
        boolean isValid = validateFirstName(txtFirstName.getText());

        // No se usa && para no cortar la evaluación en el primer error
        if (!validateLastName(txtLastName.getText())) isValid = false;
        if (!validateEmail(txtEmail.getText())) isValid = false;
        if (!validatePhone(txtPhone.getText())) isValid = false;
        if (!validateAddress(txtAddress.getText())) isValid = false;
        if (!validateCity(txtCity.getText())) isValid = false;

        return isValid;
    }

    /**
     * Configura manejadores de eventos adicionales y enlaces de datos dinámicos.
     */
    private void setEventsAndBindings() {
        // Deselecciona elementos de la tabla al hacer clic fuera de ella o de los botones editar y eliminar.
        // Se usa un filtro (no un handler) para recibir el clic antes que el nodo donde ocurrió.
        bpMainContainer.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            Node node = event.getPickResult().getIntersectedNode();
            if (!isChildrenOf(node, tblContacts) &&
                    !isChildrenOf(node, btnEdit) &&
                    !isChildrenOf(node, btnDelete)) {
                tblContacts.getSelectionModel().clearSelection();
            }
        });

        // Enlaza el texto del label total a la cantidad de contactos en la lista
        lblTotal.textProperty().bind(
                Bindings.size(contacts)
                        .asString("%d contactos registrados")
        );
    }

    /**
     * Verifica si un nodo es el mismo que otro o está dentro de él, recorriendo sus ancestros.
     *
     * @param node   Nodo a verificar (normalmente, el nodo donde se hizo clic).
     * @param parent Posible nodo ancestro.
     * @return {@code true} si {@code node} es {@code parent} o está dentro de él; {@code false} en caso contrario.
     */
    private boolean isChildrenOf(Node node, Node parent) {
        // Sube por la jerarquía de nodos hasta encontrar el ancestro o llegar a la raíz
        while (node != null) {
            if (node == parent) {
                return true;
            }
            node = node.getParent();
        }
        return false;
    }
}
