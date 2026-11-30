# Evidencias de la rúbrica IE3 — Vet San Marcos

Este documento relaciona los indicadores de evaluación con la implementación y las evidencias del proyecto. La solución está compuesta por el frontend React y este backend Spring Boot, conectados mediante `/api/v1`.

## IE3.1.1 — Backend, base de datos y modelos (8%)

El backend usa Java 17 y Spring Boot 3.2. JPA/Hibernate conecta con MySQL; `application.properties` configura la URL, el usuario, el driver y `spring.jpa.hibernate.ddl-auto=update`. El esquema representa el negocio mediante `Usuario`, `Categoria`, `Producto`, `Orden`, `DetalleOrden` y `RefreshToken`, con claves y relaciones JPA. La lógica de compra reside en `OrdenService`: obtiene los precios desde la base, valida disponibilidad, calcula el total y registra la orden y sus detalles dentro de una transacción. Las filas de productos se bloquean al validar y actualizar el stock.

**Evidencia:** `src/main/resources/application.properties`, `src/main/java/com/vetsanmarcos/entity/`, `src/main/java/com/vetsanmarcos/service/OrdenService.java`.

## IE3.1.2 — Descripción del backend y el modelo (12%)

La aplicación separa responsabilidades en entidades, repositorios, servicios, controladores, DTO y manejo de excepciones. El usuario autenticado se relaciona con sus órdenes; cada orden tiene sus detalles, y cada detalle referencia un producto. Los datos de prueba iniciales se cargan solo cuando la tabla de usuarios está vacía (`DataLoader`), por lo que un reinicio no vuelve a sembrar ni reemplaza operaciones existentes.

**Evidencia:** estructura `src/main/java/com/vetsanmarcos/`; modelo documentado en `docs/ERS.md`; persistencia probada tras reiniciar en `docs/PRUEBAS_INTEGRACION.md`.

## IE3.2.1 — API REST y Swagger (8%)

Los controladores exponen operaciones JSON para autenticación, productos, categorías, usuarios, órdenes y reportes. Hay operaciones GET, POST, PUT, PATCH y DELETE según el recurso y sus reglas de negocio. Se aplican códigos HTTP como 200, 201, 204, 400, 401, 403, 404, 409 y 423. La especificación OpenAPI está disponible en `/v3/api-docs` y Swagger UI en `http://localhost:8080/swagger-ui.html`.

**Evidencia:** controladores en `src/main/java/com/vetsanmarcos/controller/`; prueba `swaggerPublicaLosEndpointsRest` en `ApiIntegrationTest`.

## IE3.2.3 — Explicación de CRUD y documentación (12%)

Spring MVC enlaza cada ruta y método HTTP con su controlador; los controladores delegan reglas y persistencia a servicios y repositorios Spring Data JPA. DTO con Bean Validation valida solicitudes antes de ejecutar la lógica. Las anotaciones OpenAPI describen las operaciones para explorarlas y probarlas en Swagger. Las pruebas de integración cubren el CRUD de productos, categorías y usuarios, además de reglas como desactivar registros con historial asociado.

**Evidencia:** `docs/DOCUMENTACION_APIS.md`, `docs/DOCUMENTACION_APIS_TABLA.md`, `docs/PRUEBAS_INTEGRACION.md`.

## IE3.2.2 — Integración frontend-backend (6%)

React usa Axios (`VetSanMarcos/src/api/cliente.ts`) con `VITE_API_URL` como dirección configurable. El catálogo y las operaciones administrativas se solicitan al backend; el cliente HTTP adjunta el token a rutas protegidas y envía credenciales para la cookie HttpOnly. Spring Security habilita CORS para los orígenes locales del frontend. En la prueba local, el catálogo respondió HTTP 200 desde el origen `http://localhost:5173`, y login/logout completaron el flujo con cookie.

**Evidencia:** `VetSanMarcos/src/config.ts`, `VetSanMarcos/src/api/`, `src/main/java/com/vetsanmarcos/config/SecurityConfig.java`.

## IE3.2.4 — Justificación del flujo de datos (10%)

El navegador usa la API como fuente de verdad para catálogo, usuarios y compras, evitando duplicar persistencia de negocio en el cliente. Para confirmar una compra envía identificadores y cantidades; el backend vuelve a calcular precios y total desde MySQL, valida el stock y asocia la orden al usuario obtenido del JWT. La respuesta se usa para mostrar el detalle de compra y el historial se vuelve a consultar al backend. Así se centralizan reglas de negocio, inventario y autorización.

**Evidencia:** `OrdenService.crear`, `OrdenController`, `VetSanMarcos/src/api/ordenes.ts`, prueba de compra e historial en `ApiIntegrationTest`.

