-- =========================================================
-- SPRING BOOT BACKEND LAB
-- Sample Seed Data: 50 records per table
-- Database: MySQL 8.0+
-- Total: 350 records
-- =========================================================

DELIMITER $$

DROP PROCEDURE IF EXISTS seed_backend_lab_data$$

CREATE PROCEDURE seed_backend_lab_data()
BEGIN

    DECLARE i INT DEFAULT 1;
    DECLARE v_price DECIMAL(12,2);
    DECLARE v_quantity INT;
    DECLARE v_subtotal DECIMAL(12,2);
    DECLARE v_tax DECIMAL(12,2);
    DECLARE v_total DECIMAL(12,2);
    DECLARE v_product_name VARCHAR(150);
    DECLARE v_invoice_status VARCHAR(30);
    DECLARE v_payment_status VARCHAR(30);

    -- =====================================================
    -- 1. CUSTOMERS: 50 RECORDS
    -- =====================================================

    SET i = 1;

    WHILE i <= 50 DO

        INSERT INTO customers (
            first_name,
            last_name,
            email,
            phone,
            status
        )
        VALUES (
            ELT(MOD(i - 1, 10) + 1,
                'Rahul', 'Amit', 'Priya', 'Sneha',
                'Arjun', 'Ananya', 'Rohit', 'Neha',
                'Karan', 'Pooja'
            ),
            ELT(MOD(i - 1, 10) + 1,
                'Sharma', 'Verma', 'Patel', 'Das',
                'Singh', 'Roy', 'Kumar', 'Gupta',
                'Rana', 'Sen'
            ),
            CONCAT('customer', i, '@example.com'),
            CONCAT('900000', LPAD(i, 4, '0')),
            CASE
                WHEN MOD(i, 10) = 0 THEN 'INACTIVE'
                ELSE 'ACTIVE'
            END
        );

        SET i = i + 1;

    END WHILE;


    -- =====================================================
    -- 2. PRODUCTS: 50 RECORDS
    -- =====================================================

    SET i = 1;

    WHILE i <= 50 DO

        INSERT INTO products (
            sku,
            name,
            description,
            category,
            price,
            stock_quantity,
            status
        )
        VALUES (
            CONCAT('SKU-', LPAD(i, 4, '0')),
            CONCAT(
                ELT(MOD(i - 1, 10) + 1,
                    'Laptop', 'Mobile', 'Keyboard',
                    'Mouse', 'Monitor', 'Headphones',
                    'Tablet', 'Printer', 'Smart Watch',
                    'Webcam'
                ),
                ' Model ',
                i
            ),
            CONCAT('Sample product description for product ', i),
            ELT(MOD(i - 1, 5) + 1,
                'Electronics',
                'Accessories',
                'Computers',
                'Mobile',
                'Office'
            ),
            ROUND(500 + (i * 125.50), 2),
            10 + (i * 3),
            CASE
                WHEN MOD(i, 12) = 0 THEN 'OUT_OF_STOCK'
                WHEN MOD(i, 8) = 0 THEN 'DISCONTINUED'
                ELSE 'AVAILABLE'
            END
        );

        SET i = i + 1;

    END WHILE;


    -- =====================================================
    -- 3. APPOINTMENTS: 50 RECORDS
    -- =====================================================

    SET i = 1;

    WHILE i <= 50 DO

        INSERT INTO appointments (
            customer_id,
            title,
            notes,
            appointment_time,
            status
        )
        VALUES (
            i,
            CONCAT('Customer Meeting ', i),
            CONCAT('Discussion regarding customer requirement ', i),
            DATE_ADD(
                CURRENT_TIMESTAMP,
                INTERVAL (i - 25) DAY
            ),
            CASE
                WHEN MOD(i, 5) = 0 THEN 'COMPLETED'
                WHEN MOD(i, 7) = 0 THEN 'CANCELLED'
                WHEN MOD(i, 4) = 0 THEN 'RESCHEDULED'
                ELSE 'SCHEDULED'
            END
        );

        SET i = i + 1;

    END WHILE;


    -- =====================================================
    -- 4. INVOICES: 50 RECORDS
    -- =====================================================

    SET i = 1;

    WHILE i <= 50 DO

        SELECT price
        INTO v_price
        FROM products
        WHERE id = i;

        SET v_quantity = MOD(i, 5) + 1;

        SET v_subtotal = ROUND(v_price * v_quantity, 2);

        SET v_tax = ROUND(v_subtotal * 0.18, 2);

        SET v_total = v_subtotal + v_tax;

        SET v_invoice_status =
            CASE
                WHEN MOD(i, 5) = 0 THEN 'PAID'
                WHEN MOD(i, 5) = 1 THEN 'DRAFT'
                WHEN MOD(i, 5) = 2 THEN 'SENT'
                WHEN MOD(i, 5) = 3 THEN 'OVERDUE'
                ELSE 'CANCELLED'
            END;

        INSERT INTO invoices (
            invoice_number,
            customer_id,
            subtotal,
            tax,
            total_amount,
            status,
            due_date
        )
        VALUES (
            CONCAT('INV-2026-', LPAD(i, 4, '0')),
            i,
            v_subtotal,
            v_tax,
            v_total,
            v_invoice_status,
            DATE_ADD(CURRENT_DATE, INTERVAL (i - 25) DAY)
        );

        -- =================================================
        -- 5. INVOICE ITEMS: 50 RECORDS
        -- =================================================

        SELECT name
        INTO v_product_name
        FROM products
        WHERE id = i;

        INSERT INTO invoice_items (
            invoice_id,
            product_id,
            product_name,
            unit_price,
            quantity,
            line_total
        )
        VALUES (
            i,
            i,
            v_product_name,
            v_price,
            v_quantity,
            v_subtotal
        );

        SET i = i + 1;

    END WHILE;


    -- =====================================================
    -- 6. PAYMENTS: 50 RECORDS
    -- =====================================================

    SET i = 1;

    WHILE i <= 50 DO

        SELECT total_amount, status
        INTO v_total, v_invoice_status
        FROM invoices
        WHERE id = i;

        SET v_payment_status =
            CASE
                WHEN MOD(i, 5) = 0 THEN 'SUCCESS'
                WHEN MOD(i, 5) = 1 THEN 'PENDING'
                WHEN MOD(i, 5) = 2 THEN 'FAILED'
                ELSE 'SUCCESS'
            END;

        INSERT INTO payments (
            transaction_ref,
            invoice_id,
            amount,
            payment_method,
            status,
            payment_date,
            notes
        )
        VALUES (
            CONCAT('TXN-2026-', LPAD(i, 4, '0')),
            i,
            CASE
                WHEN v_payment_status = 'FAILED' THEN 0.00
                WHEN v_payment_status = 'PENDING' THEN ROUND(v_total / 2, 2)
                ELSE v_total
            END,
            ELT(MOD(i - 1, 4) + 1,
                'CASH',
                'UPI',
                'CARD',
                'BANK_TRANSFER'
            ),
            v_payment_status,
            DATE_ADD(
                CURRENT_TIMESTAMP,
                INTERVAL (i - 25) DAY
            ),
            CONCAT('Sample payment transaction ', i)
        );

        SET i = i + 1;

    END WHILE;


    -- =====================================================
    -- 7. NOTIFICATIONS: 50 RECORDS
    -- =====================================================

    SET i = 1;

    WHILE i <= 50 DO

        INSERT INTO notifications (
            customer_id,
            recipient,
            channel,
            subject,
            content,
            status,
            sent_at,
            read_at,
            failure_reason
        )
        VALUES (
            i,
            CONCAT('customer', i, '@example.com'),
            ELT(MOD(i - 1, 3) + 1,
                'EMAIL',
                'SMS',
                'PUSH'
            ),
            CONCAT('Notification Subject ', i),
            CONCAT(
                'Hello customer ',
                i,
                ', this is a sample notification message.'
            ),
            CASE
                WHEN MOD(i, 5) = 0 THEN 'FAILED'
                WHEN MOD(i, 4) = 0 THEN 'PENDING'
                WHEN MOD(i, 3) = 0 THEN 'READ'
                ELSE 'SENT'
            END,
            CASE
                WHEN MOD(i, 4) = 0 THEN NULL
                ELSE CURRENT_TIMESTAMP
            END,
            CASE
                WHEN MOD(i, 3) = 0 THEN CURRENT_TIMESTAMP
                ELSE NULL
            END,
            CASE
                WHEN MOD(i, 5) = 0
                THEN 'Sample delivery failure'
                ELSE NULL
            END
        );

        SET i = i + 1;

    END WHILE;

END$$

DELIMITER ;

-- =========================================================
-- EXECUTE SEED PROCEDURE
-- =========================================================

CALL seed_backend_lab_data();

-- Remove procedure after execution
DROP PROCEDURE IF EXISTS seed_backend_lab_data;
