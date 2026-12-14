# Respuestas teóricas

Las respuestas se apoyan en el código de este repositorio; donde aplica se indica el archivo
concreto.

---

## 1. ¿Cómo implementarías el patrón Repository en este proyecto?

El patrón Repository aísla el dominio del mecanismo de persistencia: el servicio pide "el producto
con este id" y no sabe si detrás hay JPA, una consulta nativa o una llamada remota. En este
proyecto **no se escribe, se declara**: Spring Data genera la implementación al arrancar a partir
de la interfaz.

```java
public interface ProductRepository
        extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
}
```

Las decisiones que tomé al aplicarlo aquí:

**Un repositorio por raíz de agregado, no por tabla.** Hay `ProductRepository`, `UserRepository`,
`RoleRepository` y `OrderRepository`, pero **no** `OrderItemRepository`: las líneas de pedido no
tienen vida propia fuera de su orden, se crean y se borran con ella por cascada. Dar acceso directo
a `OrderItem` permitiría modificar una línea sin pasar por las reglas de la orden.

**El repositorio de órdenes se declara sobre la superclase abstracta.** `OrderRepository extends
JpaRepository<Order, Long>` hace que las consultas sean polimórficas y devuelvan `ShippedOrder` y
`PickupOrder` mezclados, cada uno reconstruido como su subtipo concreto. Es justo lo que
`@MappedSuperclass` no permitiría.

**Consultas derivadas para lo simple, `Specification` para lo combinable.** `findByEmail` o
`existsByEmail` se resuelven por convención de nombre. Pero la búsqueda de productos admite cuatro
filtros opcionales e independientes, y un método por combinación serían dieciséis. Por eso
`ProductSpecification` declara cada filtro por separado, devolviendo `null` cuando su criterio no
viene informado, y `Specification.allOf(...)` los compone.

**El repositorio decide cómo se carga, el servicio no.** `findByUserIdOrderByCreatedAtDesc` lleva
`@EntityGraph(attributePaths = {"items", "items.product"})`: sin él, pintar el historial dispararía
una consulta por cada orden y otra por el producto de cada línea. Que esa decisión viva en el
repositorio evita que el servicio tenga que saber de *fetch plans*.

**Lo que no haría:** envolver Spring Data en una interfaz propia "por si cambiamos de ORM". Esa
abstracción extra cuesta mantenimiento real a cambio de una migración que casi nunca ocurre, y
además se rompe en cuanto algo devuelve `Page` o `Specification`.

---

## 2. Diferencias entre JPA e Hibernate, y en qué casos usarías cada uno

**JPA es una especificación; Hibernate, una implementación.** JPA (`jakarta.persistence`) define
anotaciones, `EntityManager`, JPQL y el ciclo de vida de las entidades, pero no ejecuta nada.
Hibernate es el motor que lo implementa — y el que Spring Boot trae por defecto, como se ve en el
arranque de esta aplicación: `Hibernate ORM core version 6.6.x`.

En la práctica, **toda aplicación que use JPA está usando una implementación concreta**; la pregunta
no es cuál usar, sino contra qué API programar.

**Mi criterio: programar contra JPA por defecto, bajar a Hibernate cuando aporte algo que JPA no
cubre.** En este proyecto todo el mapeo es JPA puro — `@Entity`, `@Inheritance`,
`@DiscriminatorColumn`, `@MappedSuperclass`, `@Version` — y por eso el modelo es portable sin tocar
una línea.

Casos en los que sí recurriría a Hibernate directamente:

- **Funciones que JPA no estandariza:** filtros (`@Filter`), tipos propios, `@NaturalId`,
  multi-tenancy, o el modo `StatelessSession` para cargas masivas.
- **Afinar el rendimiento:** `@BatchSize`, estrategias de `fetch` específicas, o la caché de
  segundo nivel, donde JPA solo define la parte superficial.
- **SQL específico del motor** que no se puede expresar en JPQL.

La contrapartida es que cada uso de API propietaria ata la aplicación a Hibernate. Es un precio
razonable si resuelve un problema concreto, y un coste gratuito si se paga por costumbre.

