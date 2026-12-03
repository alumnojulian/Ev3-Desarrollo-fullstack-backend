# 🎮 Level-Up Gamer — Backend (API REST)

API REST de la tienda online **Level-Up Gamer**, construida con **Spring Boot 3.5** para la Evaluación Parcial N° 3 de **DSY1104 – Desarrollo Fullstack II** (DUOC UC). Reemplaza el `localStorage` del frontend de la Evaluación 2 por una base de datos real, lógica de negocio en el servidor y autenticación con **JWT y roles**.

Frontend que la consume: repositorio **`level-up-gamer-frontend`** (React + Vite).

## Tecnologías

Java 21 · Spring Boot 3.5 (Web, Data JPA, Validation, Security) · Hibernate · MySQL 8 · H2 · JJWT 0.12 (HS256) · springdoc-openapi 2.8 (Swagger UI) · JUnit 5 + MockMvc.

## Cómo ejecutarlo

Requisitos: **JDK 21**. No necesitas instalar Maven: el proyecto trae el wrapper (`mvnw`).

### Opción A — rápida, sin instalar base de datos (H2 en memoria)

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2      # Windows: mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=h2
```

Los datos se cargan al iniciar y se pierden al apagar. Consola de la base: <http://localhost:8095/h2-console> (JDBC URL `jdbc:h2:mem:levelup`, usuario `sa`, sin clave).

### Opción B — MySQL (perfil por defecto)

1. Ten un MySQL 8 corriendo (MySQL Installer, XAMPP o Laragon).
2. Indica tus credenciales con variables de entorno (por defecto `root` sin clave en `localhost:3306`):

```powershell
# PowerShell
$env:DB_USER="root"; $env:DB_PASSWORD="tu_clave"
.\mvnw.cmd spring-boot:run
```

La base `levelup_gamer` y sus tablas se crean solas la primera vez (`createDatabaseIfNotExist=true` + `ddl-auto=update`). Los datos iniciales solo se cargan si las tablas están vacías.

### URLs

| Qué | URL |
| --- | --- |
| API | <http://localhost:8095/api/v1> |
| Swagger UI | <http://localhost:8095/swagger-ui.html> |
| OpenAPI (JSON) | <http://localhost:8095/v3/api-docs> |

> El puerto es **8095** (configurable con `PORT`) para no chocar con otros servicios que suelen usar el 8080.

### Variables de entorno

| Variable | Por defecto | Uso |
| --- | --- | --- |
| `PORT` | `8095` | Puerto HTTP |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `levelup_gamer` | Conexión MySQL |
| `DB_USER` / `DB_PASSWORD` | `root` / *(vacía)* | Credenciales MySQL |
| `JWT_SECRET` | clave de desarrollo | Clave HMAC en Base64 (≥ 32 bytes). **Cámbiala en producción** |
| `JWT_ACCESS_TTL` / `JWT_REFRESH_TTL` | `15m` / `7d` | Vida del access token y del refresh token |
| `COOKIE_SECURE` / `COOKIE_SAMESITE` | `false` / `Strict` | Cookie del refresh token (`true` con HTTPS) |
| `CORS_ORIGINS` | `http://localhost:5173,...` | Orígenes del frontend permitidos |

## Cuentas de demostración

| Rol | Correo | Contraseña |
| --- | --- | --- |
| Administrador | admin@duoc.cl | admin123 |
| Vendedor | vendedor@duoc.cl | vend123 |
| Cliente | cliente@gmail.com | cliente1 |
| Cliente Duoc (20 %) | alumno@duoc.cl | duoc1234 |

Las contraseñas se guardan con **BCrypt** (hash con sal), nunca en texto plano. Cupones: `LEVELUP10` (10 %) y `GAMER5000` ($5.000 desde $50.000).

## Arquitectura

```
controller  → recibe HTTP, valida el DTO (@Valid) y revisa el rol (@PreAuthorize)
service     → reglas de negocio y transacciones (@Transactional)
repository  → Spring Data JPA (consultas, JOIN FETCH, bloqueo de filas)
model       → entidades JPA = tablas de la base de datos
dto         → lo que entra y sale de la API (nunca se exponen entidades ni contraseñas)
security    → JWT, filtro, refresh tokens, intentos de login
exception   → errores en JSON con el código HTTP correcto
```

### Modelo de datos

`usuarios` · `categorias` · `productos` (N:1 categoría) · `producto_imagenes` (1:1 producto, bytes aparte para no cargar el catálogo) · `cupones` · `ordenes` (N:1 usuario) · `detalle_orden` (N:1 orden) · `refresh_tokens` (N:1 usuario) · `mensajes_contacto` · `suscripciones_newsletter`.

