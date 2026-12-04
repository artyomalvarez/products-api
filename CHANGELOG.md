# Changelog

Registro cronológico de cambios del proyecto `productos-api` (zona horaria `America/Bogota`).

[2026-12-02 18:27] [Added] Se configuró `AGENTS.md`, la estructura de paquetes de arquitectura hexagonal bajo `co.riwi.productos_api`, y la Fase 1 completa del dominio en Java puro (`Product`, `ProductStatus`, `ImageType`, `ProductImage`, `InvalidProductException`, `ProductNotFoundException`, `InvalidImageException`) junto con 24 pruebas unitarias en JUnit 5 (`ProductTest`, `ProductImageTest`).

Motivo: establecer las reglas de negocio invariantes (nombre obligatorio, precio mayor a cero, stock no negativo e imágenes JPG/PNG/WebP de hasta 5 MB validadas por magic bytes) completamente aisladas de Spring, JPA y Lombok para cumplir con la arquitectura hexagonal y facilitar pruebas rápidas sin infraestructura.

[2026-12-02 18:59] [Added] Se implementó la Fase 2 con los puertos de entrada (`ProductUseCase`, `ProductImageUseCase`), puertos de salida (`ProductRepositoryPort`, `ImageStoragePort`), el modelo `StoredImage`, la excepción `ProductImageNotFoundException`, el caso de uso `ProductService` en `application.service` sin dependencias de Spring/JPA y 19 pruebas unitarias con Mockito (`ProductServiceTest`).

Motivo: desacoplar la orquestación de casos de uso del producto y sus imágenes respecto a la base de datos y Azure Blob Storage mediante inversión de dependencias, garantizando además limpieza de blobs al eliminar o reemplazar imágenes y compensación ante fallos de persistencia.

[2026-12-02 19:09] [Security] Se endureció `.gitignore` para excluir archivos locales de variables de entorno y secretos (`.env`, `.env.*`, `application-local.*`, `*.log`) manteniendo permitido `.env.example`, y se inicializó el repositorio Git local en la rama `main` con commits atómicos por fase.

Motivo: prevenir la exposición accidental de credenciales en el historial de Git desde el inicio del proyecto y dejar el repositorio listo para enlazar con el remoto en GitHub.

[2026-12-02 19:32] [Added] Se implementó la Fase 3 de persistencia con Hibernate/Spring Data JPA (`ProductEntity`, `ProductJpaRepository`, `ProductMapper`, `ProductPersistenceAdapter`), migración Flyway `V1__create_products.sql`, configuración en `application.yml` con variables de entorno (`DB_URL`, `DB_USER`, `DB_PASSWORD`) y `ddl-auto: validate`, `docker-compose.yml` con PostgreSQL 16, `.env.example` y pruebas de persistencia (`ProductPersistenceAdapterTest`). Además se eliminó `spring-boot-h2console` y se restringió H2 exclusivamente a `<scope>test</scope>`.

Motivo: persistir productos en PostgreSQL manteniendo la entidad JPA desacoplada del dominio mediante mapper explícito, versionando el esquema con Flyway, evitando exponer la consola H2 o credenciales en el repositorio, y asegurando pruebas reproducibles en local y CI.

[2026-12-02 19:50] [Added] Se implementó la Fase 4 con el adaptador REST (`ProductController`, `CreateProductRequest`, `UpdateProductRequest`, `ProductResponse`, `ErrorResponse`, `GlobalExceptionHandler`), documentación OpenAPI/Swagger con `springdoc-openapi-starter-webmvc-ui:3.2.1` (`OpenApiConfig`), cableado hexagonal de beans (`ApplicationConfig`), adaptador temporal `InMemoryImageStorageAdapter` (hasta integrar Azure Blob en Fase 5), límites multipart de 5 MB, cabeceras seguras en descarga de imágenes y 15 pruebas de controlador con `@WebMvcTest` (`ProductControllerTest`) más verificación de `/v3/api-docs`.

Motivo: exponer el CRUD completo de productos y gestión de imágenes con validación estricta, códigos HTTP precisos (400, 404, 413, 415, 500 sin fugas internas) y Swagger interactivo compatible con Spring Boot 4.2.

