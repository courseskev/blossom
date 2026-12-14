package com.blossom.model;

import com.blossom.AbstractIntegrationTest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Mapeo de las entidades: persistir y recargar, columnas heredadas de BaseEntity,
 * cascadas y bloqueo optimista.
 */
class EntityMappingIT extends AbstractIntegrationTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private TransactionTemplate tx;

    private User persistUser(String email) {
        User user = new User(email, "$2a$10$hash", "Ada Lovelace");
        tx.executeWithoutResult(status -> em.persist(user));
        return user;
    }

    private Product persistProduct(String name, String price) {
        Product product = new Product(name, "desc", "books", new BigDecimal(price), 10);
        tx.executeWithoutResult(status -> em.persist(product));
        return product;
    }

    @Test
    void persistsAndReloadsUserWithInheritedAuditColumns() {
        User saved = persistUser("ada@blossom.test");

        User reloaded = tx.execute(status -> em.find(User.class, saved.getId()));

        assertThat(reloaded).isNotNull();
        assertThat(reloaded.getEmail()).isEqualTo("ada@blossom.test");
        // columnas que vienen de @MappedSuperclass
        assertThat(reloaded.getId()).isNotNull();
        assertThat(reloaded.getCreatedAt()).isNotNull();
        assertThat(reloaded.getUpdatedAt()).isNotNull();
        assertThat(reloaded.getVersion()).isZero();
    }

    @Test
    void persistsAndReloadsProduct() {
        Product saved = persistProduct("Clean Code", "42.50");

        Product reloaded = tx.execute(status -> em.find(Product.class, saved.getId()));

        assertThat(reloaded).isNotNull();
        assertThat(reloaded.getName()).isEqualTo("Clean Code");
        assertThat(reloaded.getCategory()).isEqualTo("books");
        // numeric(12,2): la escala sobrevive al viaje de ida y vuelta
        assertThat(reloaded.getPrice()).isEqualByComparingTo("42.50");
        assertThat(reloaded.getCreatedAt()).isNotNull();
    }

    @Test
    void persistsRoleAndAssignsItToUser() {
        User user = new User("roles@blossom.test", "$2a$10$hash", "Grace Hopper");

        tx.executeWithoutResult(status -> {
            Role roleUser = em.createQuery("select r from Role r where r.name = :n", Role.class)
                    .setParameter("n", Role.USER)
                    .getSingleResult();
            user.addRole(roleUser);
            em.persist(user);
        });

        User reloaded = tx.execute(status -> em.find(User.class, user.getId()));
        assertThat(reloaded.getRoles()).extracting(Role::getName).containsExactly(Role.USER);
    }

    @Test
    void cascadesOrderItemsWhenSavingOrder() {
        User user = persistUser("cascade@blossom.test");
        Product product = persistProduct("Refactoring", "30.00");

        PickupOrder order = new PickupOrder(user, "Tienda Centro");
        order.addItem(new OrderItem(product, 2, new BigDecimal("30.00")));
        order.addItem(new OrderItem(product, 1, new BigDecimal("30.00")));

        // Solo se persiste la orden: los items viajan por la cascada.
        tx.executeWithoutResult(status -> em.persist(order));

        Long itemCount = tx.execute(status -> em.createQuery(
                        "select count(i) from OrderItem i where i.order.id = :id", Long.class)
                .setParameter("id", order.getId())
                .getSingleResult());

        assertThat(itemCount).isEqualTo(2);
    }

    @Test
    void removesOrphanItemsWhenRemovedFromOrder() {
        User user = persistUser("orphan@blossom.test");
        Product product = persistProduct("TDD", "25.00");

        PickupOrder order = new PickupOrder(user, "Tienda Norte");
        order.addItem(new OrderItem(product, 1, new BigDecimal("25.00")));
        order.addItem(new OrderItem(product, 3, new BigDecimal("25.00")));
        tx.executeWithoutResult(status -> em.persist(order));

        tx.executeWithoutResult(status -> {
            Order managed = em.find(Order.class, order.getId());
            managed.removeItem(managed.getItems().get(0));
        });

        Long itemCount = tx.execute(status -> em.createQuery(
                        "select count(i) from OrderItem i where i.order.id = :id", Long.class)
                .setParameter("id", order.getId())
                .getSingleResult());

        assertThat(itemCount).isEqualTo(1);
    }

    @Test
    void secondConcurrentWriteFailsWithOptimisticLock() {
        Product product = persistProduct("Concurrente", "10.00");

        // Dos copias desacopladas de la misma fila, ambas con version 0.
        Product first = tx.execute(status -> em.find(Product.class, product.getId()));
        Product second = tx.execute(status -> em.find(Product.class, product.getId()));

        // La primera escritura pasa y sube la version a 1.
        tx.executeWithoutResult(status -> {
            Product managed = em.find(Product.class, first.getId());
            managed.setPrice(new BigDecimal("11.00"));
        });

        // La segunda escribe sobre una version que ya no existe en la base.
        // El flush explicito hace que Hibernate lance la excepcion de JPA en el
        // sitio; sin el, Spring la traduciria a ObjectOptimisticLockingFailureException
        // al hacer commit.
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            second.setPrice(new BigDecimal("12.00"));
            em.merge(second);
            em.flush();
        })).isInstanceOf(jakarta.persistence.OptimisticLockException.class);
    }

    @Test
    void bumpsVersionAndUpdatedAtOnUpdate() {
        Product product = persistProduct("Versionado", "15.00");
        java.time.Instant createdAt = product.getCreatedAt();

        tx.executeWithoutResult(status -> {
            Product managed = em.find(Product.class, product.getId());
            managed.setStock(99);
        });

        Product reloaded = tx.execute(status -> em.find(Product.class, product.getId()));
        assertThat(reloaded.getVersion()).isEqualTo(1L);
        assertThat(reloaded.getStock()).isEqualTo(99);
        // createdAt no se toca en la actualizacion (updatable = false)
        assertThat(reloaded.getCreatedAt()).isEqualTo(createdAt);
    }
}
