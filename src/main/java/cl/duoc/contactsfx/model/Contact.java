package cl.duoc.contactsfx.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Contacto de la agenda. Cada instancia corresponde a una fila de la tabla {@code contacts}.
 * <p>
 * Los atributos son propiedades de JavaFX: la {@code TableView} se enlaza a ellas
 * mediante los métodos {@code xxxProperty()} y se actualiza sola cuando cambian.
 */
public class Contact {
    /** Identificador autogenerado por la base de datos (columna {@code id}). */
    private final IntegerProperty id = new SimpleIntegerProperty();
    /** Nombre (columna {@code first_name}). */
    private final StringProperty firstName = new SimpleStringProperty();
    /** Apellido (columna {@code last_name}). */
    private final StringProperty lastName = new SimpleStringProperty();
    /** Correo electrónico, único en la tabla (columna {@code email}). */
    private final StringProperty email = new SimpleStringProperty();
    /** Teléfono en formato E.164; puede ser {@code null} (columna {@code phone}). */
    private final StringProperty phone = new SimpleStringProperty();
    /** Dirección (columna {@code address}). */
    private final StringProperty address = new SimpleStringProperty();
    /** Ciudad (columna {@code city}). */
    private final StringProperty city = new SimpleStringProperty();

    /**
     * Crea un contacto vacío, con {@code id} 0 y los textos en {@code null}.
     */
    public Contact() {
    }

    /**
     * Crea un contacto con todos sus datos, normalmente a partir de una fila de la base de datos.
     *
     * @param id        Identificador del contacto.
     * @param firstName Nombre.
     * @param lastName  Apellido.
     * @param email     Correo electrónico.
     * @param phone     Teléfono; puede ser {@code null}.
     * @param address   Dirección.
     * @param city      Ciudad.
     */
    public Contact(int id, String firstName, String lastName, String email, String phone, String address, String city) {
        this.id.setValue(id);
        this.firstName.setValue(firstName);
        this.lastName.setValue(lastName);
        this.email.setValue(email);
        this.phone.setValue(phone);
        this.address.setValue(address);
        this.city.setValue(city);
    }

    /**
     * @return Identificador del contacto.
     */
    public int getId() {
        return this.id.getValue();
    }

    /**
     * @param id Nuevo identificador del contacto.
     */
    public void setId(int id) {
        this.id.setValue(id);
    }

    /**
     * @return Propiedad observable del identificador.
     */
    public IntegerProperty idProperty() {
        return id;
    }

    /**
     * @return Nombre del contacto.
     */
    public String getFirstName() {
        return this.firstName.getValue();
    }

    /**
     * @param firstName Nuevo nombre del contacto.
     */
    public void setFirstName(String firstName) {
        this.firstName.setValue(firstName);
    }

    /**
     * @return Propiedad observable del nombre, usada por la columna de la tabla.
     */
    public StringProperty firstNameProperty() {
        return firstName;
    }

    /**
     * @return Apellido del contacto.
     */
    public String getLastName() {
        return this.lastName.getValue();
    }

    /**
     * @param lastName Nuevo apellido del contacto.
     */
    public void setLastName(String lastName) {
        this.lastName.setValue(lastName);
    }

    /**
     * @return Propiedad observable del apellido, usada por la columna de la tabla.
     */
    public StringProperty lastNameProperty() {
        return lastName;
    }

    /**
     * @return Correo electrónico del contacto.
     */
    public String getEmail() {
        return this.email.getValue();
    }

    /**
     * @param email Nuevo correo electrónico del contacto.
     */
    public void setEmail(String email) {
        this.email.setValue(email);
    }

    /**
     * @return Propiedad observable del correo, usada por la columna de la tabla.
     */
    public StringProperty emailProperty() {
        return email;
    }

    /**
     * @return Teléfono del contacto; puede ser {@code null}.
     */
    public String getPhone() {
        return this.phone.getValue();
    }

    /**
     * @param phone Nuevo teléfono del contacto; puede ser {@code null}.
     */
    public void setPhone(String phone) {
        this.phone.setValue(phone);
    }

    /**
     * @return Propiedad observable del teléfono, usada por la columna de la tabla.
     */
    public StringProperty phoneProperty() {
        return phone;
    }

    /**
     * @return Dirección del contacto.
     */
    public String getAddress() {
        return this.address.getValue();
    }

    /**
     * @param address Nueva dirección del contacto.
     */
    public void setAddress(String address) {
        this.address.setValue(address);
    }

    /**
     * @return Propiedad observable de la dirección, usada por la columna de la tabla.
     */
    public StringProperty addressProperty() {
        return address;
    }

    /**
     * @return Ciudad del contacto.
     */
    public String getCity() {
        return this.city.getValue();
    }

    /**
     * @param city Nueva ciudad del contacto.
     */
    public void setCity(String city) {
        this.city.setValue(city);
    }

    /**
     * @return Propiedad observable de la ciudad, usada por la columna de la tabla.
     */
    public StringProperty cityProperty() {
        return city;
    }
}
