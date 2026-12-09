# APIs e integración — Vet San Marcos

Documento de referencia para el contrato vigente entre React y Spring Boot. Las rutas están versionadas bajo `/api/v1`; la especificación OpenAPI y Swagger UI se generan desde los controladores.

## Arquitectura y persistencia

```text
React + Axios -> Controller -> Service -> Repository/JPA -> MariaDB/MySQL
```

- **Frontend:** React 19, TypeScript y Vite. La URL base se configura con `VITE_API_URL`; por defecto es `http://localhost:8080/api/v1`.
- **Backend:** Java 17 y Spring Boot 3.5.0. Las entidades, controladores, servicios, repositorios y DTO se encuentran bajo `src/main/java/com/vetsanmarcos/`.
- **Base de datos:** MariaDB/MySQL de XAMPP, por defecto `localhost:3306/vetsanmarcos`. Flyway crea el esquema inicial desde `src/main/resources/db/migration/`; la conexión se configura en `src/main/resources/application.properties` y puede personalizarse con `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`.
- **Modelo principal:** `Usuario`, `Categoria`, `Producto`, `Boleta`, `DetalleBoleta` y `RefreshToken`. Las compras tienen detalles vinculados a productos y al usuario autenticado.

## Endpoints vigentes

Todas las respuestas usan JSON salvo respuestas `204 No Content`. Los permisos específicos están definidos en `SecurityConfig` y las anotaciones `@PreAuthorize` de cada controlador.

| Recurso | Métodos y rutas | Acceso |
|---|---|---|
| Salud | `GET /api/v1/health` | Público; responde `{"status":"ok"}` |
| Autenticación | `POST /api/v1/auth/login`, `POST /api/v1/auth/register`, `POST /api/v1/auth/refresh`, `POST /api/v1/auth/logout`; `GET /api/v1/auth/me` | Login, registro, refresh y logout son públicos a nivel de bearer; `/me` requiere JWT. Refresh/logout usan cookie HttpOnly |
| Productos | `GET/POST /api/v1/productos`, `GET/PUT/DELETE /api/v1/productos/{id}`, `PATCH /api/v1/productos/{id}/stock` | Lectura pública; escritura según rol |
| Categorías | `GET/POST /api/v1/categorias`, `GET/PUT/DELETE /api/v1/categorias/{id}` | Lectura pública; escritura según rol |
| Usuarios | `GET/PUT /api/v1/usuarios/me`, `GET/POST /api/v1/usuarios`, `GET/PUT/DELETE /api/v1/usuarios/{id}`, `PATCH /api/v1/usuarios/{id}/unlock` | JWT y permisos según operación/rol |
| Compras/boletas | `GET/POST /api/v1/compras`, `GET /api/v1/compras/mis`, `GET /api/v1/compras/{id}`, `PUT/PATCH /api/v1/compras/{id}/estado` | JWT; los clientes solo consultan sus propios registros; cambiar estado está restringido |
| Reportes | `GET /api/v1/reportes/dashboard` o `/resumen` | ADMIN |

Rutas de los controladores: `controller/AuthController.java`, `ProductoController.java`, `CategoriaController.java`, `UsuarioController.java`, `BoletaController.java` y `ReportesController.java`. Las rutas y respuestas exactas también se pueden consultar en Swagger.

## Flujo de catálogo y compra

1. `src/api/catalogo.ts` solicita los productos a `GET /productos`; Axios añade la URL base.
2. React presenta el catálogo. El carrito persiste en `localStorage` solamente identificadores y cantidades; no guarda precios ni reemplaza la base de datos.
3. En el checkout, `src/api/ordenes.ts` envía IDs y cantidades a `POST /compras`.
4. `BoletaController` valida la solicitud y delega en `BoletaService`.
5. El servicio obtiene precios y disponibilidad desde la base, calcula el total y registra la boleta y sus detalles. El precio enviado por el navegador no es fuente de verdad.
6. El historial consulta `GET /compras/mis`; el backend obtiene el usuario del JWT y limita los resultados a sus compras.

## Sesión y JWT

- `AuthController` entrega el **access token** en el JSON y establece el refresh token en una cookie `HttpOnly`.
- `src/api/cliente.ts` guarda el access token en `localStorage` con la clave `vetsanmarcos:accessToken`, lo envía como `Authorization: Bearer ...` y usa `withCredentials` para la cookie de renovación.
- Al recargar, `AuthContext` valida la sesión. Ante un access token expirado, Axios intenta una renovación; las solicitudes simultáneas comparten la misma petición. Si el refresh token expiró o fue revocado, se limpia la sesión.
- El refresh token se almacena como hash en `refresh_tokens` y se rota en `POST /api/v1/auth/refresh`. El logout elimina el token local y solicita revocación al backend.
- La vigencia se configura en `application.properties`: `app.jwt.expiration-ms` (access) y `app.jwt.refresh-expiration-ms` (refresh).

## Validación, seguridad y errores

- Los DTO reciben los datos de entrada y sus anotaciones Bean Validation se ejecutan con `@Valid`.
- `SecurityConfig.java` configura JWT, CORS y rutas públicas/protegidas. CORS permite credenciales para que el navegador envíe la cookie HttpOnly.
- `GlobalExceptionHandler.java` convierte errores de validación y negocio en respuestas HTTP; Axios los adapta a `ApiError` para mostrarlos en la interfaz.
- El backend valida roles y propiedad de los datos aunque el frontend también proteja rutas y oculte acciones.

## Swagger/OpenAPI

- Configuración general, título, descripción y autenticación Bearer: `src/main/java/com/vetsanmarcos/config/OpenApiConfig.java`.
- Descripciones de operaciones y recursos: anotaciones `@Tag`, `@Operation` y `@ApiResponse` en los controladores.
- Interfaz: `http://localhost:8080/swagger-ui.html`.
- Especificación JSON: `http://localhost:8080/v3/api-docs`.
- Para probar rutas privadas, inicia sesión, copia el access token y usa **Authorize** con `Bearer <accessToken>`.

## Verificación automatizada

Desde cada raíz de proyecto:

```powershell
# Backend
.\mvnw.cmd test

# Frontend
npm.cmd test
npm.cmd run build
```

La suite frontend ejecuta 7 pruebas Jasmine/Karma. La suite backend ejecuta 6 pruebas JUnit: 3 unitarias y 3 de integración con H2/Flyway, incluyendo login, alta de producto como ADMIN, rechazo para CLIENTE y health. Estas pruebas no sustituyen una comprobación manual de conexión a MariaDB/XAMPP: esa verificación requiere que el servicio de base de datos esté disponible y configurado.
