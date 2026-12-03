# Productos API

API REST para la gestión de productos e imágenes desarrollada con **Java 21**, **Spring Boot 4.2**, **PostgreSQL**, **Flyway**, **Azure Blob Storage** y **springdoc OpenAPI 3.2** bajo **Arquitectura Hexagonal**.

---

## Stack tecnológico

- **Lenguaje / Runtime:** Java 21 (Eclipse Temurin)
- **Framework:** Spring Boot 4.2.0 (`spring-boot-starter-webmvc`, `data-jpa`, `validation`, `flyway`)
- **Base de datos:** PostgreSQL 16 + migraciones versionadas con Flyway (`ddl-auto: validate`)
- **Almacenamiento de imágenes:** Azure Blob Storage (`azure-storage-blob 12.37.2`) con contenedor privado y emulador local Azurite
- **Documentación API:** `springdoc-openapi-starter-webmvc-ui 3.2.1` (`/swagger-ui.html`)
- **Pruebas:** JUnit 5 + Mockito + Spring Boot Test (`@WebMvcTest`, `@DataJpaTest`)
- **CI/CD:** GitHub Actions + Azure App Service (Linux, Java 21)

---

## Arquitectura Hexagonal

El código sigue estrictamente la regla de dependencia hacia adentro (`infrastructure -> application -> domain`):

- **`domain`** (`model`, `exception`, `port.in`, `port.out`): Java puro sin imports de Spring, JPA ni SDK de Azure.
- **`application.service`**: implementa los casos de uso (`ProductService`) orquestando puertos de salida.
- **`infrastructure`** (`adapter.in.rest`, `adapter.out.persistence`, `adapter.out.storage`, `config`): adaptadores HTTP, JPA/Hibernate, Azure Blob y configuración de beans.

```mermaid
flowchart LR
    Client["Cliente / Swagger UI"] --> REST["ProductController (REST Adapter)"]
    REST --> InProduct["ProductUseCase (Port In)"]
    REST --> InImage["ProductImageUseCase (Port In)"]
    InProduct --> Service["ProductService (Application)"]
    InImage --> Service
    Service --> OutRepo["ProductRepositoryPort (Port Out)"]
    Service --> OutBlob["ImageStoragePort (Port Out)"]
    OutRepo --> JPA["ProductPersistenceAdapter (JPA + Flyway)"]
    OutBlob --> Azure["AzureBlobImageStorageAdapter"]
    JPA --> DB[("PostgreSQL")]
    Azure --> Blob[("Azure Blob Storage (Privado)")]
```

---

## Infraestructura en Azure y CI/CD

```mermaid
flowchart TD
    Dev["Push a main (GitHub)"] --> GHA["GitHub Actions (build + test + deploy)"]
    GHA -->|"azure/webapps-deploy"| App["Azure App Service (Linux Java 21)"]
    App -->|"JDBC SSL (DB_URL)"| PG[("Azure Database for PostgreSQL")]
    App -->|"Proxy privado (AZURE_STORAGE_CONNECTION_STRING)"| Storage[("Azure Storage Account - Contenedor Privado")]
```

---

## Reglas de negocio y seguridad (OWASP)

- **Producto:** `name` obligatorio, `price > 0` (`BigDecimal`), `stock >= 0`, `status` (`ACTIVE` / `INACTIVE`), `createdAt` y `updatedAt` automáticos.
- **Imágenes:** únicamente **JPG, PNG o WebP** de máximo **5 MB**, validadas por **magic bytes** y coincidencia con el `Content-Type` declarado (no solo por extensión).
- **Almacenamiento seguro:** las imágenes **nunca** se guardan en la BD; la BD solo almacena `image_key` (`products/{id}/{uuid}.{ext}`). El contenedor de Azure es **privado** y la API sirve las imágenes como proxy con `X-Content-Type-Options: nosniff`.
- **Resiliencia:** al eliminar un producto se elimina su imagen en Blob Storage (*best-effort*); si falla el guardado en BD tras subir un blob, se compensa borrando el blob recién creado.
- **Errores sin fuga de información:** `GlobalExceptionHandler` mapea `400`, `404`, `413`, `415` y `500` genérico con `include-stacktrace: never`.
- **Alcance de autenticación:** conforme al alcance del reto RIWI, la API no incluye autenticación/autorización de usuarios; en un entorno productivo abierto debería protegerse mediante JWT o API Gateway.

---

## Endpoints (`/api/v1/productos`)

| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `POST` | `/api/v1/productos` | Crear un producto |
| `GET` | `/api/v1/productos` | Listar productos |
| `GET` | `/api/v1/productos/{id}` | Obtener producto por ID |
| `PUT` | `/api/v1/productos/{id}` | Actualizar producto |
| `DELETE` | `/api/v1/productos/{id}` | Eliminar producto y su imagen asociada |
| `POST` | `/api/v1/productos/{id}/imagen` | Subir imagen (`multipart/form-data`, campo `file`) |
| `GET` | `/api/v1/productos/{id}/imagen` | Consultar imagen del producto |
| `PUT` | `/api/v1/productos/{id}/imagen` | Reemplazar imagen del producto |
| `DELETE` | `/api/v1/productos/{id}/imagen` | Eliminar imagen del producto |

Swagger UI disponible en: `/swagger-ui.html` (o `/swagger-ui/index.html`).

---

## Variables de entorno

Plantilla disponible en [`.env.example`](.env.example). Nunca subas archivos `.env` al repositorio.

| Variable | Descripción | Ejemplo / Valor por defecto |
| :--- | :--- | :--- |
| `DB_URL` | URL JDBC de PostgreSQL | `jdbc:postgresql://localhost:5432/productos_db` |
| `DB_USER` | Usuario de PostgreSQL | `productos_user` |
| `DB_PASSWORD` | Contraseña de PostgreSQL | *(secreto)* |
| `AZURE_STORAGE_CONNECTION_STRING` | Connection string de Azure Storage (obligatoria fuera de perfil `local`) | *(secreto)* |
| `AZURE_STORAGE_CONTAINER_NAME` | Nombre del contenedor privado | `product-images` |
| `SPRING_PROFILES_ACTIVE` | Usar `local` solo si se desea storage en memoria sin Azurite/Azure | `azure` (en Docker) |
| `PORT` | Puerto HTTP asignado por el entorno | `8080` |

---

## Ejecución local

### Opción 1: Todo con Docker Compose (PostgreSQL + Azurite + API)

```bash
docker compose up -d --build
```

Abre Swagger en: `http://localhost:8080/swagger-ui.html`

### Opción 2: Maven local (JDK 21)

```bash
./mvnw clean verify
```

---

## Despliegue automático (GitHub Actions -> Azure App Service)

El workflow [`.github/workflows/ci-cd.yml`](.github/workflows/ci-cd.yml) ejecuta `build`, `verify` y despliega a Azure App Service en cada `push` a `main` usando los siguientes **GitHub Secrets**:

- `AZURE_WEBAPP_NAME`: nombre del App Service en Azure.
- `AZURE_WEBAPP_PUBLISH_PROFILE`: XML del Publish Profile descargado desde Azure App Service.
