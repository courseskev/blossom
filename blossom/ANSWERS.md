# Theoretical Answers

_(Spanish version: [RESPUESTAS.md](RESPUESTAS.md).)_

---

## 1. How would you implement the Repository pattern in this project?

The Repository pattern isolates the domain from the persistence mechanism: a service asks for "the
product with this id" without knowing whether JPA, a native query, or a remote call sits behind it.
In this project the repositories are **declared, not written** — Spring Data generates the
implementation at startup from the interface:

```java
public interface ProductRepository
        extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
}
```

The decisions that actually mattered here:

**One repository per aggregate root, not per table.** There is a `ProductRepository`,
`UserRepository`, `RoleRepository` and `OrderRepository` — but deliberately **no**
`OrderItemRepository`. Order lines have no life of their own outside their order: they are created
and removed with it by cascade. Exposing `OrderItem` directly would let callers modify a line
without going through the order's rules, which is exactly what an aggregate boundary exists to
prevent.

**The order repository is declared over the abstract superclass.** `OrderRepository extends
JpaRepository<Order, Long>` makes every query polymorphic: the history returns `ShippedOrder` and
`PickupOrder` interleaved, each reconstructed as its concrete subtype, from a single query against
the `orders` table. This is precisely what `@MappedSuperclass` could not provide — see question 2
and the README for the contrast between the two inheritance styles used here.

**Derived queries for the simple cases, `Specification` for the composable one.** `findByEmail` and
`existsByEmail` resolve by naming convention. But product search accepts four optional, independent
filters, and one method per combination would mean sixteen methods. So `ProductSpecification`
declares each filter separately — returning `null` when its criterion is absent — and
`Specification.allOf(...)` composes whichever ones were supplied into a single query.

**The repository decides how data is loaded; the service does not.**
`findByUserIdOrderByCreatedAtDesc` carries `@EntityGraph(attributePaths = {"items",
"items.product"})`. Without it, rendering the order history would fire one query per order plus one
per line's product — the classic N+1. Keeping that decision in the repository means the service
never has to reason about fetch plans.

**What I would not do:** wrap Spring Data in a hand-rolled interface "in case we switch ORMs". That
extra layer costs real maintenance in exchange for a migration that rarely happens, and it leaks
anyway the moment a method returns `Page` or takes a `Specification`.

---

## 2. Differences between JPA and Hibernate, and when would you use each

**JPA is a specification; Hibernate is an implementation.** JPA (`jakarta.persistence`) defines the
annotations, the `EntityManager`, JPQL and the entity lifecycle — but it executes nothing. Hibernate
is the engine that implements it, and the one Spring Boot ships by default: this application starts
with `Hibernate ORM core version 6.6.53`.

In practice **every application using JPA is already using some implementation**. The real question
is not which to use, but which API to write against.

**My rule: program against JPA by default, drop to Hibernate when it offers something JPA does not
cover.** All mapping in this project is plain JPA — `@Entity`, `@Inheritance`,
`@DiscriminatorColumn`, `@MappedSuperclass`, `@Version` — which keeps the model portable without
touching a line.

Cases where I would reach for Hibernate directly:

- **Features JPA does not standardize:** `@Filter`, custom types, `@NaturalId`, multi-tenancy, or
  `StatelessSession` for bulk loads.
- **Performance tuning:** `@BatchSize`, specific fetch strategies, or second-level caching, where
  JPA only defines the surface.
- **Engine-specific SQL** that JPQL cannot express.

The trade-off is that each use of a proprietary API ties the application to Hibernate. That is a
reasonable price when it solves a concrete problem, and a cost paid for nothing when it is done out
of habit.

---

## 3. What advantages does React offer compared to other frontend frameworks?

Being honest up front: **the gap between React, Vue, Angular and Svelte is far narrower today than
it was five years ago.** They all build component-based UIs with reactive state, and the choice
usually depends more on the team and the ecosystem than on exclusive technical capability. That
said, what React brings:

**It is JavaScript, not a template language.** JSX is an expression of the language: rendering a
list is a `map`, a conditional is a ternary. There is no separate micro-syntax like `v-for` or
`*ngIf` to learn, and typing, refactoring and tooling work the same as in any other code.

**The mental model is small.** A component is a function from props and state to UI. That single
conceptual unit is easier to teach than Angular's system of decorators, modules and dependency
injection.

**The ecosystem is the largest**, which matters disproportionately on a short deadline: for routing,
forms, server state or UI components there is a mature, well-documented option. This project uses
Redux Toolkit and Material UI, both first-tier in the React world.

**Hiring and long-term maintenance are easier**, which in a company project weighs as much as any
technical feature.

**Where it is not the best choice:** Angular remains more coherent for large organizations that
value having everything decided out of the box; Svelte produces smaller bundles and needs no virtual
DOM; and for a mostly static site, React is overkill.

For this case I would pick it regardless of the assignment: the flow — catalog with filters, cart,
checkout — maps well onto local component state plus a small global slice, which is where React is
most comfortable.

---

## 4. How would you organize your time over 2 days to deliver this assignment?

My approach, and what actually happened.

### The plan

**Day 1 — a working backend.** Environment and skeleton, the domain model with both inheritance
styles, repositories and search, product CRUD, JWT authentication, and orders. Swagger is published
at the end of day 1 — not for documentation's sake, but because **a published contract is what lets
the frontend be built without guessing field names.**

**Day 2 — frontend and delivery.** API layer and authentication, catalog with filters, cart,
checkout and history, closing the coverage gap, Docker, and the README.

### The two principles behind it

**Vertical before horizontal.** Every phase leaves something that can be run and tested, rather than
"all entities, then all repositories, then all services". If time runs out, what has been delivered
works.

**No phase closes without its tests passing.** Leaving tests until the end turns 80% coverage into a
race against the clock, writing tests that merely confirm what the code already does. Written
alongside the code, they find real defects instead.

### Reserve for integration

The time nobody plans for is integration trouble, and that is what actually consumes hours: a test
slice that does not load the project's configuration classes, a plugin that never runs the
integration classes and leaves the build green without having executed them, deleted resources
surviving in `target/` until a `clean`, or test classes sharing a container and overwriting each
other's data. None is hard in isolation; together they explain a large share of the effort.

So I reserve roughly 20% of the time unassigned. If it is not needed, it goes into polish; if it is,
it keeps the delay from eating the end of the delivery — which is exactly where the README and the
demo live.

### What gets cut if the deadline tightens

In this order: depth of the UI tests, visual polish, then optional functionality. Never backend
coverage, which is an explicit requirement, and never the end-to-end flow: a system you can walk
through completely proves more than one impeccable, isolated part.
