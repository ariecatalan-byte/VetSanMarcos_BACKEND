# Vet San Marcos — Backend (Spring Boot)

Backend completo para **DSY1104 Evaluación Parcial 3**.

## Requisitos

- Java 17+
- Maven 3.8+
- Spring Boot 3.5.0 y Java 17
- Flyway para versionar el esquema de base de datos
- MariaDB de XAMPP por defecto; compatible con MySQL mediante el driver MariaDB
- Rutas REST versionadas bajo `/api/v1`, con Swagger en `/swagger-ui.html`

## Cómo ejecutar

### Opción A — MariaDB/MySQL de XAMPP (por defecto)

```bash
mvn spring-boot:run
```

Inicia XAMPP con MySQL/MariaDB en el puerto `3306`. La configuración por defecto
usa la base `vetsanmarcos`, el usuario `root` y contraseña vacía. Se puede ajustar
con `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`.

Se pueden configurar `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` y `JWT_SECRET` mediante variables de entorno.

- API: http://localhost:8080/api/v1
- **Swagger:** http://localhost:8080/swagger-ui.html
- H2 Console (perfil h2): http://localhost:8080/h2-console

Frontend: https://github.com/ariecatalan-byte/VetSanMarcos

```bash
npm install
npm run dev
```

## Cuentas de prueba (DataLoader)

| Rol | Email | Contraseña |
|-----|-------|------------|
| ADMIN | admin@duoc.cl | Admin1234 |
| VENDEDOR | vendedor@duoc.cl | Vendedor1234 |
| CLIENTE | cliente@duoc.cl | Cliente1234 |

## Endpoints principales

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| POST | /api/v1/auth/login | Pública | Access token JWT |
| POST | /api/v1/auth/logout | JWT | Cierra sesión |
| POST | /api/v1/auth/register | Pública | Registro CLIENTE e inicio de sesión |
| GET | /api/v1/auth/me | JWT | Usuario actual |
| GET | /api/v1/health | Pública | Estado de disponibilidad de la API |
| GET/POST/PUT/PATCH/DELETE | /api/v1/productos | Lectura pública | Catálogo y CRUD protegido |
| GET/POST/PUT/DELETE | /api/v1/categorias | Lectura pública | Categorías y CRUD protegido |
| GET/POST/PUT/PATCH/DELETE | /api/v1/usuarios | JWT/ADMIN | Usuarios; perfil propio y alta según rol |
| GET/POST/PUT/PATCH | /api/v1/compras | JWT | Historial, checkout y estado |
| GET | /api/v1/reportes/dashboard | ADMIN | Indicadores calculados desde compras |

## JWT

- **Access token:** 1 hora (`app.jwt.expiration-ms`)
- El frontend conserva el access token en `localStorage` (`vetsanmarcos:accessToken`).
- El refresh token viaja en una cookie `HttpOnly`, se almacena como hash en la base de datos y se rota en `POST /api/v1/auth/refresh`.
- Al recargar o recibir un `401`, el frontend intenta renovar el access token; si el refresh venció o fue revocado, solicita iniciar sesión nuevamente.
- Define `JWT_SECRET` en el entorno para mantener sesiones entre reinicios y en
  producción. En desarrollo, si falta, se usa la clave persistente local
  `data/jwt-secret.key` (excluida de Git).

## Migraciones de base de datos

Flyway aplica el esquema inicial desde `src/main/resources/db/migration/V1__crear_esquema_inicial.sql`.
En una base nueva crea las tablas de usuarios, categorías, productos, boletas, detalles y refresh tokens.
En una base existente se crea un baseline y la migración usa `CREATE TABLE IF NOT EXISTS`; se conserva
`spring.jpa.hibernate.ddl-auto=update` para compatibilidad con los esquemas locales ya existentes.
Las modificaciones futuras del esquema deben agregarse como nuevas migraciones `V2__...sql`, `V3__...sql`, etc.

## Verificación

- `.\mvnw.cmd test`: 6 pruebas; incluye creación de producto con ADMIN (201), rechazo para CLIENTE (403), endpoint de salud y lógica de compra.
- `npm.cmd run build` y `npm.cmd test` en el frontend: TypeScript/bundle y Jasmine/Karma.
- Verificación HTTP local: Swagger y login respondieron; se comprobó la rotación
  repetida del refresh token, logout (204), JWT inválido (401) y refresh revocado (401).
- La conexión al perfil MySQL y la revisión visual responsive dependen de las
  credenciales y dispositivos del entorno de entrega.

## Seguridad

- Contraseñas con BCrypt
- Roles ADMIN / VENDEDOR / CLIENTE
- `@PreAuthorize` en endpoints sensibles
- CORS para localhost:5173

## Estructura

```
config/     SecurityConfig, OpenApiConfig, DataLoader
controller/ Auth, Producto, Categoria, Usuario, Boleta, Reportes
dto/        Login, Registro, Producto, AuthResponse
entity/     Usuario, Producto, Categoria, Boleta, DetalleBoleta, RefreshToken, Rol
exception/  GlobalExceptionHandler
repository/ JPA
service/    Reglas de negocio de boletas y stock
security/   JwtService, JwtFilter, UserDetailsService
```

## Equipo

Ariel Catalán · Vinc González — Duoc UC
https://github.com/ariecatalan-byte/VetSanMarcos_BACKEND
