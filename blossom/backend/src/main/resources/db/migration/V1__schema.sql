-- Esquema inicial. ddl-auto esta en "validate": Hibernate no crea nada,
-- solo comprueba que el mapeo coincide con lo que define esta migracion.

create table roles (
    id         bigserial    primary key,
    name       varchar(50)  not null unique,
    created_at timestamptz  not null,
    updated_at timestamptz  not null,
    version    bigint       not null
);

create table users (
    id            bigserial     primary key,
    email         varchar(180)  not null unique,
    password_hash varchar(255)  not null,
    full_name     varchar(150)  not null,
    created_at    timestamptz   not null,
    updated_at    timestamptz   not null,
    version       bigint        not null
);

create table user_roles (
    user_id bigint not null references users (id) on delete cascade,
    role_id bigint not null references roles (id),
    primary key (user_id, role_id)
);

create table products (
    id          bigserial      primary key,
    name        varchar(150)   not null,
    description text,
    category    varchar(80)    not null,
    price       numeric(12, 2) not null,
    stock       integer        not null,
    created_at  timestamptz    not null,
    updated_at  timestamptz    not null,
    version     bigint         not null
);

-- Indices que sostienen la busqueda del catalogo: nombre parcial, categoria
-- y rango de precio.
create index idx_products_category on products (category);
create index idx_products_price    on products (price);
create index idx_products_name     on products (lower(name));

-- Herencia SINGLE_TABLE: Order, ShippedOrder y PickupOrder comparten esta tabla.
-- order_type es el discriminador. Las columnas de subtipo son nullable porque
-- solo aplican a uno de los dos; su obligatoriedad se exige en el modelo y en los
-- DTO de entrada, no aqui.
create table orders (
    id         bigserial    primary key,
    order_type varchar(31)  not null,
    user_id    bigint       not null references users (id),
    status     varchar(30)  not null,
    created_at timestamptz  not null,
    updated_at timestamptz  not null,
    version    bigint       not null,

    -- solo SHIPPED
    shipping_address varchar(300),
    shipping_cost    numeric(12, 2),
    tracking_number  varchar(80),

    -- solo PICKUP
    pickup_location  varchar(200),

    constraint chk_orders_type check (order_type in ('SHIPPED', 'PICKUP'))
);

create index idx_orders_user on orders (user_id);

create table order_items (
    id         bigserial      primary key,
    order_id   bigint         not null references orders (id) on delete cascade,
    product_id bigint         not null references products (id),
    quantity   integer        not null check (quantity > 0),
    unit_price numeric(12, 2) not null,
    created_at timestamptz    not null,
    updated_at timestamptz    not null,
    version    bigint         not null
);

create index idx_order_items_order on order_items (order_id);

insert into roles (name, created_at, updated_at, version)
values ('ROLE_USER',  now(), now(), 0),
       ('ROLE_ADMIN', now(), now(), 0);
