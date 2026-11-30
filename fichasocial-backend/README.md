# Ficha Social - Backend (Spring Boot)

Backend del Sistema de Ficha Social para la Evaluación Parcial 3 de DSY1104 Desarrollo Fullstack II (DuocUC).
Le da la API REST al frontend en Next.js (`paginafichasocial`), guarda todo en una base de datos MySQL
y maneja el login con JWT y los permisos por rol.

> Todos los datos son ficticios. Los RUT son del tipo 11.111.111-1.

## Tecnologías

- Java 21 + Spring Boot 3.5
- Spring Data JPA (Hibernate) + MySQL (y H2 para pruebas)
- Spring Security + JWT (librería jjwt)
- Swagger / OpenAPI con springdoc
- JUnit 5, Mockito y MockMvc para las pruebas

## Cómo ejecutarlo

### 1. Base de datos

Tener MySQL corriendo en el puerto 3306 (por ejemplo con XAMPP). La base `fichasocial` se crea sola.
Por defecto usa el usuario `root` sin clave. Si tu MySQL tiene clave:

```bash
# Windows (PowerShell)
$env:DB_PASSWORD="tu_clave"
# Linux / Mac
export DB_PASSWORD=tu_clave
```

La primera vez que se levanta, el backend crea las tablas y carga los datos de prueba
(16 regiones, 8 fichas, 3 usuarios y 3 solicitudes).

### 2. Levantar el backend

**Con Visual Studio Code** (no hace falta instalar Maven, la extensión de Java trae uno):

1. Instalar el **JDK 21** (por ejemplo Eclipse Temurin 21).
2. En VS Code: `File > Open Folder...` y elegir la carpeta `fichasocial-backend` (esta misma, la que tiene el `pom.xml`).
3. Abajo a la derecha aparece "Do you want to install the recommended extensions?" → **Install**
   (instala *Extension Pack for Java* y *Spring Boot Extension Pack*).
4. Esperar a que termine de cargar (abajo dice *Java: Ready*). La primera vez descarga las librerías y se demora.
5. Ir a **Ejecutar y depurar** (Ctrl+Shift+D), elegir **Backend (MySQL)** y presionar el botón verde ▶.
   - Si MySQL tiene clave, se escribe en `.vscode/launch.json` en `DB_PASSWORD`.
   - Para probar sin MySQL, elegir **Backend sin MySQL (H2 en memoria)**.
6. Cuando la consola muestre `Started FichaSocialApplication` el backend está listo.

**Pruebas en VS Code:** abrir el panel **Testing** (ícono del matraz en la barra izquierda) y presionar
▶ *Run Tests*. También se puede abrir un archivo de `src/test` y presionar el ▶ al lado de la clase.

Desde la terminal (con Maven instalado):

```bash
mvn spring-boot:run
```

Queda en **http://localhost:8080**.

**Sin MySQL** (solo para probar rápido, los datos se pierden al apagar):

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

### 3. Swagger

http://localhost:8080/swagger-ui.html

Para probar los endpoints privados: ejecutar `POST /api/v1/auth/login`, copiar el `accessToken`
y pegarlo en el botón **Authorize**.

### Usuarios de prueba

| Rol | Correo | Clave |
|---|---|---|
| Administrador | admin@fichasocial.cl | Admin1234 |
| Funcionario | funcionario@fichasocial.cl | Funcionario1234 |
| Ciudadano | ciudadano@fichasocial.cl | Ciudadano1234 |

## Pruebas

```bash
mvn test
```

- `RutUtilTest`: validación del RUT (módulo 11).
- `SolicitudServiceTest`: reglas de negocio de las solicitudes con Mockito.
- `ApiIntegracionTest`: levanta el backend completo con H2 y prueba login, roles (401/403),
  CRUD de fichas, rotación del refresh token, logout y que Swagger esté disponible.

## Estructura