Un matiz que suele confundirse: **Spring Data JPA no es ninguna de las dos cosas.** Es una capa
sobre JPA que genera repositorios; debajo sigue habiendo un `EntityManager` de JPA ejecutado por
Hibernate.

---

## 3. ¿Qué ventajas ofrece React frente a otros frameworks de frontend?

Siendo honesto desde el principio: **las diferencias entre React, Vue, Angular y Svelte son hoy
menores que hace cinco años.** Todos hacen interfaces por componentes con estado reactivo, y la
elección suele depender más del equipo y del ecosistema que de capacidades técnicas exclusivas.
Dicho eso, lo que React aporta:

**Es JavaScript, no una plantilla.** JSX es una expresión del lenguaje: renderizar una lista es un
`map`, un condicional es un ternario. No hay una micro-sintaxis como `v-for` o `*ngIf` que aprender
aparte, y el tipado y el refactor funcionan como en cualquier otro código.

**El modelo mental es pequeño.** Un componente es una función de props y estado a interfaz. Esa
unidad conceptual única es más fácil de enseñar que el sistema de decoradores, módulos e inyección
de dependencias de Angular.

**El ecosistema es el más grande**, lo que en un plazo corto importa mucho: para enrutado, formularios,
estado de servidor o componentes de interfaz hay una opción madura y documentada. Para este proyecto
habría usado Redux Toolkit y Material UI, ambos de primera línea en React.

**Contratar y mantener es más fácil**, que en un proyecto de empresa pesa tanto como cualquier
característica técnica.

**Dónde no es la mejor opción:** Angular sigue siendo más coherente para organizaciones grandes que
valoran que todo venga decidido de fábrica; Svelte produce bundles más pequeños y no necesita DOM
virtual; y para una aplicación casi estática, React es desproporcionado.

Para este caso lo elegiría igualmente, y no solo por el enunciado: el flujo —catálogo con filtros,
carrito y checkout— encaja bien con estado local por componente más una porción global pequeña, que
es donde React se mueve con comodidad.

---

## 4. ¿Cómo organizarías tu tiempo en 2 días para entregar esta prueba?

Mi planteamiento, y lo que realmente pasó.

### Plan

**Día 1 — backend funcional.** Entorno y esqueleto, modelo con las dos herencias, repositorios y
búsqueda, CRUD de productos, autenticación con JWT y pedidos. Al final del día, Swagger publicado:
no por documentar, sino porque **el contrato publicado es lo que permite construir el frontend sin
adivinar nombres de campo**.

**Día 2 — frontend y entrega.** Capa de API y autenticación, catálogo con filtros, carrito,
checkout e historial, cierre de cobertura, Docker y README.

### Los dos principios que lo gobiernan

**Vertical antes que horizontal.** Cada fase deja algo que se puede ejecutar y probar, en lugar de
"todas las entidades, luego todos los repositorios, luego todos los servicios". Si el tiempo se
acaba, lo entregado funciona.

**Ninguna fase se cierra sin sus tests en verde.** Dejar los tests para el final convierte el 80%
de cobertura en una carrera contra el reloj escribiendo tests que solo confirman lo que el código
ya hace. Escritos a la vez, encuentran errores reales.

### Reserva para integración

El tiempo que no se planifica es el de los problemas de integración, y son los que de verdad
consumen horas: un *slice* de test que no carga las clases de configuración del proyecto, un plugin
que no ejecuta las clases de integración y deja el build en verde sin haberlas corrido, recursos
eliminados que sobreviven en `target/` hasta un `clean`, o clases de test que comparten contenedor y
se pisan los datos entre sí. Ninguno es difícil por separado; juntos explican buena parte del
esfuerzo.

Por eso reservo aproximadamente un 20% del tiempo sin asignar. Si no hace falta, se invierte en
pulido; si hace falta, evita que el retraso se coma el final de la entrega, que es justo donde están
el README y la demostración.

### Qué se recorta si el plazo aprieta

En este orden: profundidad de los tests de interfaz, pulido visual y funcionalidad opcional. Nunca
la cobertura del backend, que es un requisito explícito, ni el flujo completo de principio a fin: un
sistema que se puede recorrer entero demuestra más que una parte impecable y aislada.
