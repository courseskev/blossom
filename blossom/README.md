# Blossom

API de comercio electrónico construida con **Java 21 + Spring Boot 3.5** y **PostgreSQL**, con
gestión de catálogo, autenticación por JWT y pedidos con dos canales de entrega.

> **Estado del proyecto.** Backend y frontend funcionando de punta a punta: **127 tests** en el
> backend (93% de cobertura de instrucciones, verificada por el build) y **43** en el frontend.
> El apartado _Pendiente_, al final, detalla lo que queda fuera.

> **Respuestas teóricas.** Las cuatro preguntas del enunciado están respondidas en
> [RESPUESTAS.md](RESPUESTAS.md) (español) y [ANSWERS.md](ANSWERS.md) (inglés).

---

## Ejecución

### Con Docker (recomendado)

Solo requiere Docker. No hace falta Java, Maven ni Node.

```bash
cd blossom
docker compose up --build
```

|                           | URL                                   |
| ------------------------- | ------------------------------------- |
| Aplicación                | **http://localhost:5173**             |
| API                       | http://localhost:8080                 |
| Documentación interactiva | http://localhost:5173/swagger-ui.html |

La primera construcción tarda unos minutos porque descarga las dependencias; las siguientes
reutilizan la caché. Para parar y borrar también los datos: `docker compose down -v`.

El frontend se sirve con nginx, que además hace de proxy del backend bajo el mismo origen: el
navegador no necesita CORS y la imagen no queda atada a una URL fijada al compilar.

### Sin Docker, para desarrollar

Requiere **Java 21** (el proyecto usa `record`, _pattern matching_ para `instanceof` y bloques de
texto), **Maven 3.9+** y **Node 20+**.

```bash
# 1. Base de datos
cd blossom
docker compose up -d db

# 2. Backend (una terminal)
cd backend
mvn spring-boot:run

# 3. Frontend (otra terminal)
cd frontend
npm install
npm run dev
```

La aplicación queda en `http://localhost:5173` y la API en `http://localhost:8080`.

Al arrancar, Flyway crea el esquema y siembra 15 productos de ejemplo en tres categorías. No hay
cuentas: la primera se crea desde la propia aplicación.

> Si el puerto 5173 está ocupado, Vite usa el 5174, que también está permitido por CORS. Para
> cualquier otro puerto hay que añadirlo a `APP_CORS_ALLOWED_ORIGINS`.

### Configuración opcional

Todas las variables tienen valor por defecto; la aplicación arranca sin configurar nada.

```bash
cp .env.example .env   # y ajuste lo que necesite
```

| Variable                                 | Por defecto                       | Para qué sirve                                                                                          |
| ---------------------------------------- | --------------------------------- | ------------------------------------------------------------------------------------------------------- |
| `SERVER_PORT`                            | `8080`                            | Puerto del backend                                                                                      |
| `APP_ADMIN_EMAIL` / `APP_ADMIN_PASSWORD` | _(vacío)_                         | Si se informan, crea una cuenta con `ROLE_ADMIN` al arrancar                                            |
| `APP_JWT_SECRET`                         | _(vacío)_                         | Clave de firma. Sin ella se genera una aleatoria por ejecución y los tokens no sobreviven a un reinicio |
| `APP_JWT_EXPIRATION`                     | `PT8H`                            | Vigencia del token                                                                                      |
| `APP_SHIPPING_COST`                      | `4.99`                            | Cargo de envío de los pedidos a domicilio                                                               |
| `APP_CORS_ALLOWED_ORIGINS`               | `http://localhost:5173,5174,4173` | Orígenes permitidos                                                                                     |

**No hay cuentas preexistentes.** El primer usuario se crea desde `POST /api/auth/register` y
recibe `ROLE_USER`, suficiente para comprar y consultar su historial. Para administrar el catálogo
hace falta un `ROLE_ADMIN`, que se crea con las variables `APP_ADMIN_*`.

## Tests

