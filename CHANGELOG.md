# Changelog

Registro cronológico de cambios del proyecto `productos-api` (zona horaria `America/Bogota`).

[2026-12-02 18:27] [Added] Se configuró `AGENTS.md`, la estructura de paquetes de arquitectura hexagonal bajo `co.riwi.productos_api`, y la Fase 1 completa del dominio en Java puro (`Product`, `ProductStatus`, `ImageType`, `ProductImage`, `InvalidProductException`, `ProductNotFoundException`, `InvalidImageException`) junto con 24 pruebas unitarias en JUnit 5 (`ProductTest`, `ProductImageTest`).

Motivo: establecer las reglas de negocio invariantes (nombre obligatorio, precio mayor a cero, stock no negativo e imágenes JPG/PNG/WebP de hasta 5 MB validadas por magic bytes) completamente aisladas de Spring, JPA y Lombok para cumplir con la arquitectura hexagonal y facilitar pruebas rápidas sin infraestructura.

[2026-12-02 18:59] [Added] Se implementó la Fase 2 con los puertos de entrada (`ProductUseCase`, `ProductImageUseCase`), puertos de salida (`ProductRepositoryPort`, `ImageStoragePort`), el modelo `StoredImage`, la excepción `ProductImageNotFoundException`, el caso de uso `ProductService` en `application.service` sin dependencias de Spring/JPA y 19 pruebas unitarias con Mockito (`ProductServiceTest`).

Motivo: desacoplar la orquestación de casos de uso del producto y sus imágenes respecto a la base de datos y Azure Blob Storage mediante inversión de dependencias, garantizando además limpieza de blobs al eliminar o reemplazar imágenes y compensación ante fallos de persistencia.

[2026-12-02 19:09] [Security] Se endureció `.gitignore` para excluir archivos locales de variables de entorno y secretos (`.env`, `.env.*`, `application-local.*`, `*.log`) manteniendo permitido `.env.example`, y se inicializó el repositorio Git local en la rama `main` con commits atómicos por fase.

Motivo: prevenir la exposición accidental de credenciales en el historial de Git desde el inicio del proyecto y dejar el repositorio listo para enlazar con el remoto en GitHub.