Las líneas de una orden guardan nombre y precio **del momento de la compra**: si después se edita o elimina el producto, el historial no cambia.

### Reglas de negocio en el servidor

- **Compra** (`POST /ordenes`, una transacción): bloquea las filas de los productos (`SELECT … FOR UPDATE`), valida stock, recalcula precios **desde la base de datos**, aplica el **mayor** descuento entre Duoc 20 % y el cupón (no acumulables), crea la orden `LUG-000N` y descuenta stock. Si algo falla, no se guarda nada.
- **Estados de la orden**: Pendiente → Pagada → Enviada → Entregada; Cancelada desde Pendiente o Pagada (devuelve el stock). Solo se eliminan órdenes cerradas.
- **Usuarios**: RUN (módulo 11) y correo únicos; solo dominios `@duoc.cl`, `@profesor.duoc.cl`, `@gmail.com`; registro +18; referido válido suma 100 puntos; no se puede eliminar la propia cuenta ni dejar el sistema sin Administrador.
- **Catálogo**: código único, precio ≥ 0, stock entero ≥ 0, imagen ≤ 300 KB, estado de stock (ok / crítico / agotado), no se elimina una categoría con productos.

## Endpoints (CRUD documentado en Swagger)

| Recurso | Método y ruta | Acceso |
| --- | --- | --- |
| Autenticación | `POST /auth/login` · `POST /auth/registro` · `POST /auth/refresh` · `POST /auth/logout` | Público |
| | `GET /auth/me` | Con sesión |
| Productos | `GET /productos` · `GET /productos/{codigo}` · `GET /productos/{codigo}/imagen` | Público |
| | `POST /productos` · `PUT /productos/{codigo}` · `DELETE /productos/{codigo}` | Administrador |
| Categorías | `GET /categorias` · `GET /categorias/{id}` | Público |
| | `POST` · `PUT /{id}` · `DELETE /{id}` | Administrador |
| Órdenes | `POST /ordenes` · `GET /ordenes/mias` · `GET /ordenes/{id}` (solo las propias) | Con sesión |
| | `GET /ordenes` · `PATCH /ordenes/{id}/estado` | Administrador y Vendedor |
| | `DELETE /ordenes/{id}` | Administrador |
| Usuarios | `GET` · `GET /{run}` · `POST` · `PUT /{run}` · `DELETE /{run}` | Administrador |
| Cupones | `GET /cupones/{codigo}` | Público |
| | `GET` · `POST` · `PUT /{codigo}` · `DELETE /{codigo}` | Administrador |
| Contacto | `POST /contacto` | Público |
| | `GET` · `PATCH /{id}/leido` · `DELETE /{id}` | Administrador |
| Newsletter | `POST /newsletter` | Público |
| | `GET` · `DELETE /{id}` | Administrador |
| Reportes | `GET /reportes/resumen` | Administrador y Vendedor |

Todas las rutas empiezan con `/api/v1`. Errores siempre en JSON: `{ status, mensaje, errores: { campo: mensaje } }` con 400, 401, 403, 404, 409, 422 o 429.

## Seguridad (JWT y roles)

1. **Login**: Spring Security valida la clave con BCrypt. Respuesta: `accessToken` (JWT HS256, 15 min, con `sub`, `rol`, `iss`, `exp`, `jti`) y el **refresh token en una cookie `HttpOnly; SameSite=Strict; Path=/api/v1/auth`** (7 días).
2. **Cada petición**: `JwtAuthenticationFilter` verifica firma, emisor y vencimiento, y vuelve a cargar al usuario (si se eliminó o cambió de rol, aplica de inmediato).
3. **Autorización en dos capas**: reglas por URL en `SecurityConfig` **y** `@PreAuthorize` en cada endpoint.
4. **Renovación con rotación**: `POST /auth/refresh` invalida el refresh token usado y entrega uno nuevo. Solo se guarda su **hash SHA-256**. Si un token ya usado se vuelve a presentar (posible robo), se cierran todas las sesiones de ese usuario.
5. **Fuerza bruta**: 5 intentos fallidos → el correo queda bloqueado 5 minutos (429).
6. Mensaje de login genérico ("Correo o contraseña incorrectos.") para no revelar qué correos existen. CORS solo para los orígenes del frontend.

## Pruebas

```bash
./mvnw test
```

37 pruebas (JUnit 5): integración con MockMvc sobre H2 (login, roles 401/403, refresh con rotación, reutilización de tokens, bloqueo por intentos, CRUD, compra con descuentos y stock, estados de órdenes, reglas de usuarios, Swagger) y unitarias de reglas puras (RUN, descuentos, estados).