```bash
cd backend
mvn verify                           # unitarios + integración + comprobación de cobertura
open target/site/jacoco/index.html   # informe detallado

cd ../frontend
npm test                             # Vitest + React Testing Library
```

El build **falla si la cobertura baja del 80%** en instrucciones o ramas (`jacoco:check`), de modo
que el umbral del enunciado queda verificado y no solo medido. Se excluyen del cómputo los DTO, las
clases de configuración y la clase de arranque: medir _boilerplate_ infla el porcentaje sin decir
nada sobre la lógica.

Los tests de integración levantan un PostgreSQL real con **Testcontainers**, así que requieren
Docker en marcha. No se usa H2: el SQL que genera la búsqueda de productos (`lower()`, `like`,
`numeric`) no se comporta igual en una base embebida, y un test que pasa contra H2 y falla contra
PostgreSQL no vale de nada.

---

## API

Base: `/api`. La documentación completa, con esquemas y ejemplos, está en Swagger UI.

### Autenticación

| Método | Ruta             | Acceso      | Descripción                             |
| ------ | ---------------- | ----------- | --------------------------------------- |
| `POST` | `/auth/register` | Público     | Registra una cuenta y devuelve el token |
| `POST` | `/auth/login`    | Público     | Valida credenciales y devuelve el token |
| `GET`  | `/auth/me`       | Autenticado | Usuario de la sesión actual             |

### Productos

| Método   | Ruta                   | Acceso       | Descripción                  |
| -------- | ---------------------- | ------------ | ---------------------------- |
| `GET`    | `/products`            | Público      | Listado paginado con filtros |
| `GET`    | `/products/{id}`       | Público      | Detalle                      |
| `GET`    | `/products/categories` | Público      | Categorías existentes        |
| `POST`   | `/products`            | `ROLE_ADMIN` | Alta                         |
| `PUT`    | `/products/{id}`       | `ROLE_ADMIN` | Modificación                 |
| `DELETE` | `/products/{id}`       | `ROLE_ADMIN` | Baja                         |

Filtros de `GET /products`, combinables entre sí: `name` (parcial, insensible a mayúsculas),
`category`, `minPrice`, `maxPrice`, más `page`, `size` y `sort`.

```
GET /api/products?name=clean&category=books&minPrice=10&maxPrice=50&page=0&size=12
```

### Pedidos

| Método | Ruta           | Acceso      | Descripción                      |
| ------ | -------------- | ----------- | -------------------------------- |
| `POST` | `/orders`      | Autenticado | Crea un pedido y descuenta stock |
| `GET`  | `/orders`      | Autenticado | Historial propio, paginado       |
| `GET`  | `/orders/{id}` | Autenticado | Detalle de un pedido propio      |

El cuerpo es **polimórfico**: `deliveryType` elige la variante y los campos obligatorios.

```jsonc
// Entrega a domicilio
{ "deliveryType": "SHIPPED", "shippingAddress": "Calle 1", "items": [{ "productId": 1, "quantity": 2 }] }

// Retiro en tienda
{ "deliveryType": "PICKUP", "pickupLocation": "Tienda Centro", "items": [{ "productId": 1, "quantity": 2 }] }
```

El usuario sale siempre del token, nunca del cuerpo ni de la ruta: no se puede pedir en nombre de
otro ni leer su historial.

### Errores

Todas las respuestas de error comparten la misma forma, para que el cliente las trate en un solo
sitio. `fieldErrors` solo viaja en los 400 de validación.

```json
{
  "timestamp": "2026-12-14T15:19:06Z",
  "status": 400,
  "error": "Bad Request",
  "message": "La peticion no es valida",
  "path": "/api/products",
  "fieldErrors": { "price": "El precio debe ser mayor que cero" }
}
```

| Código | Cuándo                                                         |
| ------ | -------------------------------------------------------------- |
| `400`  | Validación, JSON malformado, `deliveryType` desconocido        |
| `401`  | Sin token, token inválido o caducado, credenciales incorrectas |
| `403`  | Autenticado pero sin permisos, o recurso de otro usuario       |
| `404`  | El recurso no existe                                           |
| `409`  | Email ya registrado, stock insuficiente                        |

