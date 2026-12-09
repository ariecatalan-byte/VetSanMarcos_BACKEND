# Guía técnica para la evaluación

Este documento explica dónde se encuentra cada parte solicitada en el proyecto
**VetSanMarcos Backend** y en el frontend conectado.

## 1. Las 3 capas principales y sus responsabilidades

| Capa | Responsabilidad | Ubicación principal |
|---|---|---|
| Presentación / Controladores | Reciben solicitudes HTTP, validan entrada básica con DTO y `@Valid`, autorizan métodos y producen respuestas HTTP. | `src/main/java/com/vetsanmarcos/controller/` |
| Servicio | Aplica reglas de negocio de productos, pagos simulados, stock y transiciones de estado dentro de transacciones. | `src/main/java/com/vetsanmarcos/service/` |
| Acceso a datos / Repositorios | Ejecutan consultas JPA sobre entidades y la base de datos. | `src/main/java/com/vetsanmarcos/repository/` |

### Explicación del flujo

Ejemplo de una compra:

`Frontend -> BoletaController -> BoletaService -> Repositories -> Entidades JPA -> Base de datos`

- El controlador valida la ruta, el token y el rol.
- El servicio comprueba stock, calcula el precio desde el producto guardado y persiste la boleta.
- Los repositorios realizan consultas JPA; las entidades representan las tablas.

Productos y compras delegan la lógica al servicio; algunos CRUD de categorías y usuarios
todavía interactúan con sus repositorios directamente desde el controlador.

Archivos relacionados:

- Controladores: `src/main/java/com/vetsanmarcos/controller/`
- Entidades JPA: `src/main/java/com/vetsanmarcos/entity/`
- Repositorios JPA: `src/main/java/com/vetsanmarcos/repository/`
- JWT y usuario: `src/main/java/com/vetsanmarcos/security/`

## 2. Cambiar el puerto del backend

El puerto está en:

- `src/main/resources/application.properties`
- Propiedad: `server.port=8080`

Para cambiarlo, por ejemplo a `9090`:

```properties
server.port=9090
```

Después hay que cambiar también la URL del frontend:

- Backend actual: `http://localhost:8080`
- Frontend: `VetSanMarcos/.env`
- Variable: `VITE_API_URL=http://localhost:8080/api/v1`

Configuración alternativa: `src/main/resources/application-mysql.properties`.

## 3. Cambiar nombres de endpoints

Cada endpoint se compone de:

```text
@RequestMapping(base) + @GetMapping/@PostMapping/@PutMapping/@PatchMapping/@DeleteMapping(ruta)
```

Ejemplos principales:

| Área | Archivo | Base y métodos |
|---|---|---|
| Salud de API | `src/main/java/com/vetsanmarcos/controller/HealthController.java` | `GET /api/v1/health`, público; responde `{"status":"ok"}` |
| Login y registro | `src/main/java/com/vetsanmarcos/controller/AuthController.java` | `/api/v1/auth`: POST login, refresh, register; GET me |
| Productos | `src/main/java/com/vetsanmarcos/controller/ProductoController.java` | `/api/v1/productos`: GET, POST, PUT, PATCH, DELETE |
| Categorías | `src/main/java/com/vetsanmarcos/controller/CategoriaController.java` | `/api/v1/categorias`: GET, POST, PUT, DELETE |
| Usuarios | `src/main/java/com/vetsanmarcos/controller/UsuarioController.java` | `/api/v1/usuarios`: GET, POST, PUT, DELETE, PATCH unlock |
| Compras | `src/main/java/com/vetsanmarcos/controller/BoletaController.java` | `/api/v1/compras`: GET, POST, PATCH estado |
| Reportes | `src/main/java/com/vetsanmarcos/controller/ReportesController.java` | `/api/v1/reportes/dashboard` y `/resumen` |

Para renombrar un recurso hay que modificar el `@RequestMapping`. Si se cambia
una ruta más específica, se modifica su `@GetMapping`, `@PostMapping`, etc., y
también todas las llamadas correspondientes del frontend.

## 4. Métodos HTTP permitidos

CORS se configura en:

- `src/main/java/com/vetsanmarcos/config/SecurityConfig.java`
- Orígenes permitidos: `http://localhost:5173`, `http://localhost:3000`,
  `http://127.0.0.1:5173`
