# Pruebas de integración del backend

> **Versión actual:** La suite vigente ejecutada contiene 3 pruebas unitarias de `BoletaService`. No existe actualmente `ApiIntegrationTest.java`, por lo que no deben citarse 21 pruebas HTTP automatizadas como aprobadas sin ejecutar esa clase. Las comprobaciones HTTP y visuales verificadas se resumen abajo.

Ejecutar desde la raíz del backend con `.\mvnw.cmd test` en Windows (`./mvnw test` en macOS/Linux).

## Escenarios de integración propuestos (pendientes de automatización)

La tabla siguiente es una lista de escenarios esperados, no el inventario de métodos presentes en la suite actual. La suite automatizada vigente contiene solo las 3 pruebas unitarias de `BoletaService` indicadas abajo.

| # | Escenario | Verifica |
|---|---|---|
| 1 | `catalogoEsPublicoYDevuelveJson` | Catálogo y categorías públicos; recurso inexistente → 404 |
| 2 | `loginCorrectoEntregaAccessTokenYCookieHttpOnly` | Access token en JSON, refresh token ausente del JSON y cookie HttpOnly/SameSite/Path |
| 3 | `loginConCredencialesIncorrectasDa401` | Credenciales erróneas o usuario inexistente → 401 |
| 4 | `cuentaSeBloqueaTrasTresIntentosFallidos` | Bloqueo después de intentos fallidos |
| 5 | `registroPublicoSiempreCreaCliente` | El registro público fuerza rol cliente y rechaza correo duplicado |
| 6 | `registroValidaDominioEdadYPassword` | Validaciones de dominio, edad y contraseña |
| 7 | `endpointProtegidoSinTokenOTokenInvalidoDa401` | Endpoint protegido rechaza ausencia de token o token inválido |
| 8 | `meDevuelveElUsuarioDelToken` | `/auth/me` devuelve al usuario autenticado |
| 9 | `refreshRotaElTokenYElAnteriorQuedaInvalido` | Renovación por cookie, rotación y revocación por reutilización |
| 10 | `logoutRevocaElRefreshToken` | Logout revoca el token y expira la cookie |
| 11 | `refreshSinCookieDa401` | Renovación sin cookie → 401 |
| 12 | `soloAdminListaUsuarios` | Acceso al listado según rol |
| 13 | `vendedorSoloModificaStockYSoloCreaClientes` | Permisos de vendedor y restricción para crear roles privilegiados |
| 14 | `crudDeProductosYCategoriasComoAdmin` | Operaciones de productos y categorías y validaciones |
| 15 | `adminGestionaUsuariosYDesactivaQuienesTienenCompras` | CRUD de usuarios y desactivación para conservar compras |
| 16 | `datosInvalidosDan400ConDetallePorCampo` | Validación de entrada con errores por campo |
| 17 | `compraSeRegistraDescuentaStockYApareceSoloEnElHistorialDeSuDueno` | Compra, stock, historial propio y aislamiento de órdenes |
| 18 | `stockInsuficienteYPagoRechazado` | Rechazo de compra sin alterar stock |
| 19 | `adminCambiaEstadoYCancelarDevuelveStock` | Permisos, cambios de estado y devolución de stock |
| 20 | `reportesSoloAdminConDatosReales` | Permisos y cálculos de reportes |
| 21 | `swaggerPublicaLosEndpointsRest` | Especificación OpenAPI disponible y rutas documentadas |

## Resultado de la última ejecución

`.\mvnw.cmd test` — **3 pruebas ejecutadas, 0 fallos, 0 errores, 0 omitidas.**

Archivo: `target/surefire-reports/com.vetsanmarcos.service.BoletaServiceTest.txt`.

Las pruebas unitarias no demuestran por sí solas seguridad HTTP, JWT, CORS, Swagger ni persistencia MySQL. Esas verificaciones deben realizarse mediante integración HTTP/manual.

## Comprobaciones HTTP registradas manualmente

- Catálogo público: **200**, 12 productos desde MySQL.
- Login admin, vendedor y cliente: **200**.
- Login incorrecto: **401**.
- `/auth/me` sin token: **401**.
- Cliente creando producto: **403**.
- Vendedor modificando stock: **200**.
- CRUD temporal de producto como admin: creación, edición, PATCH de stock y desactivación completados.
- Compra aprobada: stock 45 → 44, boleta 1 `PAGADA`, historial mostró 1 operación.
- Cancelación: stock 44 → 45 y estado `CANCELADA`.
- Recarga frontend: sesión administrativa restaurada en `/admin`.

## Verificación de persistencia en MySQL

**Resultado registrado el 30 de noviembre de 2026:** se inició una instancia aislada del backend en el puerto `8081`, conectada a un esquema temporal de MySQL (`vsm_persistence_check`) para no modificar la base de datos de uso diario. En esa versión se comprobó el historial con `/api/v1/ordenes/mis`; la ruta vigente es `GET /api/v1/compras/mis` y las tablas actuales son `boletas` y `detalle_boleta`. La prueba histórica registró la orden 16, con un detalle y total de `$4.200`, y eliminó el esquema temporal al finalizar.

Esto demuestra persistencia entre reinicios en MySQL. Las pruebas automatizadas anteriores continúan usando H2 en memoria; la prueba en MySQL fue manual y aislada.

Para repetir la comprobación en un entorno local, configura MySQL y el `.env` del backend, registra una compra desde la tienda o Swagger y consulta:

```sql
SELECT id, usuario_id, fecha, estado, total
FROM boletas
ORDER BY id DESC;

SELECT boleta_id, producto_id, cantidad, precio_unitario, subtotal
FROM detalle_boleta
ORDER BY id DESC;

SELECT id, nombre, stock
FROM productos
ORDER BY id;
```

Reinicia el backend, autentícate con el mismo usuario y consulta `GET /api/v1/compras/mis`. La boleta y sus detalles deben continuar en MariaDB/MySQL; una compra aprobada debe reflejar también la disminución de stock.