---

## Decisiones de diseño

### Las dos herencias, y por qué son distintas

El enunciado pide "al menos un ejemplo de herencia". Hay dos, y el contraste es deliberado.

**`BaseEntity` con `@MappedSuperclass`** aporta `id`, `createdAt`, `updatedAt` y `version` a las
cuatro entidades. **No es polimórfica**: no se puede consultar "todos los `BaseEntity`" ni declarar
una asociación de ese tipo. Sus columnas simplemente se copian en la tabla de cada subclase. Es
herencia de reutilización, y no deja rastro en el modelo de datos.

**`Order` con `@Inheritance(SINGLE_TABLE)`** sí existe en la base de datos. `Order` es abstracta y
sus dos subtipos, `ShippedOrder` y `PickupOrder`, comparten la tabla `orders` distinguidos por la
columna discriminadora `order_type`.

Los criterios para usar subtipos en lugar de un campo "tipo" fueron:

- **El canal de entrega es inmutable.** Un pedido enviado no se convierte en uno de retiro. Cuando
  un atributo no cambia nunca después de crearse, es candidato a subtipo.
- **Cada subtipo tiene estado propio.** Dirección, coste de envío y número de seguimiento frente a
  punto de retiro. Con un solo tipo, la mitad de las columnas sobraría siempre.
- **El comportamiento difiere.** `calculateTotal()` suma el envío en `ShippedOrder` y no en
  `PickupOrder`, sin un `if` en el servicio.

**`SINGLE_TABLE` frente a `JOINED`:** los subtipos añaden pocas columnas y el historial —la consulta
más frecuente— es polimórfico. Con `JOINED` cada lectura del historial haría un `join` por subtipo.
El precio de `SINGLE_TABLE` es que las columnas específicas son `nullable` en el esquema; esa
obligatoriedad se sostiene desde el modelo (cada subtipo las exige en su constructor) y desde los
DTO de entrada.

### Lo que deliberadamente **no** es herencia

- **Los roles son datos, no subclases de `User`.** El discriminador de JPA es inmutable, pero un
  usuario puede cambiar de rol o tener varios a la vez. Una jerarquía no admite ninguna de las dos.
- **Las categorías son un campo, no subclases de `Product`.** Añadir una categoría no puede exigir
  desplegar código, y el enunciado pide filtrar por categoría —que con subclases sería filtrar por
  tipo.

### Búsqueda componible

`ProductSpecification` declara cada filtro por separado y devuelve `null` cuando su criterio no
viene informado, de modo que `Specification.allOf(...)` los combina. Con cuatro filtros
independientes, la alternativa de un método de repositorio por combinación serían dieciséis.

### Validación en los DTO, no en las entidades

La entidad describe lo que acepta la base de datos; el DTO, lo que acepta la API. Separarlos evita
que una migración o un _seed_ queden sujetos a las reglas de un formulario.

### DTO polimórficos en la entrada, plano en la salida

La petición de creación de pedido es una jerarquía con `@JsonTypeInfo`: cada canal declara sus
campos obligatorios y la validación condicional la resuelve Jackson junto con `@Valid`, en lugar de
un `if` en el servicio sobre un DTO con todo opcional. La **respuesta**, en cambio, es un único tipo
con los campos de ambos canales anulables: quien recorre el historial pinta una lista mixta, y un
campo nulo es más cómodo que discriminar la clase en cada iteración.

### Precio congelado en la línea de pedido

`OrderItem` copia el precio en el momento de la compra en lugar de leerlo de `Product`. Si el
producto sube de precio mañana, el historial debe seguir mostrando lo que el cliente pagó.

### Seguridad

- **El token lleva los roles como _claim_**, así que autorizar no consulta la base de datos. El
  coste es que un cambio de rol no surte efecto hasta que el token caduca; con 8 horas de vigencia
  es asumible.