```
src/main/java/cl/duoc/fichasocial
├── config/        SecurityConfig (roles, CORS), OpenApiConfig (Swagger), DataLoader (datos de prueba)
├── controller/    controladores REST (/api/v1 y /api/v2)
├── dto/           lo que entra y sale en JSON (records)
├── exception/     excepciones propias y el manejador global de errores
├── model/         entidades JPA (tablas)
├── repository/    repositorios Spring Data
├── security/      JwtService, JwtAuthFilter, respuestas 401/403
└── service/       lógica de negocio
```

## Modelo de datos

Sigue la propuesta de la tienda (USUARIO, BOLETA, DETALLE_BOLETA, PRODUCTO, CATEGORIA) adaptada a la ficha social:

| Tienda | Ficha social | Relación |
|---|---|---|
| USUARIO | `usuario` | tiene rol ADMIN, FUNCIONARIO o CIUDADANO |
| BOLETA / ORDEN | `solicitud` | un usuario pide un trámite sobre una ficha |
| PRODUCTO | `ficha` | la persona fallecida, la PK es el RUT |
| DETALLE | `familiar`, `bien`, `deuda`, `beneficio`, `documento` | el detalle de cada ficha (1 a N) |
| CATEGORIA | `region` | cada ficha pertenece a una región |
| (nueva) | `refresh_token` | sesiones abiertas de cada usuario (hash del token) |

## Roles

| Rol | Equivale a | Puede |
|---|---|---|
| ADMIN | Administrador | todo: CRUD de fichas, regiones, usuarios y solicitudes |
| FUNCIONARIO | Vendedor | ver lista y detalle de fichas y de solicitudes (nada más) |
| CIUDADANO | Cliente | consultar fichas por RUT, crear y cancelar sus propias solicitudes |

## Endpoints

| Método | Ruta | Acceso |
|---|---|---|
| POST | /api/v1/auth/login | público |
| POST | /api/v1/auth/registro | público (crea CIUDADANO) |
| POST | /api/v1/auth/refresh | cookie del refresh token |
| POST | /api/v1/auth/logout | público |
| GET | /api/v1/auth/me | con sesión |
| GET | /api/v1/fichas | ADMIN, FUNCIONARIO |
| GET | /api/v1/fichas/{rut} | público |
| POST / PUT / DELETE | /api/v1/fichas(/{rut}) | ADMIN |
| GET | /api/v2/fichas?texto=&soloPendientes=&region= | ADMIN, FUNCIONARIO |
| GET | /api/v1/regiones(/{id}) | público |
| POST / PUT / DELETE | /api/v1/regiones(/{id}) | ADMIN |
| GET | /api/v1/solicitudes?estado= | ADMIN, FUNCIONARIO |
| GET | /api/v1/solicitudes/mias | CIUDADANO |
| GET | /api/v1/solicitudes/{id} | personal o el dueño |
| POST | /api/v1/solicitudes | CIUDADANO |
| PATCH | /api/v1/solicitudes/{id}/estado | ADMIN |
| DELETE | /api/v1/solicitudes/{id} | ADMIN o el dueño si está pendiente |
| GET / POST / PUT / DELETE | /api/v1/usuarios(/{id}) | ADMIN |

## Seguridad (resumen)

- Las claves se guardan con BCrypt.
- Login correcto → **access token JWT** (15 min, firmado con HS512) en el cuerpo de la respuesta y
  **refresh token** (7 días) en una cookie `HttpOnly`, `SameSite=Strict`, que solo viaja a `/api/v1/auth`.
- Cada petición privada manda `Authorization: Bearer <jwt>`. El `JwtAuthFilter` revisa firma y vencimiento
  y vuelve a cargar el usuario desde la base (si lo desactivan, pierde el acceso al tiro).
- `POST /auth/refresh` entrega un JWT nuevo y **rota** el refresh token. Si alguien reutiliza un refresh
  token viejo, se revocan todas las sesiones de ese usuario.
- Las rutas se protegen en `SecurityConfig` y con `@PreAuthorize` en cada endpoint.
- Sin sesión → 401. Con sesión pero sin el rol → 403.