[2026-12-03 18:11] [Fixed] Se resolvieron los 4 hallazgos técnicos de auditoría en la rama `fix/audit-hardening`: se restringió `InMemoryImageStorageAdapter` a `@Profile("local")` en `ApplicationConfig` (activando `@ActiveProfiles("local")` en `ProductosApiApplicationTests`), se amplió `spring.servlet.multipart.max-request-size` a `6MB` manteniendo `5MB` por archivo, se aplicó borrado best-effort de blobs con `System.Logger` en `ProductService` (y 2 pruebas en `ProductServiceTest`), y se limpió `pom.xml` eliminando metadatos vacíos de Initializr y la dependencia no utilizada de Lombok.

Motivo: evitar fallbacks silenciosos a almacenamiento en memoria en producción, prevenir falsos errores 413 por cabeceras multipart, evitar errores 500 cuando falla la limpieza del blob tras eliminar el producto en BD y mantener el POM limpio.

[2026-12-03 18:16] [Changed] Se versionaron y tradujeron al español las rutas REST y la documentación Swagger (`ProductController`, `ProductResponse`, `OpenApiConfig`, `application.yml`, `ProductControllerTest`, `ProductosApiApplicationTests`): ruta base `/api/v1/productos`, subrecurso `/api/v1/productos/{id}/imagen`, etiqueta `Productos`, descripciones en español y eliminación de `operations-sorter: method` para respetar el orden de declaración en Swagger UI.

Motivo: alinear los endpoints y la presentación de Swagger UI con el formato versionado `/api/v1/...` y el estándar en español solicitado para la entrega sin afectar el dominio ni los casos de uso.

[2026-12-03 18:34] [Added] Se dockerizó la API en la rama `chore/dockerize-api` agregando `Dockerfile` multi-stage (Maven/JDK 21 -> JRE 21 Alpine con usuario no root), `.dockerignore` y el servicio `api` en `docker-compose.yml` conectado a `postgres`.

Motivo: permitir ejecutar y gestionar la API completa junto a PostgreSQL desde Docker Desktop con build reproducible y usuario sin privilegios de root.

[2026-12-03 18:43] [Added] Se implementó la Fase 5 con el adaptador de Azure Blob Storage (`com.azure:azure-storage-blob:12.37.2`, `AzureBlobImageStorageAdapter`, `AzureStorageProperties`, `AzureStorageConfig` con `@Profile("!local")`), servicio `azurite` en `docker-compose.yml`, variables en `.env.example` y `application.yml`, y 6 pruebas unitarias con Mockito (`AzureBlobImageStorageAdapterTest`).

Motivo: almacenar imágenes de productos en un contenedor privado de Azure Blob Storage bajo claves impredecibles (`products/{id}/{uuid}.{ext}`), sirviéndolas mediante proxy desde la API, manteniendo fail-fast en producción si falta la cadena de conexión y permitiendo pruebas locales con el emulador Azurite.

[2026-12-03 18:51] [Added] Se completaron las Fases 6, 8 y 9 en la rama `feat/ci-cd-docs`: auditoría de secretos en el historial Git, `server.port: ${PORT:8080}` en `application.yml` para compatibilidad con Azure App Service, workflow CI/CD en `.github/workflows/ci-cd.yml` (build, verify y deploy a `main` con `azure/webapps-deploy@v3`), y `README.md` completo con diagramas Mermaid (Arquitectura Hexagonal e infraestructura Azure), endpoints, variables de entorno y alcance de seguridad.

Motivo: automatizar la integración y despliegue continuo hacia Azure App Service sin exponer credenciales en el repositorio y documentar la arquitectura y operación completa del proyecto.

[2026-12-03 19:28] [Security] Se actualizó `.gitignore` para excluir perfiles de publicación de Azure (`*.PublishSettings`), certificados/llaves (`*.pfx`, `*.pem`, `*.key`), archivos locales de perfiles (`application-azure.*`, `application-prod.*`) y archivos temporales del emulador Azurite.

Motivo: evitar que credenciales descargadas desde el Portal de Azure o datos locales de Azurite se suban por accidente al repositorio.