## IE3.3.1 — Autenticación, roles y JWT (6%)

Spring Security autentica las credenciales contra usuarios persistidos; BCrypt se usa para contraseñas y JWT firmado identifica al usuario. Los roles ADMIN, VENDEDOR y CLIENTE se verifican en endpoints mediante `@PreAuthorize`, además de los filtros de seguridad. Las compras y el historial toman el usuario del contexto autenticado, no de un identificador confiado al navegador.

**Evidencia:** `SecurityConfig.java`, `JwtService.java`, `AuthService.java`, anotaciones de los controladores y pruebas de roles/401/403 en `ApiIntegrationTest`.

## IE3.3.4 — Descripción de autenticación segura (10%)

El access token tiene vigencia limitada. El refresh token aleatorio se guarda como hash en la base de datos, viaja en cookie HttpOnly y se rota al renovar la sesión. El backend invalida tokens revocados y expone login, renovación y logout. Las contraseñas se almacenan con BCrypt. Los secretos de ejecución se leen desde `.env`, que está ignorado por Git; no se deben incluir en el repositorio.

**Evidencia:** `AuthService.java`, `AuthController.java`, `RefreshToken.java`, `docs/PRUEBAS_INTEGRACION.md`.

## IE3.3.2 — Sesión segura en frontend (6%)

`AuthContext` mantiene el estado del usuario y el access token en memoria. Al cargar la aplicación intenta restaurar la sesión mediante la cookie HttpOnly y `POST /auth/refresh`; Axios envía credenciales y comparte una renovación simultánea. Al cerrar sesión, llama al backend para revocar el refresh token y limpia el estado local.

**Evidencia:** `VetSanMarcos/src/context/AuthContext.tsx`, `VetSanMarcos/src/api/cliente.ts`, `VetSanMarcos/src/api/auth.ts`.

## IE3.3.5 — Explicación de gestión de sesiones (8%)

El access token no se guarda en LocalStorage. La cookie HttpOnly no es accesible desde JavaScript; al recargar, el frontend pide un access token nuevo al backend. Si el refresh falla o el usuario cierra sesión, se limpia la autenticación. La cookie requiere usar el mismo host local (`localhost`) para frontend y API durante el desarrollo.

**Evidencia:** restauración en `AuthContext`, cookie en `AuthController`, pruebas `refreshRotaElTokenYElAnteriorQuedaInvalido` y `logoutRevocaElRefreshToken`.

## IE3.3.3 — Restricciones de acceso frontend (6%)

Las rutas protegidas verifican sesión y rol antes de mostrar vistas privadas. Menús, botones y acciones se presentan según los permisos del usuario. Esto complementa, pero no sustituye, las comprobaciones del backend: los controladores y métodos de servicio restringen de nuevo los recursos. Se prueban accesos sin token, con token y con diferentes roles.

**Evidencia:** `VetSanMarcos/src/components/`, `VetSanMarcos/src/utils/permisos.ts`, `SecurityConfig.java`, `@PreAuthorize` y `ApiIntegrationTest`.

## IE3.3.6 — Explicación de restricciones por permisos (6%)

Las restricciones de interfaz mejoran la navegación y evitan ofrecer acciones que el rol no puede realizar. La seguridad efectiva se aplica en el backend para que escribir directamente una URL o llamar la API fuera de la interfaz tampoco permita saltarse permisos. Por ejemplo, solo ADMIN puede gestionar usuarios y consultar reportes globales; un cliente solo puede consultar su propio historial.

**Evidencia:** `VetSanMarcos/src/components/layout/RutaProtegida.tsx`, `VetSanMarcos/src/utils/permisos.ts`, `UsuarioController.java`, `ReporteController.java`, `OrdenService.obtener`.

## Repositorios

- Frontend: <https://github.com/ariecatalan-byte/VetSanMarcos>
- Backend: <https://github.com/ariecatalan-byte/VetSanMarcos_BACKEND>

## Presentación sugerida

1. Abrir la tienda y mostrar el catálogo obtenido desde la API.
2. Iniciar sesión con una cuenta de demostración y mostrar el rol/permisos.
3. Crear una compra, abrir su boleta y consultar el historial del cliente.
4. Mostrar en Swagger un endpoint, su JSON y sus códigos de respuesta.
5. Iniciar como ADMIN, gestionar un recurso y abrir los reportes.
6. Mostrar en MySQL `ordenes`, `detalle_orden` y el cambio de stock.
7. Reiniciar el backend y volver a consultar el historial para demostrar persistencia.

Las cuentas de demostración están documentadas en los README. En una exposición, no revelar secretos ni usar credenciales reales.
