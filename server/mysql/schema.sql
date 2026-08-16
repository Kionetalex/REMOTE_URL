-- Base Bread — MySQL (instalar datos en D: y ejecutar este script)
CREATE DATABASE IF NOT EXISTS base_bread
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE base_bread;

CREATE TABLE IF NOT EXISTS products (
    id              VARCHAR(36)  NOT NULL PRIMARY KEY,
    name            VARCHAR(255) NOT NULL,
    brand           VARCHAR(255) NOT NULL,
    image_url       TEXT,
    registered_at   BIGINT       NOT NULL,
    qty_sold        INT          NOT NULL DEFAULT 0,
    category        VARCHAR(255) NOT NULL,
    sku             VARCHAR(64)  NOT NULL,
    barcode         VARCHAR(64),
    stock_current   INT          NOT NULL,
    stock_min       INT          NOT NULL,
    sale_price      DOUBLE       NOT NULL,
    created_at      BIGINT       NOT NULL,
    updated_at      BIGINT       NOT NULL,
    deleted_at      BIGINT,
    UNIQUE KEY uq_products_sku (sku),
    KEY idx_products_updated (updated_at),
    KEY idx_products_barcode (barcode)
);

CREATE TABLE IF NOT EXISTS suppliers (
    id            VARCHAR(36)  NOT NULL PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    contact_name  VARCHAR(255),
    phone         VARCHAR(64),
    email         VARCHAR(255),
    created_at    BIGINT       NOT NULL,
    updated_at    BIGINT       NOT NULL,
    UNIQUE KEY uq_suppliers_name (name),
    KEY idx_suppliers_updated (updated_at)
);

CREATE TABLE IF NOT EXISTS product_supplier_prices (
    id             VARCHAR(36) NOT NULL PRIMARY KEY,
    product_id     VARCHAR(36) NOT NULL,
    supplier_id    VARCHAR(36) NOT NULL,
    purchase_price DOUBLE      NOT NULL,
    currency       VARCHAR(8)  NOT NULL DEFAULT 'USD',
    updated_at     BIGINT      NOT NULL,
    UNIQUE KEY uq_psp_product_supplier (product_id, supplier_id),
    KEY idx_psp_updated (updated_at),
    CONSTRAINT fk_psp_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE,
    CONSTRAINT fk_psp_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS sales_records (
    id          VARCHAR(36) NOT NULL PRIMARY KEY,
    product_id  VARCHAR(36) NOT NULL,
    quantity    INT         NOT NULL,
    unit_price  DOUBLE      NOT NULL,
    sold_at     BIGINT      NOT NULL,
    KEY idx_sales_product (product_id),
    KEY idx_sales_sold_at (sold_at),
    CONSTRAINT fk_sales_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE
);
