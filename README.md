# ContactsFX

Aplicación de escritorio en JavaFX para registrar y administrar contactos. Los datos se guardan en una base de datos MySQL.

## Funcionalidades

- Registrar contactos con nombre, apellido, correo, teléfono, dirección y ciudad.
- Validar el formulario: campos obligatorios, formato de correo y teléfono en formato internacional (E.164, por ejemplo `+56987654321`). El teléfono es opcional.
- Listar los contactos registrados.
- Evitar correos duplicados: si el correo ya está registrado, se muestra un mensaje de error.
- Editar un contacto: selecciónalo en la tabla y presiona **Editar** para cargar sus datos en el formulario. **Guardar** aplica los cambios y **Limpiar** vuelve al modo de nuevo contacto.
- Eliminar un contacto, con confirmación previa.

## Requisitos

- JDK 21.
- MySQL/MariaDB
- No es necesario instalar Maven: el proyecto incluye el Maven Wrapper.

## Tecnologías

- Java y JavaFX 21 (FXML)
- BootstrapFX (estilos)
- MySQL (`mysql-connector-j`)
- Maven

## Estructura

```text
ContactsFX/
├── src/
│   └── main/
│       ├── java/
│       │   ├── cl/duoc/contactsfx/
│       │   │   ├── controller/
│       │   │   │   └── MainController.java
│       │   │   ├── database/
│       │   │   │   └── DbConnection.java
│       │   │   ├── model/
│       │   │   │   └── Contact.java
│       │   │   ├── utils/
│       │   │   │   ├── EmailValidator.java
│       │   │   │   ├── Notification.java
│       │   │   │   └── PhoneValidator.java
│       │   │   ├── ContactsFXApplication.java
│       │   │   └── Launcher.java
│       │   └── module-info.java
│       └── resources/
│           └── cl/duoc/contactsfx/
│               ├── css/
│               │   └── application.css
│               └── view/
│                   └── main-view.fxml
├── LICENSE
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

## Base de datos

Antes de iniciar la aplicación, ejecuta el siguiente *script* en MySQL:

```sql
CREATE DATABASE IF NOT EXISTS contactsfx;
       
USE contactsfx;

CREATE TABLE IF NOT EXISTS contacts (
    id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    first_name VARCHAR(255) NOT NULL,
    last_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone VARCHAR(15) NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100)
);

INSERT INTO contacts (first_name, last_name, email, phone, address, city) VALUES
('Bruce', 'Wayne', 'dark.knight@wayneenterprises.com', '+12025550101', '100 Wayne Manor', 'Gotham City'),
('Clark', 'Kent', 'smallville@dailyplanet.com', '+12025550102', '250 Daily Planet Avenue', 'Metropolis'),
('Diana', 'Prince', 'wondy@themyscira.org', '+12025550103', '150 Embassy Street', 'Washington D.C.'),
('Barry', 'Allen', 'scarlet.speedster@ccpd.org', '+12025550104', '320 Flash Avenue', 'Central City'),
('Hal', 'Jordan', 'highball@ferrisair.com', '+12025550105', '450 Ferris Boulevard', 'Coast City'),
('Dick', 'Grayson', 'boy.wonder@batnetwork.net', '+12025550111', '120 Nightwing Avenue', 'Blüdhaven'),
('Jason', 'Todd', 'little.wing@batnetwork.net', '+12025550112', '250 Crime Alley', 'Gotham City'),
('Tim', 'Drake', 'detective@batnetwork.net', '+12025550113', '310 Robin Street', 'Gotham City'),
('Damian', 'Wayne', 'demon.spawn@wayneenterprises.com', '+12025550114', '100 Wayne Manor', 'Gotham City'),
('Barbara', 'Gordon', 'babs@clocktower.net', '+12025550115', '200 Clock Tower Avenue', 'Gotham City'),
('Alfred', 'Pennyworth', 'a.pennyworth@wayneenterprises.com', '+12025550120', '100 Wayne Manor', 'Gotham City'),
('Arthur', 'Curry', 'sea.king@atlantis.org', '+12025550106', '80 Lighthouse Road', 'Amnesty Bay'),
('James', 'Gordon', 'j.gordon@gcpd.org', '+12025550121', '100 GCPD Headquarters', 'Gotham City'),
('Victor', 'Stone', 'vic@starlabs.com', '+12025550109', '300 Titans Avenue', 'Detroit'),
('John', 'Jones', 'jonn@watchtower.org', '+12025550110', '210 Mars Street', 'Middleton');
```

## Ejecución

En Windows:

```bash
mvnw.cmd clean javafx:run
```

En Linux, macOS o Git Bash:

```bash
./mvnw clean javafx:run
```

## Autor

José Miguel Candia - [GitHub](https://github.com/jmcandia)

## Licencia

Este proyecto está bajo la licencia MIT. Consulta el archivo [LICENSE](LICENSE) para más detalles.