- Métodos permitidos: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`
- Cabeceras permitidas: todas
- Credenciales permitidas: sí

Spring Security permite además:

- `/api/v1/auth/**` sin autenticación.
- Swagger y consola H2 sin autenticación.
- GET público de productos y categorías.
- Cualquier otra ruta requiere autenticación JWT.

## 5. Expiración de los tokens

Configuración:

- `src/main/resources/application.properties`
- `app.jwt.expiration-ms=3600000`: access token = 3.600.000 ms = 1 hora.
- `app.jwt.refresh-expiration-ms=604800000`: refresh token = 604.800.000 ms = 7 días.

Generación y validación:

- `src/main/java/com/vetsanmarcos/security/JwtService.java`
- Access token: `generateToken(...)`.
- Refresh token: `generateRefreshToken(...)`.
- Expiración: `isTokenExpired(...)`.
- Verificación y lectura: `extractAllClaims(...)`.
- Cada JWT recibe un `jti` único para evitar que renovaciones simultáneas generen el mismo token.

El endpoint de renovación está en:

- `POST /api/v1/auth/refresh`
- Implementado en `AuthController.java`.
- El refresh token viaja en una cookie `HttpOnly`, se guarda hasheado en `refresh_tokens`,
  se rota al renovar y se revoca al cerrar sesión.
- `POST /api/v1/auth/logout` cierra la sesión.

## 6. Protección de rutas y errores

### Protección

- Filtro JWT: `src/main/java/com/vetsanmarcos/security/JwtAuthenticationFilter.java`.
- Configuración general: `src/main/java/com/vetsanmarcos/config/SecurityConfig.java`.
- Roles: `@PreAuthorize(...)` en los controladores.
- Productos: crear, actualizar y eliminar solo ADMIN; stock ADMIN o VENDEDOR.
- Categorías: crear, actualizar y eliminar solo ADMIN.
- Usuarios: gestión administrativa; vendedores solo pueden crear clientes. El usuario autenticado
  puede consultar y actualizar exclusivamente su propio perfil.
- Boletas: acceso por usuario autenticado; cambiar estado solo ADMIN.
- Reportes: solo ADMIN.

### Manejo de errores

Centralizado en:

- `src/main/java/com/vetsanmarcos/exception/GlobalExceptionHandler.java`

Respuestas principales:

- `400 Bad Request`: validación o error de ejecución.
- `401 Unauthorized`: credenciales o refresh token inválido.
- `403 Forbidden`: usuario autenticado sin permisos.
- `404`: recurso no encontrado en varios controladores.

El frontend convierte errores HTTP y errores de red en `ApiError` en:

- En el repositorio frontend: `VetSanMarcos/src/api/cliente.ts`
- `src/api/mapeadores.ts` adapta los nombres y los roles del modelo Spring al dominio TypeScript.

## 7. Conexión entre frontend y backend

Ruta base del frontend:

- `VetSanMarcos/src/config.ts`
- Valor por defecto: `http://localhost:8080/api/v1`
- Variable configurada en:
  `VetSanMarcos/.env`

Todas las llamadas HTTP pasan por:

- `VetSanMarcos/src/api/cliente.ts`
- Allí se agrega el encabezado `Authorization: Bearer <accessToken>`.

Módulos de rutas del frontend:

- `src/api/auth.ts`: autenticación.
- `src/api/catalogo.ts`: productos y categorías.
- `src/api/ordenes.ts`: adapta órdenes del frontend a boletas del backend y consume reportes.
- `src/pages/tienda/Checkout.tsx`: envío de la compra.

## 8. Precio de 0 y cálculo seguro

El backend impide crear o actualizar un producto con precio cero o negativo:

- `src/main/java/com/vetsanmarcos/dto/ProductoRequest.java`
- `@Positive`: el precio debe ser mayor que cero.
- `@PositiveOrZero`: el stock puede ser cero, pero no negativo.

La compra no recibe el precio desde el frontend. La boleta obtiene el precio
directamente de la base de datos:

- `src/main/java/com/vetsanmarcos/controller/BoletaController.java`
- `src/main/java/com/vetsanmarcos/service/BoletaService.java`.
- El cliente manda identificador y cantidad; el servidor lee el precio actual de la base de datos.
- Se aplica el descuento almacenado.
- El total se recalcula sumando `precioUnitario * cantidad`.
- Se valida el stock bajo bloqueo transaccional y solo se descuenta si el pago simulado se aprueba.

Por lo tanto, modificar el precio en el navegador no debería modificar la boleta,
porque el servidor consulta el producto real y no confía en el precio enviado.

## 9. Integración de contratos frontend-backend

Los módulos del frontend adaptan los contratos para consumir el backend:

- `src/api/auth.ts`: traduce `correo` a `email` y roles `ADMIN/CLIENTE` a roles del frontend.
- `src/api/catalogo.ts`: adapta la página Spring `content`, categoría e imagen/precio.
- `src/api/usuarios.ts`: adapta correo, roles, perfil y ruta de desbloqueo.
- `src/api/ordenes.ts`: traduce el checkout a `/compras`, adapta historial y reportes.
- `src/api/mapeadores.ts`: centraliza las conversiones de modelos.

## 10. Conexión a base de datos

MariaDB/MySQL con XAMPP:

- Spring Boot 3.5.0 y Java 17 están configurados en `pom.xml`.
- `src/main/resources/application.properties` usa el driver MariaDB y por defecto conecta a `localhost:3306/vetsanmarcos`, usuario `root` y contraseña vacía.
- Flyway aplica `src/main/resources/db/migration/V1__crear_esquema_inicial.sql`; en bases existentes la migración es idempotente y se conserva `ddl-auto=update` para evitar cambios destructivos.
- `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` permiten personalizar la conexión sin modificar el código.
- `src/main/resources/application-mysql.properties` permite activar la configuración alternativa con `mvn '-Dspring-boot.run.profiles=mysql' spring-boot:run`.

H2 persistente sigue disponible para pruebas:

- Configuración en `src/main/resources/application-h2.properties`.
- Activación: `mvn '-Dspring-boot.run.profiles=h2' spring-boot:run`.
- URL de archivo: `jdbc:h2:file:./data/vetsanmarcos`.

## 11. Verificación y pendientes de entorno

- Backend: `.\mvnw.cmd test` ejecuta 6 pruebas: 3 unitarias de compras y 3 de integración con H2/Flyway. Una comprueba que ADMIN crea productos (201), CLIENTE recibe 403 y la API de salud es pública.
- Frontend: `npm.cmd run build` valida TypeScript y genera el bundle de producción.
- Pruebas HTTP locales: Swagger respondió 200; login y `/auth/me` funcionaron; se probaron dos rotaciones seguidas del refresh token, logout (204), JWT inválido (401) y refresh revocado (401).
- El backend permanece ejecutándose localmente en `http://localhost:8080` con H2 persistente.
- El perfil MySQL está configurado, pero requiere credenciales válidas del equipo/servidor; no se guardan en el repositorio.
- Falta revisar visualmente el diseño responsive en los tamaños/dispositivos de la evaluación.
- La publicación/visibilidad de los repositorios GitHub debe confirmarse al preparar la entrega.

## 12. Preguntas Fullstack 2 — respuestas rápidas

### ¿Qué hacen Controller, Service y Repository? ¿Para qué sirve un DTO?

- **Controller:** recibe la petición HTTP, obtiene parámetros/cuerpo, aplica validaciones y permisos, y devuelve una respuesta con su código HTTP. Ejemplo: `controller/ProductoController.java`.
- **Service:** concentra las reglas del negocio y coordina operaciones que involucran varios datos. Ejemplo: `service/BoletaService.java` valida el stock, calcula subtotales y crea la compra en una transacción.
- **Repository:** consulta y persiste entidades en la base de datos mediante Spring Data JPA. Ejemplo: `repository/ProductoRepository.java`.
- **DTO (Data Transfer Object):** objeto que define los datos que la API acepta o entrega, separado de la entidad persistida. Por ejemplo, `dto/ProductoRequest.java` recibe los campos para crear o actualizar un producto y sus anotaciones validan nombre, precio y stock. `dto/ItemBoletaRequest.java` solo acepta identificador de producto y cantidad para una compra.

Flujo típico: `Frontend -> Controller -> Service -> Repository -> Base de datos`. Productos usan `ProductoService` y las compras `BoletaService`.

### ¿Dónde está configurado Swagger? ¿Dónde aparece el texto?

- Configuración general, título, versión, descripción y esquema de autenticación JWT: `src/main/java/com/vetsanmarcos/config/OpenApiConfig.java`.
- El texto específico de las operaciones está en los controladores, en anotaciones como `@Tag`, `@Operation`, `@ApiResponse` y `@ApiResponses`. Por ejemplo, `ProductoController.java` describe el listado público y el CRUD.
- URL de la documentación: `http://localhost:8080/swagger-ui.html`; el JSON OpenAPI está en `http://localhost:8080/v3/api-docs`.

### ¿Cómo cambio el puerto para que el frontend cargue el catálogo?

El puerto del backend está en `src/main/resources/application.properties`, con `server.port=8080`. Cambia ese valor, por ejemplo a `9090`, y configura la URL base del frontend en `VetSanMarcos/src/config.ts` o mediante `VITE_API_URL`:

```text
http://localhost:9090/api/v1
```

También agrega el origen del frontend en `SecurityConfig.java` (`setAllowedOrigins`) si el frontend corre en un origen distinto. Cambiar el puerto no cambia la ruta del catálogo: la API usa `/api/v1/productos`. El frontend y el backend deben estar ejecutándose a la vez; CORS permite que se comuniquen, pero no inicia ninguno de los dos.

### ¿Dónde están los endpoints de productos? ¿Cómo cambio una URL?

Están en `src/main/java/com/vetsanmarcos/controller/ProductoController.java`. La ruta base se define con `@RequestMapping("/api/v1/productos")`; las rutas y métodos se completan con anotaciones:

| Operación | Endpoint | Acceso |
|---|---|---|
| Listar y filtrar | `GET /api/v1/productos?categoriaId=1&busqueda=perro&precioMax=50000&page=0&size=12` | Público |
| Ver detalle | `GET /api/v1/productos/{id}` | Público |
| Crear | `POST /api/v1/productos` | ADMIN |
| Reemplazar/actualizar | `PUT /api/v1/productos/{id}` | ADMIN |
| Actualizar stock | `PATCH /api/v1/productos/{id}/stock` | ADMIN o VENDEDOR |
| Desactivar | `DELETE /api/v1/productos/{id}` | ADMIN |

Para cambiar la URL, modifica el `@RequestMapping` (base) o la anotación del método (`@GetMapping`, `@PostMapping`, etc.). Luego actualiza la llamada equivalente del frontend en `VetSanMarcos/src/api/catalogo.ts`; sus peticiones usan la URL base definida en `src/config.ts`.

### ¿Dónde se definen los roles?

Los valores están en `src/main/java/com/vetsanmarcos/entity/Rol.java`: `CLIENTE`, `VENDEDOR` y `ADMIN` (Administrador). Las restricciones se aplican con `@PreAuthorize` en los controladores y con reglas generales en `config/SecurityConfig.java`. Las contraseñas se codifican con BCrypt; el rol del usuario se guarda en la base de datos.

### ¿Dónde cambio la expiración y dónde se guarda el token?

- Duraciones: `src/main/resources/application.properties`. `app.jwt.expiration-ms=3600000` equivale a una hora para el access token; `app.jwt.refresh-expiration-ms=604800000` equivale a siete días para el refresh token.
- Generación y validación: `security/JwtService.java`; creación, rotación y cierre de sesión: `controller/AuthController.java`.
- En el frontend, el **access token** se guarda en `localStorage` con la clave `vetsanmarcos:accessToken` (`VetSanMarcos/src/api/cliente.ts`). El **refresh token** se envía en una cookie `HttpOnly` y su hash se guarda en la tabla de refresh tokens. Al recargar se valida el access token y, si expiró, se intenta renovar con la cookie; al cerrar sesión se elimina el token local y se revoca el refresh token.

### ¿Dónde se protegen las rutas y se manejan los errores?

- Backend: `config/SecurityConfig.java` define las rutas públicas/privadas y conecta el filtro; `security/JwtAuthenticationFilter.java` valida el JWT de las solicitudes; `@PreAuthorize` limita acciones por rol. La autorización del backend se aplica aunque alguien escriba directamente una URL o modifique la interfaz.
- Frontend: `VetSanMarcos/src/App.tsx` declara las rutas y `components/layout/RutaProtegida.tsx` restringe las vistas según sesión y rol. `src/api/cliente.ts` centraliza las llamadas, el JWT y los errores HTTP/de red.
- Respuestas de error del backend: `exception/GlobalExceptionHandler.java` convierte errores de validación en `400`, credenciales inválidas en `401` y falta de permisos en `403`; algunos controladores responden además `404` cuando un recurso no existe.

### ¿Qué ocurre si el precio que se envía es 0? ¿Cómo hacer que todos los productos tengan el mismo precio?

Para crear o actualizar un producto, el backend exige un precio mayor que cero: `dto/ProductoRequest.java` usa `@NotNull` y `@Positive`, y `ProductoController` recibe el DTO con `@Valid`. Un precio `0` se rechaza con `400 Bad Request`; no se debe quitar esa validación para una compra normal.

En el checkout, el frontend **no envía el precio**: `VetSanMarcos/src/api/ordenes.ts` manda el identificador y la cantidad. `service/BoletaService.java` consulta el precio guardado del producto, aplica el descuento y calcula el total en el servidor. Así el cliente no puede cambiar el precio de la compra manipulando la petición.

Si la demostración requiere que todos los productos tengan el mismo precio, se deben actualizar sus registros con ese mismo valor positivo usando la pantalla administrativa o `PUT /api/v1/productos/{id}` con un usuario ADMIN. El precio que se guarda se asigna en el método `mapear` de `ProductoController.java`; `DataLoader.java` solo crea datos iniciales cuando la base está vacía, no cambia los precios de productos ya existentes. Esta guía describe cómo hacerlo, pero no modifica los precios ni los datos actuales de la base.
