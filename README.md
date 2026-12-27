# Image Gallery

A Java Spring MVC image gallery backed by MySQL and Hibernate. It supports
uploading, listing, updating metadata, deleting, downloading, and viewing
images in a browser.

## Technology Stack

- Java 11
- Spring MVC 5
- Hibernate 5
- MySQL Connector/J
- JSP and JSTL
- Maven
- Apache Commons FileUpload

## Prerequisites

- JDK 11 or newer
- Maven 3.8 or newer
- MySQL 8
- A Jakarta/Javax Servlet-compatible application server such as Tomcat 9

## Database Setup

Create a database:

```sql
CREATE DATABASE mvc;
```

Hibernate is configured with `hbm2ddl.auto=update`, so the entity schema can
be created automatically when the application starts.

## Configuration

Set environment variables before starting the application:

```text
DB_URL=jdbc:mysql://localhost:3306/mvc
DB_USERNAME=root
DB_PASSWORD=<YOUR_DATABASE_PASSWORD>
```

The values in `spring-servlet.xml` provide local fallbacks for development.
Never commit a real database password.

## Build and Run

```bash
cd Image_Gallery-main/mymvcproject
mvn clean package
```

Deploy `target/mymvcproject.war` to Tomcat 9 and open:

```text
http://localhost:8080/mymvcproject/
```

## Routes

- `GET /` — image table
- `GET /getImages` — gallery view
- `GET /addImage` — add form
- `POST /processadd` — upload one or more images
- `GET /update/{id}` — update form
- `POST /processupdate` — update image metadata or replace image
- `GET /delete/{id}` — delete an image
- `GET /download/{id}` — download an image

## Project Structure

```text
src/main/java/mymvcproject/
  controller/  Spring MVC controllers
  dao/         Hibernate data access
  model/       JPA entities
src/main/webapp/WEB-INF/
  views/       JSP views
  spring-servlet.xml
  web.xml
```

## Tests

```bash
mvn test
```

## Limitations

- Database credentials must be supplied locally or by the deployment environment.
- No authentication or authorization is implemented.
- Large images are stored as database blobs and may require database tuning.
