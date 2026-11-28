# Guía: MVC con patrón DAO en ContactsFX

Esta guía te lleva paso a paso desde el proyecto base hasta una arquitectura MVC completa con el patrón DAO (*Data Access Object*) y una capa de servicios.

Al terminar, el controlador ya no tendrá SQL: solo coordinará la vista y delegará el trabajo en un servicio, que a su vez usará un DAO para hablar con la base de datos.

> Los ejemplos de código de esta guía provienen de la solución del proyecto. Se omitieron los comentarios para ahorrar espacio.

## Índice

1. [Punto de partida](#1-punto-de-partida)
2. [Arquitectura objetivo](#2-arquitectura-objetivo)
3. [Paso 1: Crear los paquetes](#paso-1-crear-los-paquetes)
4. [Paso 2: Revisar el modelo](#paso-2-revisar-el-modelo)
5. [Paso 3: Crear las excepciones de acceso a datos](#paso-3-crear-las-excepciones-de-acceso-a-datos)
6. [Paso 4: Definir la interfaz DAO](#paso-4-definir-la-interfaz-dao)
7. [Paso 5: Implementar el DAO con JDBC](#paso-5-implementar-el-dao-con-jdbc)
8. [Paso 6: Crear la capa de servicio](#paso-6-crear-la-capa-de-servicio)
9. [Paso 7: Incorporar el servicio en el controlador](#paso-7-incorporar-el-servicio-en-el-controlador)
10. [Paso 8: Verificar](#paso-8-verificar)

---

## 1. Punto de partida

Abre `controller/MainController.java`. Hoy esta clase hace **todo**:

| Responsabilidad | Dónde está hoy |
|---|---|
| Leer y escribir los campos de la vista | `fillForm()`, `cleanFields()` |
| Validar el formulario | `validateFields()` y los métodos `validateXxx()` |
| Construir y ejecutar SQL | `loadData()`, `onSaveClick()`, `onDeleteClick()` |
| Manejar transacciones (`commit` / `rollback`) | `onSaveClick()`, `onDeleteClick()` |
| Interpretar errores de MySQL (código `1062`) | `onSaveClick()` |
| Mostrar mensajes al usuario | Llamadas a `Notification` |

Por ejemplo, así guarda hoy un contacto `onSaveClick()`. Fíjate en que SQL, transacción, datos de la vista y manejo de errores están mezclados en el mismo método:

```java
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
try (
        Connection conn = DbConnection.getConnection();
        PreparedStatement stmt = conn.prepareStatement(sql)
) {
    try {
        conn.setAutoCommit(false);
        stmt.setString(1, txtFirstName.getText());
        stmt.setString(2, txtLastName.getText());
        stmt.setString(3, txtEmail.getText());
        stmt.setString(4, txtPhone.getText());
        stmt.setString(5, txtAddress.getText());
        stmt.setString(6, txtCity.getText());
        if (isUpdate) {
            stmt.setInt(7, editingContact.getId());
        }
        if (stmt.executeUpdate() == 0) {
            throw new SQLException("No se encontró el contacto a actualizar");
        }
        conn.commit();
    } catch (SQLException e) {
        conn.rollback();
        throw e;
    }
} catch (SQLException e) {
    e.printStackTrace();
    boolean duplicateEmail = e.getErrorCode() == MYSQL_DUPLICATE_ENTRY;
    Notification.showError(
            "Error al guardar",
            duplicateEmail
                    ? "Ya existe un contacto con ese correo electrónico."
                    : "No se pudo guardar el contacto. Inténtelo nuevamente."
    );
    return;
}
```

Esto funciona, pero tiene problemas:

- **Acoplamiento:** si cambias MySQL por otra base de datos, tienes que modificar el controlador.
- **Duplicación:** la apertura de conexiones y el manejo de transacciones se repiten en cada método.
- **Difícil de probar:** no puedes probar la lógica sin levantar la interfaz gráfica y una base de datos real.
- **Clase demasiado grande:** cuesta encontrar qué parte hace qué.

> **Ejercicio previo:** marca en `MainController` cada línea que use `Connection`, `PreparedStatement`, `ResultSet` o `SQLException`. Todas esas líneas deben desaparecer del controlador al terminar esta guía.

---

## 2. Arquitectura objetivo

```text
┌──────────────────────┐
│  Vista (FXML + CSS)  │  main-view.fxml, application.css
└──────────┬───────────┘
           │ eventos (onAction) / fx:id
┌──────────▼───────────┐
│     Controlador      │  MainController: lee la vista, muestra mensajes
└──────────┬───────────┘
           │ llama métodos de negocio
┌──────────▼───────────┐
│       Servicio       │  ContactService: reglas de negocio
└──────────┬───────────┘
           │ usa la interfaz (no la implementación)
┌──────────▼───────────┐
│    DAO (interfaz)    │  ContactDao
└──────────┬───────────┘
           │ implementada por
┌──────────▼───────────┐
│  DAO (implement.)    │  ContactDaoImpl: SQL con JDBC
└──────────┬───────────┘
           │ DbConnection.getConnection()
┌──────────▼───────────┐
│    MySQL / MariaDB   │  tabla contacts
└──────────────────────┘
```

Regla de oro: **cada capa solo conoce a la capa inmediatamente inferior**.

| Capa | Puede conocer | No debe conocer |
|---|---|---|
| Controlador | Vista, servicio, modelo, `Notification` | SQL, `Connection`, `SQLException`, el DAO |
| Servicio | Interfaz DAO, modelo, validadores | JavaFX (`TextField`, `Label`, `Alert`...), SQL |
| DAO | `DbConnection`, JDBC, modelo | JavaFX, reglas de negocio |
| Modelo | Nada de las otras capas | Todo lo anterior |

---

## Paso 1: Crear los paquetes

Dentro de `src/main/java/cl/duoc/contactsfx/` crea estos paquetes nuevos:

| Paquete | Contenido |
|---|---|
| `dao` | La interfaz `ContactDao` y las excepciones de acceso a datos |
| `dao/impl` | La clase `ContactDaoImpl` |
| `service` | La clase `ContactService` y las excepciones de negocio |

Estructura esperada al final:

```text
cl/duoc/contactsfx/
├── controller/
│   └── MainController.java
├── dao/
│   ├── ContactDao.java
│   ├── DaoException.java
│   ├── DuplicateEmailException.java
│   └── impl/
│       └── ContactDaoImpl.java
├── database/
│   └── DbConnection.java
├── model/
│   └── Contact.java
├── service/
│   ├── ContactNotFoundException.java
│   ├── ContactService.java
│   └── ValidationException.java
├── utils/
│   └── ...
├── ContactsFXApplication.java
└── Launcher.java
```

La primera línea de cada archivo declara su paquete, que debe coincidir con la carpeta:

```java
package cl.duoc.contactsfx.dao;
```

```java
package cl.duoc.contactsfx.dao.impl;
```

```java
package cl.duoc.contactsfx.service;
```

> **Sobre `module-info.java`:** no necesitas agregar nada. Los paquetes nuevos son internos del módulo, y solo los paquetes con controladores FXML necesitan `opens ... to javafx.fxml`. Si más adelante creas otro controlador en un paquete distinto, ahí sí debes agregar su `opens`.

---

## Paso 2: Revisar el modelo

La clase `model/Contact` ya existe y no necesitas modificarla. Fíjate en que:

- Representa **una fila** de la tabla `contacts`.
- Tiene un `id` que la base de datos genera (`AUTO_INCREMENT`). Un contacto nuevo, que aún no se ha guardado, tiene `id` igual a `0`.
- Usa propiedades de JavaFX para que la `TableView` se actualice sola.

```java
public class Contact {
    private final IntegerProperty id = new SimpleIntegerProperty();
    private final StringProperty firstName = new SimpleStringProperty();
    private final StringProperty lastName = new SimpleStringProperty();
    private final StringProperty email = new SimpleStringProperty();
    private final StringProperty phone = new SimpleStringProperty();
    private final StringProperty address = new SimpleStringProperty();
    private final StringProperty city = new SimpleStringProperty();

    public Contact(int id, String firstName, String lastName, String email, String phone, String address, String city) {
        this.id.setValue(id);
        this.firstName.setValue(firstName);
        this.lastName.setValue(lastName);
        this.email.setValue(email);
        this.phone.setValue(phone);
        this.address.setValue(address);
        this.city.setValue(city);
    }

    public String getFirstName() {
        return this.firstName.getValue();
    }

    public void setFirstName(String firstName) {
        this.firstName.setValue(firstName);
    }

    public StringProperty firstNameProperty() {
        return firstName;
    }

    // ... getter, setter y xxxProperty() para cada atributo
}
```

> **Para discutir en clase:** el modelo usa `StringProperty`, que pertenece a JavaFX. ¿Es eso un problema para un DAO, que no debería conocer JavaFX? En este proyecto lo aceptamos por simplicidad. En proyectos grandes se suele separar una entidad simple (POJO) para persistencia de un modelo de vista con propiedades.

---

## Paso 3: Crear las excepciones de acceso a datos

El controlador no debe recibir `SQLException`, porque eso lo ataría a JDBC. El DAO debe **traducir** los errores de la base de datos a excepciones propias.

### 3.1 `DaoException`

Crea `dao/DaoException.java`:

- Debe extender `RuntimeException`. Al ser no comprobada (*unchecked*), no obliga a escribir `throws` en todas las capas.
- Agrega un constructor que reciba un mensaje y la causa original (`String message, Throwable cause`), para no perder el `SQLException` al depurar.

```java
public class DaoException extends RuntimeException {
    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

### 3.2 `DuplicateEmailException`

Crea `dao/DuplicateEmailException.java`:

- Debe extender `DaoException`.
- Representa el caso concreto de "ya existe un contacto con ese correo".
- El DAO la lanzará cuando MySQL responda con el código de error `1062` (`ER_DUP_ENTRY`).

```java
public class DuplicateEmailException extends DaoException {
    public DuplicateEmailException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

> **Pista:** hoy esa detección está en `MainController.onSaveClick()`, en la constante `MYSQL_DUPLICATE_ENTRY`. Esa lógica se moverá al DAO en el paso 5.

---

## Paso 4: Definir la interfaz DAO

Crea la interfaz `dao/ContactDao.java`. Una interfaz es un **contrato**: dice *qué* operaciones existen, pero no *cómo* se hacen.

### Métodos que debe declarar

| Método | Retorno | Descripción |
|---|---|---|
| `findAll()` | `List<Contact>` | Devuelve todos los contactos |
| `findById(int id)` | `Optional<Contact>` | Busca un contacto por su id; vacío si no existe |
| `insert(Contact contact)` | `void` | Guarda un contacto nuevo |
| `update(Contact contact)` | `boolean` | Actualiza un contacto existente; `false` si no encontró la fila |
| `delete(int id)` | `boolean` | Elimina un contacto; `false` si no encontró la fila |

```java
public interface ContactDao {
    List<Contact> findAll();

    Optional<Contact> findById(int id);

    void insert(Contact contact);

    boolean update(Contact contact);

    boolean delete(int id);
}
```

### Recomendaciones

- Usa `Optional<Contact>` en `findById` en vez de devolver `null`. Así quien llama queda obligado a considerar el caso "no encontrado".
- **No** declares `throws SQLException` en la interfaz. Si lo haces, la interfaz queda atada a JDBC y no podrías implementarla con otra tecnología.
- Documenta cada método con Javadoc. Indica qué excepción lanza; por ejemplo, que `insert` y `update` lanzan `DuplicateEmailException` si el correo ya existe.

> **Pregunta de reflexión:** ¿por qué el servicio debe depender de `ContactDao` (la interfaz) y no de `ContactDaoImpl` (la clase)? Piensa qué pasaría si quisieras probar el servicio sin una base de datos real.

---

## Paso 5: Implementar el DAO con JDBC

Crea `dao/impl/ContactDaoImpl.java`, que implementa `ContactDao`. Aquí, y solo aquí, vive todo el SQL.

### 5.1 Trasladar el código existente

Casi todo el código que necesitas ya está en `MainController`. Usa esta tabla para ubicarlo:

| Método del DAO | Código de origen en `MainController` |
|---|---|
| `findAll()` | La consulta `SELECT` y el ciclo `while (rs.next())` de `loadData()` |
| `insert()` | La rama `INSERT` de `onSaveClick()` |
| `update()` | La rama `UPDATE` de `onSaveClick()` |
| `delete()` | El `DELETE` de `onDeleteClick()` |
| `findById()` | No existe; créalo a partir de `findAll()` agregando `WHERE id = ?` |

Guarda las sentencias SQL como constantes de la clase. Así quedan todas juntas y cada método solo hace referencia a la que necesita:

```java
public class ContactDaoImpl implements ContactDao {
    private static final String SELECT_ALL = """
            SELECT id, first_name, last_name, email, phone, address, city
            FROM contacts
            """;
    private static final String SELECT_BY_ID = """
            SELECT id, first_name, last_name, email, phone, address, city
            FROM contacts
            WHERE id = ?
            """;
    private static final String INSERT = """
            INSERT INTO contacts (first_name, last_name, email, phone, address, city)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
    private static final String UPDATE = """
            UPDATE contacts
            SET first_name = ?, last_name = ?, email = ?, phone = ?, address = ?, city = ?
            WHERE id = ?
            """;
    private static final String DELETE = "DELETE FROM contacts WHERE id = ?";
    private static final int MYSQL_DUPLICATE_ENTRY = 1062;

    // ... métodos
}
```

### 5.2 Reglas para cada método

1. Obtén la conexión con `DbConnection.getConnection()`.
2. Usa **try-with-resources** para `Connection`, `PreparedStatement` y `ResultSet`, de modo que siempre se cierren.
3. Usa siempre `PreparedStatement` con parámetros `?`. **Nunca** concatenes valores del usuario en el SQL, porque eso permite la inyección SQL.
4. En las operaciones de escritura (`insert`, `update`, `delete`), conserva la transacción: `setAutoCommit(false)`, `commit()` si todo sale bien y `rollback()` si hay error.
5. Captura `SQLException` y tradúcela:
   - Si `e.getErrorCode() == 1062`, lanza `DuplicateEmailException`.
   - En cualquier otro caso, lanza `DaoException` con un mensaje claro y la excepción original como causa.
6. Usa `executeUpdate()` para saber cuántas filas se afectaron. En `update` y `delete`, devuelve `true` si fue mayor que 0.

### 5.3 Métodos auxiliares recomendados

Crea un método privado, por ejemplo `mapRow(ResultSet rs)`, que convierta la fila actual de un `ResultSet` en un `Contact`. Así `findAll()` y `findById()` no repiten el mismo código.

```java
private static Contact mapRow(ResultSet rs) throws SQLException {
    return new Contact(
            rs.getInt("id"),
            rs.getString("first_name"),
            rs.getString("last_name"),
            rs.getString("email"),
            rs.getString("phone"),
            rs.getString("address"),
            rs.getString("city")
    );
}
```

Del mismo modo, `insert` y `update` asignan los mismos seis parámetros en el mismo orden. Un segundo método auxiliar, `setFields`, evita repetirlos:

```java
private static void setFields(PreparedStatement stmt, Contact contact) throws SQLException {
    stmt.setString(1, contact.getFirstName());
    stmt.setString(2, contact.getLastName());
    stmt.setString(3, contact.getEmail());
    stmt.setString(4, contact.getPhone());
    stmt.setString(5, contact.getAddress());
    stmt.setString(6, contact.getCity());
}
```

### 5.4 Consultas: `findAll` y `findById`

Las consultas no modifican datos, así que no necesitan transacción:

```java
@Override
public List<Contact> findAll() {
    try (Connection conn = DbConnection.getConnection();
         PreparedStatement stmt = conn.prepareStatement(SELECT_ALL);
         ResultSet rs = stmt.executeQuery()) {
        List<Contact> contacts = new ArrayList<>();
        while (rs.next()) {
            contacts.add(mapRow(rs));
        }
        return contacts;
    } catch (SQLException e) {
        throw new DaoException("Error al obtener los contactos", e);
    }
}
```

En `findById`, el `ResultSet` va en un `try` propio, porque se crea después de asignar el parámetro:

```java
@Override
public Optional<Contact> findById(int id) {
    try (Connection conn = DbConnection.getConnection();
         PreparedStatement stmt = conn.prepareStatement(SELECT_BY_ID)) {
        stmt.setInt(1, id);
        try (ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        }
    } catch (SQLException e) {
        throw new DaoException("Error al obtener el contacto con id " + id, e);
    }
}
```

### 5.5 Escrituras: `insert`, `update` y `delete`

Las tres siguen el mismo esquema: un `try` interno que confirma o deshace la transacción, y un `catch` externo que traduce el `SQLException`.

```java
@Override
public void insert(Contact contact) {
    try (Connection conn = DbConnection.getConnection();
         PreparedStatement stmt = conn.prepareStatement(INSERT)) {
        try {
            conn.setAutoCommit(false);
            setFields(stmt, contact);
            stmt.executeUpdate();
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        }
    } catch (SQLException e) {
        if (e.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
            throw new DuplicateEmailException("Ya existe un contacto con ese correo electrónico", e);
        } else {
            throw new DaoException("Error al insertar el contacto", e);
        }
    }
}
```

`update` agrega el parámetro del `WHERE` y devuelve si encontró la fila:

```java
@Override
public boolean update(Contact contact) {
    try (Connection conn = DbConnection.getConnection();
         PreparedStatement stmt = conn.prepareStatement(UPDATE)) {
        try {
            conn.setAutoCommit(false);
            setFields(stmt, contact);
            stmt.setInt(7, contact.getId());
            boolean success = stmt.executeUpdate() > 0;
            conn.commit();
            return success;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        }
    } catch (SQLException e) {
        if (e.getErrorCode() == MYSQL_DUPLICATE_ENTRY) {
            throw new DuplicateEmailException("Ya existe un contacto con ese correo electrónico", e);
        } else {
            throw new DaoException("Error al actualizar el contacto", e);
        }
    }
}
```

> **Detalle de MySQL:** por defecto, Connector/J cuenta en `executeUpdate()` las filas *encontradas* por el `WHERE`, no solo las modificadas. Si el usuario guarda sin cambiar nada, igual devuelve `1`. Un `0` significa que el `id` no existe.

`delete` no puede producir un correo duplicado, así que solo traduce a `DaoException`:

```java
@Override
public boolean delete(int id) {
    try (Connection conn = DbConnection.getConnection();
         PreparedStatement stmt = conn.prepareStatement(DELETE)) {
        try {
            conn.setAutoCommit(false);
            stmt.setInt(1, id);
            boolean success = stmt.executeUpdate() > 0;
            conn.commit();
            return success;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        }
    } catch (SQLException e) {
        throw new DaoException("Error al eliminar el contacto", e);
    }
}
```

### 5.6 Teléfono opcional

El teléfono puede venir vacío desde el formulario. Decide qué guardar en ese caso:

- Una cadena vacía `""`, que es lo que hace el código actual, o
- `NULL` en la base de datos, usando `stmt.setNull(4, Types.VARCHAR)`.

La columna `phone` admite `NULL`, así que la segunda opción es más correcta. Elige una y aplícala de forma consistente en `insert` y `update`.

> **Nota:** en el paso 6 el servicio convierte el teléfono vacío en `null` antes de llamar al DAO. Con el driver de MySQL, `stmt.setString(4, null)` también guarda `NULL`, así que no es obligatorio usar `setNull`. Aun así, `setNull` deja explícita la intención.

> **Comprobación:** al terminar este paso, `ContactDaoImpl` no debe importar nada de `javafx.*`.

---

## Paso 6: Crear la capa de servicio

Crea `service/ContactService.java`. El servicio contiene las **reglas de negocio**: lo que la aplicación debe garantizar sin importar cómo se ingresen o guarden los datos.

### 6.1 Dependencia del DAO

- Declara un atributo `private final ContactDao contactDao;`.
- Recíbelo por el **constructor**: `public ContactService(ContactDao contactDao)`.
- No hagas `new ContactDaoImpl()` dentro del servicio. Recibir la dependencia desde fuera se llama **inyección de dependencias** y permite cambiar la implementación sin tocar el servicio.

```java
public class ContactService {
    private final ContactDao contactDao;

    public ContactService(ContactDao contactDao) {
        this.contactDao = Objects.requireNonNull(contactDao, "contactDao no puede ser null");
    }

    // ... métodos
}
```

### 6.2 Crear las excepciones de negocio

Así como el DAO tiene sus propias excepciones (paso 3), el servicio necesita excepciones que expresen errores de negocio. Créalas en el paquete `service`. Ambas deben extender `RuntimeException`, igual que `DaoException`.

#### `ValidationException`

Crea `service/ValidationException.java`. Representa un contacto que no cumple las reglas de negocio.

- Agrega un atributo `private final List<String> errors` con un mensaje por cada regla que no se cumplió.
- El constructor recibe esa lista y llama a `super(...)` con todos los mensajes unidos por un salto de línea (`String.join("\n", errors)`). Así `getMessage()` devuelve todos los errores juntos.
- Guarda una copia inmutable de la lista con `List.copyOf(errors)`, para que nadie la modifique desde fuera.
- Agrega un método `getErrors()` que devuelva la lista.

```java
public class ValidationException extends RuntimeException {
    private final List<String> errors;

    public ValidationException(List<String> errors) {
        super(String.join("\n", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> getErrors() {
        return errors;
    }
}
```

> **¿Por qué no usar `IllegalArgumentException`?** Es una excepción muy general: también la lanzan muchos métodos de Java ante errores de programación. Si el controlador la captura, podría ocultar un bug haciéndolo pasar por un error del usuario. Una excepción propia deja claro que se trata de datos inválidos.

#### `ContactNotFoundException`

Crea `service/ContactNotFoundException.java`. Representa un contacto que se intentó actualizar pero ya no existe en la base de datos; por ejemplo, porque se eliminó mientras se editaba.

- Agrega un constructor que reciba el `id` del contacto y arme el mensaje.

```java
public class ContactNotFoundException extends RuntimeException {
    public ContactNotFoundException(int id) {
        super("No se encontró el contacto con id " + id);
    }
}
```

> **¿Por qué no está en el paquete `dao`?** El DAO no considera un error que `update` no encuentre la fila: solo devuelve `false`. Es el servicio el que decide que, al guardar, eso es un error que el usuario debe conocer.

### 6.3 Métodos del servicio

| Método | Retorno | Qué hace |
|---|---|---|
| `getAllContacts()` | `List<Contact>` | Delega en `contactDao.findAll()` |
| `save(Contact contact)` | `void` | Normaliza y valida el contacto. Si su `id` es `0`, llama a `insert`; si no, a `update` |
| `delete(int id)` | `boolean` | Delega en `contactDao.delete(id)` y devuelve si se eliminó |

En `save`:

1. Si el contacto es `null`, lanza `NullPointerException` con `Objects.requireNonNull(contact, ...)`. Un contacto `null` es un error de programación, no un dato inválido del usuario.
2. Normaliza los datos (sección 6.4).
3. Valida las reglas de negocio (sección 6.5). Si alguna falla, lanza `ValidationException`.
4. Si el `id` es `0`, llama a `contactDao.insert(contact)`.
5. Si no, llama a `contactDao.update(contact)`. Si devuelve `false`, lanza `ContactNotFoundException`.

Separa la normalización y la validación en métodos privados, para que `save` se lea como una lista de pasos:

```java
public List<Contact> getAllContacts() {
    return contactDao.findAll();
}

public void save(Contact contact) {
    Objects.requireNonNull(contact, "contact no puede ser null");

    normalize(contact);
    validate(contact);

    if (contact.getId() == 0) {
        contactDao.insert(contact);
    } else if (!contactDao.update(contact)) {
        throw new ContactNotFoundException(contact.getId());
    }
}

public boolean delete(int id) {
    return contactDao.delete(id);
}
```

### 6.4 Normalizar los datos

Antes de validar, prepara los datos:

- Quita los espacios al inicio y al final de cada texto con `strip()`. Cuidado: `strip()` falla si el valor es `null`, así que crea un método auxiliar que lo tolere.
- Si el teléfono queda vacío, cámbialo por `null`. La columna `phone` admite `NULL`, y así se guarda `NULL` en vez de una cadena vacía (revisa la sección 5.6).

```java
private void normalize(Contact contact) {
    contact.setFirstName(strip(contact.getFirstName()));
    contact.setLastName(strip(contact.getLastName()));
    contact.setEmail(strip(contact.getEmail()));
    contact.setAddress(strip(contact.getAddress()));
    contact.setCity(strip(contact.getCity()));

    String phone = strip(contact.getPhone());
    contact.setPhone(phone == null || phone.isEmpty() ? null : phone);
}

private static String strip(String value) {
    return value == null ? null : value.strip();
}
```

### 6.5 Reglas de negocio que debe aplicar

El servicio debe verificar:

- Nombre, apellido, correo, dirección y ciudad no están vacíos.
- El correo cumple el formato, usando `EmailValidator.isValid()`.
- Si hay teléfono, cumple el formato E.164, usando `PhoneValidator.isValid()`.

Revisa **todas** las reglas antes de lanzar la excepción: agrega cada error a una `List<String>` y, al final, si la lista no está vacía, lanza `ValidationException` con ella. Así el usuario ve todos los problemas de una vez y no uno por uno.

```java
private void validate(Contact contact) {
    List<String> errors = new ArrayList<>();

    if (isBlank(contact.getFirstName())) {
        errors.add("El nombre es obligatorio");
    }
    if (isBlank(contact.getLastName())) {
        errors.add("El apellido es obligatorio");
    }
    if (isBlank(contact.getEmail())) {
        errors.add("El correo es obligatorio");
    } else if (!EmailValidator.isValid(contact.getEmail())) {
        errors.add("El correo no es válido");
    }
    if (contact.getPhone() != null && !PhoneValidator.isValid(contact.getPhone())) {
        errors.add("El teléfono no es válido");
    }
    if (isBlank(contact.getAddress())) {
        errors.add("La dirección es obligatoria");
    }
    if (isBlank(contact.getCity())) {
        errors.add("La ciudad es obligatoria");
    }

    if (!errors.isEmpty()) {
        throw new ValidationException(errors);
    }
}

private static boolean isBlank(String value) {
    return value == null || value.isBlank();
}
```

> **¿Y la validación del controlador?** Puedes conservarla. El controlador valida para **mostrar los errores junto a cada campo** (experiencia de usuario). El servicio valida para **garantizar la integridad**, aunque los datos lleguen desde otro lugar, como una importación o un test. Validar en ambas capas no es duplicación inútil: cada una cumple un propósito distinto.

> **Comprobación:** al terminar este paso, `ContactService` no debe importar nada de `javafx.scene.*` ni de `java.sql.*`.

---

## Paso 7: Incorporar el servicio en el controlador

Ahora el controlador deja de hablar con la base de datos y pasa a usar el servicio.

### 7.1 Crear el servicio en el controlador

JavaFX crea el controlador con su constructor vacío, así que no puedes recibir el servicio por parámetro de forma directa. Por ahora, créalo como atributo:

- Declara `private final ContactService contactService` e inicialízalo con `new ContactService(new ContactDaoImpl())`.
- Este es el **único lugar** del controlador donde aparece `ContactDaoImpl`.

```java
public class MainController {
    private final ObservableList<Contact> contacts = FXCollections.observableArrayList();
    private final ContactService contactService = new ContactService(new ContactDaoImpl());
    private Contact editingContact;

    // ... componentes @FXML y métodos
}
```

> **Avanzado:** para evitar ese `new`, se puede configurar `FXMLLoader.setControllerFactory(...)` en `ContactsFXApplication` y pasar el servicio al constructor del controlador.

### 7.2 Reemplazar cada método

| Método del controlador | Antes | Después |
|---|---|---|
| `loadData()` | Abre conexión, ejecuta `SELECT`, recorre el `ResultSet` | `contacts.setAll(contactService.getAllContacts())`, dentro de un `try/catch` de `DaoException` |
| `onSaveClick()` | Arma el SQL, maneja la transacción, interpreta el código `1062` | Construye un `Contact` con los datos del formulario y llama a `contactService.save(contact)` |
| `onDeleteClick()` | Ejecuta el `DELETE` con transacción | Llama a `contactService.delete(selectedContact.getId())` |

`loadData()` queda reducido a una llamada al servicio:

```java
private void loadData() {
    try {
        contacts.setAll(contactService.getAllContacts());
    } catch (DaoException e) {
        e.printStackTrace();
        contacts.clear();
        Notification.showError(
                "Error al cargar",
                "No se pudieron cargar los contactos desde la base de datos."
        );
    }
}
```

### 7.3 Construir el `Contact` en `onSaveClick()`

- Si `editingContact` es `null`, crea un `Contact` nuevo con `id` igual a `0`.
- Si no, usa el `id` de `editingContact`.
- Copia los valores de los `TextField` al contacto.

Crea siempre un objeto **nuevo**, aunque se esté editando. El servicio normaliza el contacto que recibe. Si le pasaras `editingContact`, que es la misma instancia que muestra la tabla, la fila cambiaría en pantalla aunque el guardado fallara.

```java
private Contact buildContactFromForm() {
    int id = editingContact == null ? 0 : editingContact.getId();
    return new Contact(
            id,
            txtFirstName.getText(),
            txtLastName.getText(),
            txtEmail.getText(),
            txtPhone.getText(),
            txtAddress.getText(),
            txtCity.getText()
    );
}
```

### 7.4 Manejar las excepciones

Reemplaza el `catch (SQLException e)` por capturas de las nuevas excepciones, **de la más específica a la más general**:

1. `DuplicateEmailException` → "Ya existe un contacto con ese correo electrónico."
2. `ValidationException` → muestra su mensaje (`getMessage()`), que trae todos los errores juntos.
3. `ContactNotFoundException` → "El contacto ya no existe. Es posible que se haya eliminado." Después, limpia el formulario y recarga la tabla.
4. `DaoException` → "No se pudo guardar el contacto. Inténtelo nuevamente."

El orden importa: como `DuplicateEmailException` extiende `DaoException`, si capturas primero `DaoException`, el compilador marcará error porque el `catch` de `DuplicateEmailException` sería inalcanzable. `ValidationException` y `ContactNotFoundException` no heredan de `DaoException`, así que su posición respecto de ella no afecta la compilación. Aun así, mantenerlas antes deja el código ordenado de lo específico a lo general.

En todos los casos, conserva los datos del formulario para que el usuario pueda corregirlos, salvo con `ContactNotFoundException`, donde ya no hay nada que editar.

```java
@FXML
protected void onSaveClick() {
    if (!validateFields()) {
        Notification.showWarning(
                "Error de validación",
                "El formulario tiene errores y no se puede guardar."
        );
        return;
    }

    try {
        contactService.save(buildContactFromForm());
    } catch (DuplicateEmailException e) {
        Notification.showError(
                "Error al guardar",
                "Ya existe un contacto con ese correo electrónico."
        );
        return;
    } catch (ValidationException e) {
        Notification.showWarning("Error de validación", e.getMessage());
        return;
    } catch (ContactNotFoundException e) {
        Notification.showError(
                "Error al guardar",
                "El contacto ya no existe. Es posible que se haya eliminado."
        );
        cleanFields();
        loadData();
        return;
    } catch (DaoException e) {
        e.printStackTrace();
        Notification.showError(
                "Error al guardar",
                "No se pudo guardar el contacto. Inténtelo nuevamente."
        );
        return;
    }

    cleanFields();
    loadData();
}
```

En `onDeleteClick()`, `contactService.delete(...)` devuelve `false` si el contacto ya no existía. Puedes informarlo al usuario o simplemente recargar la tabla. Si el contacto eliminado era el que se estaba editando, sal del modo de edición:

```java
if (result.isPresent() && result.get() == ButtonType.OK) {
    try {
        boolean deleted = contactService.delete(selectedContact.getId());
        if (!deleted) {
            Notification.showInformation(
                    "Eliminar contacto",
                    "El contacto ya no existía en la base de datos."
            );
        }
        if (editingContact != null && editingContact.getId() == selectedContact.getId()) {
            cleanFields();
        }
    } catch (DaoException e) {
        e.printStackTrace();
        Notification.showError(
                "Error al eliminar",
                "No se pudo eliminar el contacto. Inténtelo nuevamente."
        );
    }
}

loadData();
```

### 7.5 Limpiar

- Elimina la constante `MYSQL_DUPLICATE_ENTRY`: ahora es responsabilidad del DAO.
- Elimina los `import` de `java.sql.*` y de `DbConnection`.
- Mantén todo lo que sea de la vista: `cleanFields()`, `fillForm()`, `configTableView()`, las validaciones con etiquetas de error y `setEventsAndBindings()`.

Los `import` del controlador quedan así; no aparece nada de `java.sql`:

```java
import cl.duoc.contactsfx.dao.DaoException;
import cl.duoc.contactsfx.dao.DuplicateEmailException;
import cl.duoc.contactsfx.dao.impl.ContactDaoImpl;
import cl.duoc.contactsfx.model.Contact;
import cl.duoc.contactsfx.service.ContactNotFoundException;
import cl.duoc.contactsfx.service.ContactService;
import cl.duoc.contactsfx.service.ValidationException;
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

import java.util.List;
import java.util.Objects;
import java.util.Optional;
```

> **Comprobación final:** busca en `MainController` las palabras `Connection`, `PreparedStatement`, `ResultSet`, `SQLException`, `DbConnection` y `SELECT`. No debe aparecer ninguna.

---

## Paso 8: Verificar

### 8.1 Compilar y ejecutar

```bash
mvnw.cmd clean javafx:run
```

En Linux, macOS o Git Bash, usa `./mvnw` en vez de `mvnw.cmd`.

### 8.2 Pruebas manuales

| # | Acción | Resultado esperado |
|---|---|---|
| 1 | Abrir la aplicación | La tabla muestra los contactos de la base de datos |
| 2 | Crear un contacto válido | Aparece en la tabla y el contador aumenta |
| 3 | Crear un contacto con un correo ya registrado | Mensaje "Ya existe un contacto con ese correo electrónico." y el formulario conserva los datos |
| 4 | Editar un contacto y guardar | La tabla muestra los cambios |
| 5 | Editar un contacto y cambiar su correo por uno que ya existe | Mensaje de correo duplicado |
| 6 | Eliminar un contacto y confirmar | Desaparece de la tabla |
| 7 | Eliminar un contacto y cancelar | El contacto sigue en la tabla |
| 8 | Detener MySQL y presionar "Refrescar" | Mensaje de error de carga; la aplicación no se cierra |
| 9 | Guardar un contacto sin teléfono | Se guarda correctamente y la columna `phone` queda en `NULL` |
| 10 | Editar un contacto, eliminarlo desde MySQL y presionar "Guardar" | Mensaje de contacto inexistente; el formulario se limpia y la tabla se recarga |

Para la prueba 9, revisa el valor guardado directamente en MySQL:

```sql
SELECT id, first_name, last_name, phone FROM contacts WHERE phone IS NULL;
```

### 8.3 Lista de comprobación de arquitectura

- [ ] `MainController` no importa `java.sql.*` ni `DbConnection`.
- [ ] `MainController` solo nombra `ContactDaoImpl` al crear el servicio.
- [ ] `ContactService` depende de `ContactDao` (la interfaz), recibida por constructor.
- [ ] `ContactService` no importa `javafx.scene.*` ni `java.sql.*`.
- [ ] Los errores de negocio usan `ValidationException` y `ContactNotFoundException`, no `IllegalArgumentException`.
- [ ] `ContactDaoImpl` no importa `javafx.*`, salvo lo que exija el modelo `Contact`.
- [ ] Ninguna capa superior recibe un `SQLException`.
- [ ] Todo el SQL usa `PreparedStatement` con parámetros `?`.
- [ ] Las escrituras usan transacción con `commit` y `rollback`.
