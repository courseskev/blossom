package com.blossom.model;

import com.blossom.AbstractIntegrationTest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La herencia de dominio: Order abstracta con SINGLE_TABLE y discriminador.
 *
 * Verifica las tres cosas que distinguen esta herencia de un simple campo "tipo":
 * que Hibernate reconstruye el subtipo concreto al releer, que ambos subtipos
 * comparten la tabla "orders" distinguidos por order_type, y que el comportamiento
 * (calculateTotal) difiere por subtipo.
 */
class OrderInheritanceIT extends AbstractIntegrationTest {

    @PersistenceContext
    private EntityManager em;

    @Autowired
    private TransactionTemplate tx;

    @Autowired
    private JdbcTemplate jdbc;

    private User user;
    private Product product;

    @BeforeEach
    void setUp() {
        // Aislamiento: cada test parte de una tabla de ordenes vacia.
        jdbc.execute("delete from order_items");
        jdbc.execute("delete from orders");

        user = new User("herencia-" + System.nanoTime() + "@blossom.test", "$2a$10$hash", "Alan Turing");
        product = new Product("Producto", "desc", "books", new BigDecimal("20.00"), 50);
        tx.executeWithoutResult(status -> {
            em.persist(user);
            em.persist(product);
        });
    }

    private Long persistShipped(String address, String shippingCost, int quantity) {
        ShippedOrder order = new ShippedOrder(user, address, new BigDecimal(shippingCost));
        order.addItem(new OrderItem(product, quantity, new BigDecimal("20.00")));
        tx.executeWithoutResult(status -> em.persist(order));
        return order.getId();
    }

    private Long persistPickup(String location, int quantity) {
        PickupOrder order = new PickupOrder(user, location);
        order.addItem(new OrderItem(product, quantity, new BigDecimal("20.00")));
        tx.executeWithoutResult(status -> em.persist(order));
        return order.getId();
    }

    @Test
    void hibernateInstantiatesTheConcreteSubtypeOnPolymorphicQuery() {
        Long shippedId = persistShipped("Calle 1", "5.00", 1);
        Long pickupId = persistPickup("Tienda Centro", 1);

        // Tipo estatico Order: es Hibernate quien decide la clase concreta.
        List<Order> orders = tx.execute(status ->
                em.createQuery("select o from Order o order by o.id", Order.class).getResultList());

        assertThat(orders).hasSize(2);
        assertThat(orders).extracting(Order::getId).containsExactly(shippedId, pickupId);
        assertThat(orders.get(0)).isInstanceOf(ShippedOrder.class);
        assertThat(orders.get(1)).isInstanceOf(PickupOrder.class);

        // Y el estado propio de cada subtipo llega completo.
        assertThat(((ShippedOrder) orders.get(0)).getShippingAddress()).isEqualTo("Calle 1");
        assertThat(((PickupOrder) orders.get(1)).getPickupLocation()).isEqualTo("Tienda Centro");
    }

    @Test
    void bothSubtypesShareTheOrdersTableAndDifferByDiscriminator() {
        Long shippedId = persistShipped("Calle 2", "7.00", 1);
        Long pickupId = persistPickup("Tienda Sur", 1);

        List<Map<String, Object>> rows =
                jdbc.queryForList("select id, order_type from orders order by id");

        // Una sola tabla, sin tabla por subtipo.
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0)).containsEntry("id", shippedId).containsEntry("order_type", "SHIPPED");
        assertThat(rows.get(1)).containsEntry("id", pickupId).containsEntry("order_type", "PICKUP");

        // Las columnas de subtipo quedan nulas en la fila del otro subtipo.
        assertThat(jdbc.queryForObject(
                "select pickup_location from orders where id = ?", String.class, shippedId)).isNull();
        assertThat(jdbc.queryForObject(
                "select shipping_address from orders where id = ?", String.class, pickupId)).isNull();
    }

    @Test
    void shippingCostIsAddedToTheTotalOnlyForShippedOrders() {
        // Mismas lineas en ambas: 2 x 20.00 = 40.00 de subtotal.
        Long shippedId = persistShipped("Calle 3", "5.50", 2);
        Long pickupId = persistPickup("Tienda Este", 2);

        BigDecimal shippedTotal = tx.execute(status ->
                em.find(Order.class, shippedId).calculateTotal());
        BigDecimal pickupTotal = tx.execute(status ->
                em.find(Order.class, pickupId).calculateTotal());

        assertThat(shippedTotal).isEqualByComparingTo("45.50");
        assertThat(pickupTotal).isEqualByComparingTo("40.00");
    }

    @Test
    void exposesDeliveryTypeMatchingTheDiscriminatorValue() {
        Long shippedId = persistShipped("Calle 4", "3.00", 1);
        Long pickupId = persistPickup("Tienda Oeste", 1);

        // El enum que consumira el DTO coincide con lo que hay en la columna.
        DeliveryType shippedType = tx.execute(status -> em.find(Order.class, shippedId).getDeliveryType());
        DeliveryType pickupType = tx.execute(status -> em.find(Order.class, pickupId).getDeliveryType());

        assertThat(shippedType).isEqualTo(DeliveryType.SHIPPED);
        assertThat(pickupType).isEqualTo(DeliveryType.PICKUP);

        assertThat(jdbc.queryForObject("select order_type from orders where id = ?", String.class, shippedId))
                .isEqualTo(DeliveryType.SHIPPED.name());
        assertThat(jdbc.queryForObject("select order_type from orders where id = ?", String.class, pickupId))
                .isEqualTo(DeliveryType.PICKUP.name());
    }

    @Test
    void querySubtypeOnlyReturnsThatSubtype() {
        persistShipped("Calle 5", "4.00", 1);
        persistPickup("Tienda Centro", 1);

        // Consultar la subclase filtra por discriminador automaticamente.
        List<ShippedOrder> shipped = tx.execute(status ->
                em.createQuery("select s from ShippedOrder s", ShippedOrder.class).getResultList());

        assertThat(shipped).hasSize(1);
        assertThat(shipped.get(0).getShippingAddress()).isEqualTo("Calle 5");
    }

    @Test
    void userOrdersCollectionIsPolymorphic() {
        persistShipped("Calle 6", "6.00", 1);
        persistPickup("Tienda Centro", 1);

        List<Order> orders = tx.execute(status ->
                em.find(User.class, user.getId()).getOrders().stream().toList());

        assertThat(orders)
                .hasSize(2)
                .hasAtLeastOneElementOfType(ShippedOrder.class)
                .hasAtLeastOneElementOfType(PickupOrder.class);
    }
}
