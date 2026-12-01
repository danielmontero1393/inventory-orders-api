-- Sample data so the API has something to return in local development and demos.
INSERT INTO products (sku, name, description, price, stock_quantity, created_at, updated_at)
VALUES ('LAP-001', 'Laptop 14"', '14-inch laptop, 16 GB RAM, 512 GB SSD', 1299.00, 25, now(), now()),
       ('MON-001', 'Monitor 27"', '27-inch 4K monitor', 449.90, 40, now(), now()),
       ('KEY-001', 'Mechanical keyboard', 'Wireless mechanical keyboard', 119.50, 120, now(), now()),
       ('MOU-001', 'Wireless mouse', 'Ergonomic wireless mouse', 59.99, 200, now(), now()),
       ('HDS-001', 'Headset', 'Noise-cancelling headset', 189.00, 0, now(), now());

INSERT INTO customers (name, email, created_at)
VALUES ('Acme Retail', 'purchasing@acme-retail.example', now()),
       ('Northwind Traders', 'orders@northwind.example', now());
