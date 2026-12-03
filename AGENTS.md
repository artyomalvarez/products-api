# Reglas del proyecto

- Stack: Java 21, Spring Boot 4.2, Maven, Hibernate/Spring Data JPA, JUnit 5 + Mockito, springdoc 3.x.
- Arquitectura hexagonal. Paquete base: `co.riwi.productos_api`
  - `domain` (`model`, `exception`, `port.in`, `port.out`): Java puro, SIN anotaciones ni imports de Spring, JPA ni Lombok.
  - `application.service`: implementa los puertos de entrada y depende solo de `domain`.
  - `infrastructure` (`adapter.in.rest`, `adapter.out.persistence`, `adapter.out.storage`, `config`).
- Dependencias siempre hacia adentro: `infrastructure -> application -> domain`. Nunca al revés.
- Entidad JPA separada del modelo de dominio, con mapper explícito.
- Reglas de negocio:
  - `name` obligatorio (no nulo ni vacío).
  - `price > 0` (`BigDecimal`).
  - `stock >= 0`.
  - Imagen permitida: JPG, PNG o WebP de máximo 5 MB, validada por magic bytes (no solo extensión/MIME).
  - Fechas de creación y actualización automáticas.
  - Imágenes NUNCA en la base de datos (solo la clave del blob).
- Secretos únicamente por variables de entorno. Nunca en el repositorio.
- Commits siguiendo Conventional Commits (`feat:`, `fix:`, `chore:`, `test:`, `docs:`).
- Trabajo por fases: al terminar cada fase ejecutar `./mvnw clean verify`, actualizar `CHANGELOG.md`, resumir qué se hizo y por qué, y esperar confirmación antes de continuar.
- Spring Boot 4: no usar snippets de Spring Boot 3 sin verificar (starters modulares, Jackson 3, etc.).
