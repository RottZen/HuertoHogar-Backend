# HuertoHogar - Backend (Spring Boot, 3 microservicios)

Backend RESTful con Spring Boot 3.5 (Java 17) para el frontend React de HuertoHogar.

| Servicio | Puerto | Base de datos (AWS RDS MySQL) | Responsabilidad |
|---|---|---|---|
| `producto-service` | 8080 | `huertohogar_productos` | Catalogo, CRUD de administrador, ajuste de stock |
| `usuario-service` | 8081 | `huertohogar_usuarios` | Registro, login JWT, renovacion de token, perfil, HuertoPuntos |
| `pedido-service` | 8082 | `huertohogar_pedidos` | Creacion de pedidos, validacion de stock, seguimiento, historial |

## Requisitos
- JDK 17 o superior
- Maven 3.9+
- Acceso a la instancia MySQL en AWS RDS (o MySQL 8 local usando variables de entorno)

## Configuracion de Base de Datos y Seguridad
Los 3 microservicios vienen configurados por defecto para conectarse a AWS RDS (`huertohogar.cyr0rif3v4m6.us-east-1.rds.amazonaws.com:3306`) y permiten sobrescribir credenciales por variables de entorno:

| Variable | Default | Descripcion |
|---|---|---|
| `DB_URL` | `jdbc:mysql://huertohogar.cyr0rif3v4m6.us-east-1.rds.amazonaws.com:3306/huertohogar_<servicio>...` | Cadena JDBC |
| `DB_USER` | `admin` | Usuario de base de datos |
| `DB_PASSWORD` | `admin123` | Contrasena de base de datos |
| `JWT_SECRET` | Clave HMAC-SHA256 compartida (32+ bytes) | Secreto para firmar y validar tokens JWT |
| `CORS_ORIGINS` | `http://localhost:*,http://127.0.0.1:*` | Origenes permitidos para el frontend |
| `PRODUCTO_URL` / `USUARIO_URL` | `http://localhost:8080` / `:8081` | URLs internas usadas por `pedido-service` |

## Como levantarlo
Ejecutar cada microservicio en una terminal separada, en el siguiente orden:

```bash
cd producto-service && mvn spring-boot:run
cd usuario-service  && mvn spring-boot:run
cd pedido-service   && mvn spring-boot:run
```

Las tablas se crean automaticamente mediante Hibernate (`ddl-auto=update`) y `DataLoader` carga los datos iniciales de prueba la primera vez.

## Datos de prueba iniciales
- Productos: 9 productos del catalogo (`FR001` a `PL001`).
- Administrador: `admin@huertohogar.cl` / `admin123` (rol `admin`)
- Vendedor: `vendedor@huertohogar.cl` / `vendedor123` (rol `vendedor`)
- Cliente: `cliente@correo.com` / `cliente123` (rol `user`, 250 puntos)
- Pedidos demo: `HH-1001`, `HH-1002`, `HH-1003`

## Endpoints API REST (v1) y Swagger UI
Cada microservicio expone su documentacion interactiva en `/swagger-ui/index.html` con soporte para autorizacion `Bearer <JWT>`.

### producto-service (:8080)
| Metodo | Ruta | Acceso | Descripcion |
|---|---|---|---|
| GET | `/api/v1/productos?categoria=&buscar=` | Publico | Listar catalogo con filtros opcionales |
| GET | `/api/v1/productos/{id}` | Publico | Obtener detalle de un producto |
| POST | `/api/v1/productos` | JWT (`ADMIN`) | Crear producto |
| PUT | `/api/v1/productos/{id}` | JWT (`ADMIN`) | Actualizar producto |
| DELETE | `/api/v1/productos/{id}` | JWT (`ADMIN`) | Eliminar producto |
| PATCH | `/api/v1/productos/{id}/stock` | JWT (Autenticado) | Descontar o reponer stock |

### usuario-service (:8081)
| Metodo | Ruta | Acceso | Descripcion |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Publico | Registrar cliente (rol `user`, 50 puntos) |
| POST | `/api/v1/auth/login` | Publico | Iniciar sesion y obtener token JWT |
| POST | `/api/v1/auth/refresh` | JWT (Autenticado) | Renovar token JWT y datos de sesion |
| GET | `/api/v1/usuarios/{id}` | JWT (Propietario o `ADMIN`) | Consultar perfil |
| PUT | `/api/v1/usuarios/{id}` | JWT (Propietario o `ADMIN`) | Actualizar perfil |
| PATCH | `/api/v1/usuarios/{id}/puntos` | JWT (Propietario o `ADMIN`) | Ajustar HuertoPuntos |

### pedido-service (:8082)
| Metodo | Ruta | Acceso | Descripcion |
|---|---|---|---|
| POST | `/api/v1/pedidos` | JWT (Autenticado) | Confirmar pedido, descontar stock y sumar 10% en puntos |
| GET | `/api/v1/pedidos/{codigo}` | Publico | Seguimiento de pedido por codigo (`HH-1001`) |
| GET | `/api/v1/pedidos?usuarioId=` | JWT (`ADMIN`/`VENDEDOR` para listado completo) | Historial por usuario o listado total |
| PUT | `/api/v1/pedidos/{codigo}/estado` | JWT (`ADMIN`) | Cambiar estado de la orden (0 a 3) |

## Pruebas unitarias
Cada microservicio incluye pruebas JUnit 5 + Mockito en `src/test/java/` para verificar la logica de negocio:

```bash
cd producto-service && mvn test
cd usuario-service  && mvn test
cd pedido-service   && mvn test
```

## Configuracion de NGINX (Reverse Proxy + Swagger UI)
El archivo [`nginx/huertohogar.conf`](nginx/huertohogar.conf) configura NGINX como proxy inverso para el frontend (`dist/`), las rutas `/api/v1/*` y los bloques `location /swagger-ui/` y `/v3/api-docs` (incluyendo rutas por servicio `/productos/swagger-ui/`, `/usuarios/swagger-ui/` y `/pedidos/swagger-ui/`):

```bash
sudo cp nginx/huertohogar.conf /etc/nginx/sites-available/huertohogar
sudo ln -sf /etc/nginx/sites-available/huertohogar /etc/nginx/sites-enabled/huertohogar
sudo nginx -t && sudo systemctl reload nginx
```
