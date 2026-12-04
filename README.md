# Vet San Marcos — Backend (Spring Boot)

Backend completo para **DSY1104 Evaluación Parcial 3**.

## Requisitos

- Java 17+
- Maven 3.8+
- H2 persistente para ejecución local; MySQL 8 mediante el perfil `mysql`

## Cómo ejecutar

### Opción A — H2 persistente (local)

```bash
mvn spring-boot:run
```

El perfil `h2` está activo por defecto. Los datos se guardan en `data/vetsanmarcos`
y se conservan al reiniciar. No es una base en memoria.

### Opción B — MySQL

```bash
$env:DB_URL="jdbc:mysql://localhost:3306/vetsanmarcos?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="tu_usuario"
$env:DB_PASSWORD="tu_contraseña"
$env:JWT_SECRET="define-una-clave-aleatoria-de-al-menos-32-caracteres"
mvn '-Dspring-boot.run.profiles=mysql' spring-boot:run
```

Las credenciales se configuran mediante variables de entorno; no se guardan en
el código. Consulta `src/main/resources/application-mysql.properties`.

- API: http://localhost:8080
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
| POST | /api/v1/auth/login | Pública | Access token; refresh en cookie HttpOnly |
| POST | /api/v1/auth/refresh | Cookie HttpOnly | Rotación y renovación de tokens |
| POST | /api/v1/auth/logout | Cookie HttpOnly | Revoca refresh token y cierra sesión |
| POST | /api/v1/auth/register | Pública | Registro CLIENTE e inicio de sesión |
| GET | /api/v1/auth/me | JWT | Usuario actual |
| GET/POST/PUT/PATCH/DELETE | /api/v1/productos | Lectura pública | Catálogo y CRUD protegido |
| GET/POST/PUT/DELETE | /api/v1/categorias | Lectura pública | Categorías y CRUD protegido |
| GET/POST/PUT/PATCH/DELETE | /api/v1/usuarios | JWT/ADMIN | Usuarios; perfil propio y alta según rol |
| GET/POST/PUT/PATCH | /api/v1/boletas | JWT | Historial, checkout y estado |
| GET | /api/v1/reportes/dashboard | ADMIN | Indicadores calculados desde compras |

## JWT

- **Access token:** 1 hora (`app.jwt.expiration-ms`)
- **Refresh token:** 7 días (`app.jwt.refresh-expiration-ms`)
- El refresh token se guarda como hash en la base de datos y se entrega en cookie
  `HttpOnly`, `SameSite=Strict`; la renovación rota y revoca el anterior.
- Define `JWT_SECRET` en el entorno para mantener sesiones entre reinicios y en
  producción. En desarrollo, si falta, se usa la clave persistente local
  `data/jwt-secret.key` (excluida de Git).

## Verificación

- `mvn clean test`: compilación y 3 pruebas de compra aprobadas.
- `npm.cmd run build` en el frontend: TypeScript y bundle de producción aprobados.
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
