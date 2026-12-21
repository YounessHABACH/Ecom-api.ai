-- =============================================================================
-- Demo data for automated tests
-- -----------------------------------------------------------------------------
-- Loaded once per test run into the throwaway Testcontainers MySQL, right after
-- db/schema.sql (see testsupport.MySqlTestContainer). Never loaded into the dev DB.
--
-- * Ids start at 100 so they never collide with the seed rows of schema.sql.
-- * Tests must rely on these rows only, never on the seed rows.
-- * Every database test is rolled back, so each test starts from exactly this data.
-- * Stock values are what remains AFTER the orders below were placed.
-- =============================================================================
USE ecommerce_db;

-- -----------------------------------------------------------------------------
-- Categories
--   100  holds every test product
--   101  has no products, so it can be deleted
-- -----------------------------------------------------------------------------
INSERT INTO categories (id, name, slug, description, created_at, updated_at) VALUES
(100, 'Test Gadgets',        'test-gadgets',        'Holds every test product',     NOW(), NOW()),
(101, 'Test Empty Category', 'test-empty-category', 'No products: can be deleted',  NOW(), NOW());

-- -----------------------------------------------------------------------------
-- Products (all in category 100)
--   100  Test Mouse     active, 10 in stock   -> normal ordering
--   101  Test Keyboard  active,  3 in stock   -> insufficient-stock scenarios
--   102  Test Webcam    INACTIVE, 20 in stock -> "not available" scenarios
-- -----------------------------------------------------------------------------
INSERT INTO products (id, name, description, price, sku, stock_quantity, active, category_id, created_at, updated_at) VALUES
(100, 'Test Mouse',    'Plenty of stock',             24.99, 'TEST-MOU-100', 10, TRUE,  100, NOW(), NOW()),
(101, 'Test Keyboard', 'Low stock: only 3 left',      79.99, 'TEST-KEY-101',  3, TRUE,  100, NOW(), NOW()),
(102, 'Test Webcam',   'Inactive: cannot be ordered', 49.99, 'TEST-CAM-102', 20, FALSE, 100, NOW(), NOW());

-- -----------------------------------------------------------------------------
-- Customers
--   100  Alice  owns every test order -> cannot be deleted
--   101  Bob    has never ordered     -> can be deleted
-- -----------------------------------------------------------------------------
INSERT INTO customers (id, first_name, last_name, email, phone, address, created_at) VALUES
(100, 'Alice', 'Buyer',    'alice.buyer@test.example',  '+1-202-555-0100', '1 Test Street, Testville', NOW()),
(101, 'Bob',   'Newcomer', 'bob.newcomer@test.example', NULL,              NULL,                       NOW());

-- -----------------------------------------------------------------------------
-- Orders: one per status, all placed by Alice
--   order  status      item                 payment
--   100    PENDING     2 x Mouse    49.98   UPI          PENDING
--   101    CONFIRMED   1 x Keyboard 79.99   CREDIT_CARD  COMPLETED
--   102    PROCESSING  1 x Mouse    24.99   DEBIT_CARD   COMPLETED
--   103    SHIPPED     1 x Mouse    24.99   WALLET       COMPLETED
--   104    DELIVERED   1 x Mouse    24.99   NET_BANKING  COMPLETED
--   105    CANCELLED   1 x Keyboard 79.99   CREDIT_CARD  REFUNDED
-- -----------------------------------------------------------------------------
INSERT INTO orders (id, order_number, customer_id, status, total_amount, shipping_address, notes, created_at, updated_at) VALUES
(100, 'ORD-TEST0100', 100, 'PENDING',    49.98, '1 Test Street, Testville', 'Leave at the door', NOW(), NOW()),
(101, 'ORD-TEST0101', 100, 'CONFIRMED',  79.99, '1 Test Street, Testville', NULL,                NOW(), NOW()),
(102, 'ORD-TEST0102', 100, 'PROCESSING', 24.99, '1 Test Street, Testville', NULL,                NOW(), NOW()),
(103, 'ORD-TEST0103', 100, 'SHIPPED',    24.99, '1 Test Street, Testville', NULL,                NOW(), NOW()),
(104, 'ORD-TEST0104', 100, 'DELIVERED',  24.99, '1 Test Street, Testville', NULL,                NOW(), NOW()),
(105, 'ORD-TEST0105', 100, 'CANCELLED',  79.99, '1 Test Street, Testville', NULL,                NOW(), NOW());

INSERT INTO order_items (id, order_id, product_id, quantity, unit_price, subtotal) VALUES
(100, 100, 100, 2, 24.99, 49.98),
(101, 101, 101, 1, 79.99, 79.99),
(102, 102, 100, 1, 24.99, 24.99),
(103, 103, 100, 1, 24.99, 24.99),
(104, 104, 100, 1, 24.99, 24.99),
(105, 105, 101, 1, 79.99, 79.99);

INSERT INTO payments (id, order_id, payment_method, payment_status, amount, created_at) VALUES
(100, 100, 'UPI',         'PENDING',   49.98, NOW()),
(101, 101, 'CREDIT_CARD', 'COMPLETED', 79.99, NOW()),
(102, 102, 'DEBIT_CARD',  'COMPLETED', 24.99, NOW()),
(103, 103, 'WALLET',      'COMPLETED', 24.99, NOW()),
(104, 104, 'NET_BANKING', 'COMPLETED', 24.99, NOW()),
(105, 105, 'CREDIT_CARD', 'REFUNDED',  79.99, NOW());

-- -----------------------------------------------------------------------------
-- Reviews: Alice reviewed the Mouse twice (delivered to her by order 104)
--   100  older, 4 stars
--   101  newer, 5 stars
-- The Keyboard has no reviews, and Alice may not review it: it was never delivered.
-- -----------------------------------------------------------------------------
INSERT INTO reviews (id, product_id, customer_id, rating, comment, created_at) VALUES
(100, 100, 100, 4, 'Good mouse, a bit small',        '2026-01-10 09:00:00'),
(101, 100, 100, 5, 'Still working great months on',  '2026-06-15 18:30:00');
