-- FreshMart tables. The application runs this at every start; existing tables are left alone.
CREATE TABLE IF NOT EXISTS administrators (
    username       VARCHAR(50)   PRIMARY KEY,
    full_name      VARCHAR(150)  NOT NULL,
    password_hash  VARCHAR(255)  NOT NULL,
    position       INT           NOT NULL
);

CREATE TABLE IF NOT EXISTS customers (
    nic              VARCHAR(12)   PRIMARY KEY,
    full_name        VARCHAR(150)  NOT NULL,
    password_hash    VARCHAR(255)  NOT NULL,
    contact_number   VARCHAR(20)   NOT NULL,
    delivery_address VARCHAR(500)  NOT NULL,
    email            VARCHAR(255)  NOT NULL UNIQUE,
    position         INT           NOT NULL
);

CREATE TABLE IF NOT EXISTS products (
    product_id       VARCHAR(12)    PRIMARY KEY,
    name             VARCHAR(200)   NOT NULL,
    category         VARCHAR(30)    NOT NULL,
    unit_price       DECIMAL(12,2)  NOT NULL CHECK (unit_price > 0),
    stock_quantity   INT            NOT NULL CHECK (stock_quantity >= 0),
    status_override  VARCHAR(20)    NULL,
    image_path       VARCHAR(500)   NULL,
    position         INT            NOT NULL
);

CREATE TABLE IF NOT EXISTS orders (
    order_id          VARCHAR(20)    PRIMARY KEY,
    customer_nic      VARCHAR(12)    NOT NULL,
    order_date        DATETIME(6)    NOT NULL,
    delivery_date     DATE           NOT NULL,
    delivery_slot     VARCHAR(20)    NOT NULL,
    status            VARCHAR(20)    NOT NULL,
    product_total     DECIMAL(14,2)  NOT NULL,
    discount_applied  BOOLEAN        NOT NULL,
    discount_total    DECIMAL(14,2)  NOT NULL,
    delivery_fee      DECIMAL(14,2)  NOT NULL,
    tax_total         DECIMAL(14,2)  NOT NULL,
    final_amount      DECIMAL(14,2)  NOT NULL,
    position          INT            NOT NULL,
    FOREIGN KEY (customer_nic) REFERENCES customers (nic)
);

-- product_id has no foreign key on purpose: a removed product must stay on past orders.
CREATE TABLE IF NOT EXISTS order_items (
    order_id      VARCHAR(20)    NOT NULL,
    line_no       INT            NOT NULL,
    product_id    VARCHAR(12)    NOT NULL,
    product_name  VARCHAR(200)   NOT NULL,
    category      VARCHAR(30)    NOT NULL,
    unit_price    DECIMAL(12,2)  NOT NULL,
    quantity      INT            NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_id, line_no),
    FOREIGN KEY (order_id) REFERENCES orders (order_id)
);

CREATE TABLE IF NOT EXISTS bill_charges (
    order_id       VARCHAR(20)    NOT NULL,
    category       VARCHAR(30)    NOT NULL,
    subtotal       DECIMAL(14,2)  NOT NULL,
    discount       DECIMAL(14,2)  NOT NULL,
    tax            DECIMAL(14,2)  NOT NULL,
    discount_rate  DECIMAL(6,4)   NOT NULL,
    tax_rate       DECIMAL(6,4)   NOT NULL,
    PRIMARY KEY (order_id, category),
    FOREIGN KEY (order_id) REFERENCES orders (order_id)
);

-- Customer details are copied here so an invoice never changes. Items and totals are the order's own.
CREATE TABLE IF NOT EXISTS invoices (
    invoice_number    VARCHAR(20)   PRIMARY KEY,
    order_id          VARCHAR(20)   NOT NULL UNIQUE,
    issued_at         DATETIME(6)   NOT NULL,
    customer_nic      VARCHAR(12)   NOT NULL,
    customer_name     VARCHAR(150)  NOT NULL,
    contact_number    VARCHAR(20)   NOT NULL,
    delivery_address  VARCHAR(500)  NOT NULL,
    email             VARCHAR(255)  NOT NULL,
    delivery_date     DATE          NOT NULL,
    delivery_slot     VARCHAR(20)   NOT NULL,
    position          INT           NOT NULL,
    FOREIGN KEY (order_id) REFERENCES orders (order_id)
);

CREATE TABLE IF NOT EXISTS notifications (
    position      INT           PRIMARY KEY,
    customer_nic  VARCHAR(12)   NOT NULL,
    order_id      VARCHAR(20)   NOT NULL,
    status        VARCHAR(20)   NOT NULL,
    message       VARCHAR(500)  NOT NULL,
    created_at    DATETIME(6)   NOT NULL,
    FOREIGN KEY (order_id) REFERENCES orders (order_id)
);

CREATE TABLE IF NOT EXISTS counters (
    name   VARCHAR(20)  PRIMARY KEY,
    value  INT          NOT NULL
);