- **Un token inválido no corta la petición en el filtro**, solo la deja sin autenticar. Así el
  catálogo público sigue sirviéndose con un token caducado en lugar de romper la página.
- **Email desconocido y contraseña incorrecta devuelven exactamente la misma respuesta.** Si se
  distinguieran, el endpoint permitiría averiguar qué cuentas existen. Por el mismo motivo
  `LoginRequest` no aplica las reglas de formato del registro: un 400 distinguible filtraría lo
  mismo por otra vía.
- **Ninguna credencial vive en el repositorio.** Sin `APP_JWT_SECRET` se genera una clave aleatoria
  por ejecución, y la cuenta de administrador se crea desde variables de entorno.

### Una sola fuente para el discriminador de entrega

El frontend no escribe `"SHIPPED"` ni `"PICKUP"` en ningún componente. `src/api/contracts.js`
declara los valores, el campo propio de cada canal, su validación y el constructor del cuerpo de la
petición:

```js
buildOrderPayload("SHIPPED", { deliveryValue: "Calle 1", items });
// → { deliveryType: 'SHIPPED', shippingAddress: 'Calle 1', items: [...] }
```

El formulario de compra pregunta al contrato qué campo pedir y cómo validarlo, en lugar de decidirlo
con condicionales propios; el historial lee el dato de cada pedido con `deliveryDetailOf(order)`. Si
el backend cambiara el discriminador, solo habría que tocar ese archivo — y hay un test que fija los
valores exactos que el backend acepta, de modo que la divergencia se detecta al ejecutar los tests y
no en producción.

Antes de construir ninguna pantalla se validó el contrato contra el backend real: enviar un pedido
de cada tipo con el cuerpo que genera `buildOrderPayload` y comprobar que el historial los devuelve
con su `deliveryType`.

### Esquema versionado

Flyway con `ddl-auto: validate`: Hibernate no crea ni modifica nada, solo comprueba que el mapeo
coincide con lo que definen las migraciones. El esquema es reproducible y revisable en el
repositorio.

---

## Retos encontrados

**`@DataJpaTest` no carga las clases `@Configuration` del proyecto.** Los tests de repositorio
fallaban con `created_at` nulo contra una columna `not null`: la auditoría de Spring Data no se
activaba porque `@EnableJpaAuditing` vive en una `@Configuration` que el _slice_ no recoge. Se
resuelve con `@Import(JpaConfig.class)` en la clase base de esos tests. Los tests de `@SpringBootTest`
no lo detectaban porque cargan el contexto completo.

**Editar una migración ya aplicada rompe el arranque.** Al reescribir un comentario de
`V1__schema.sql` el checksum dejó de coincidir con el registrado en `flyway_schema_history`. Como la
migración no estaba publicada, bastó recrear la base local. Si el esquema estuviera desplegado la
respuesta sería otra: una migración nueva, nunca editar la anterior.

**Maven no borra los recursos eliminados sin `clean`.** Tras quitar una migración del código fuente,
`target/classes` seguía conteniéndola y Flyway la aplicaba igual, de modo que una instalación
"limpia" arrancaba con datos que ya no existían en el repositorio. Solo se detectó consultando la
base directamente en lugar de fiarse de que el build pasara.

**Dos inyecciones ambiguas por tipo.** `CorsConfigurationSource` tiene dos implementaciones en el
contexto (la propia y `mvcHandlerMappingIntrospector`), y `ProductRepository` hereda tanto
`delete(Product)` como `delete(Specification)`, lo que rompía un `verify(...).delete(any())` de
Mockito. Ambas se resuelven desambiguando explícitamente.

**Los tests de integración no se estaban ejecutando.** Surefire no recoge las clases `*IT`; el build
pasaba en verde ejecutando solo los unitarios. Se añadió `maven-failsafe-plugin`, con JaCoCo
acumulando ambas suites en un único `exec`.

---

Demo

https://github.com/user-attachments/assets/dff57ffb-9b4c-40fb-a31b-22fdb5c91049
