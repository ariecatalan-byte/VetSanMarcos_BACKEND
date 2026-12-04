# Guía técnica para la evaluación

Este documento explica dónde se encuentra cada parte solicitada en el proyecto
**VetSanMarcos Backend** y en el frontend conectado.

## 1. Las 3 capas principales y sus responsabilidades

| Capa | Responsabilidad | Ubicación principal |
|---|---|---|
| Presentación / Controladores | Reciben solicitudes HTTP, validan entrada básica con DTO y `@Valid`, autorizan métodos y producen respuestas HTTP. | `src/main/java/com/vetsanmarcos/controller/` |
| Servicio | Aplica reglas de negocio de boletas, pagos simulados, stock y transiciones de estado dentro de transacciones. | `src/main/java/com/vetsanmarcos/service/BoletaService.java` |
| Acceso a datos / Repositorios | Ejecutan consultas JPA sobre entidades y la base de datos. | `src/main/java/com/vetsanmarcos/repository/` |

### Explicación del flujo

Ejemplo de una compra:

`Frontend -> BoletaController -> BoletaService -> Repositories -> Entidades JPA -> Base de datos`

- El controlador valida la ruta, el token y el rol.
- El servicio comprueba stock, calcula el precio desde el producto guardado y persiste la boleta.
- Los repositorios realizan consultas JPA; las entidades representan las tablas.

Los CRUD de catálogo y usuarios aún usan sus repositorios directamente desde el controlador;
la lógica transaccional de compra sí está aislada en el servicio.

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
- Frontend: `C:\Users\ariel\OneDrive\Desktop\Nueva carpeta\VetSanMarcos\.env`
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
| Login y registro | `src/main/java/com/vetsanmarcos/controller/AuthController.java` | `/api/v1/auth`: POST login, refresh, register; GET me |
| Productos | `src/main/java/com/vetsanmarcos/controller/ProductoController.java` | `/api/v1/productos`: GET, POST, PUT, PATCH, DELETE |
| Categorías | `src/main/java/com/vetsanmarcos/controller/CategoriaController.java` | `/api/v1/categorias`: GET, POST, PUT, DELETE |
| Usuarios | `src/main/java/com/vetsanmarcos/controller/UsuarioController.java` | `/api/v1/usuarios`: GET, POST, PUT, DELETE, PATCH unlock |
| Boletas | `src/main/java/com/vetsanmarcos/controller/BoletaController.java` | `/api/v1/boletas`: GET, POST, PUT estado |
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

- `C:\Users\ariel\OneDrive\Desktop\Nueva carpeta\VetSanMarcos\src\api\cliente.ts`
- `src/api/mapeadores.ts` adapta los nombres y los roles del modelo Spring al dominio TypeScript.

## 7. Conexión entre frontend y backend

Ruta base del frontend:

- `C:\Users\ariel\OneDrive\Desktop\Nueva carpeta\VetSanMarcos\src\config.ts`
- Valor por defecto: `http://localhost:8080/api/v1`
- Variable configurada en:
  `C:\Users\ariel\OneDrive\Desktop\Nueva carpeta\VetSanMarcos\.env`

Todas las llamadas HTTP pasan por:

- `C:\Users\ariel\OneDrive\Desktop\Nueva carpeta\VetSanMarcos\src\api\cliente.ts`
- Allí se agrega el encabezado `Authorization: Bearer <accessToken>`.

Módulos de rutas del frontend:

- `src/api/auth.ts`: autenticación.
- `src/api/catalogo.ts`: productos y categorías.
- `src/api/ordenes.ts`: supuestas órdenes/reportes.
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
- `src/api/ordenes.ts`: traduce el checkout a `/boletas`, adapta historial y reportes.
- `src/api/mapeadores.ts`: centraliza las conversiones de modelos.

## 10. Conexión a base de datos

Perfil H2 persistente activo por defecto:

- `spring.profiles.active=h2`
- Configuración en `src/main/resources/application-h2.properties`.
- URL de archivo: `jdbc:h2:file:./data/vetsanmarcos`.
- Los datos y la clave JWT local quedan en `data/`, excluida de Git por `.gitignore`.
- Consola: `http://localhost:8080/h2-console`.

Perfil MySQL:

- Configuración en `src/main/resources/application-mysql.properties`.
- Configura `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` y `JWT_SECRET` en variables de entorno.
- Activación en PowerShell: `mvn '-Dspring-boot.run.profiles=mysql' spring-boot:run`.

## 11. Verificación y pendientes de entorno

- Backend: `mvn clean test` compila y ejecuta 3 pruebas del cálculo de precios, stock y pagos rechazados.
- Frontend: `npm.cmd run build` valida TypeScript y genera el bundle de producción.
- Pruebas HTTP locales: Swagger respondió 200; login y `/auth/me` funcionaron; se probaron dos rotaciones seguidas del refresh token, logout (204), JWT inválido (401) y refresh revocado (401).
- El backend permanece ejecutándose localmente en `http://localhost:8080` con H2 persistente.
- El perfil MySQL está configurado, pero requiere credenciales válidas del equipo/servidor; no se guardan en el repositorio.
- Falta revisar visualmente el diseño responsive en los tamaños/dispositivos de la evaluación.
- La publicación/visibilidad de los repositorios GitHub debe confirmarse al preparar la entrega.
