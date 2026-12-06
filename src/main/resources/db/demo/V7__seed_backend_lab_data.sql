-- ==============================================================================
-- V7: Seed data for Spring Boot Backend Lab (350 records across 6 modules)
-- Database: PostgreSQL / Neon DB
-- ==============================================================================

DO $$
DECLARE
    i INT := 1;
    v_price DECIMAL(12, 2);
    v_quantity INT;
    v_subtotal DECIMAL(12, 2);
    v_tax DECIMAL(12, 2);
    v_total DECIMAL(12, 2);
    v_product_name VARCHAR(150);
    v_invoice_status VARCHAR(30);
    v_payment_status VARCHAR(30);

    first_names TEXT[] := ARRAY['Rahul', 'Amit', 'Priya', 'Sneha', 'Arjun', 'Ananya', 'Rohit', 'Neha', 'Karan', 'Pooja'];
    last_names TEXT[] := ARRAY['Sharma', 'Verma', 'Patel', 'Das', 'Singh', 'Roy', 'Kumar', 'Gupta', 'Rana', 'Sen'];
    product_names TEXT[] := ARRAY['Laptop', 'Mobile', 'Keyboard', 'Mouse', 'Monitor', 'Headphones', 'Tablet', 'Printer', 'Smart Watch', 'Webcam'];
    categories TEXT[] := ARRAY['Electronics', 'Accessories', 'Computers', 'Mobile', 'Office'];
    payment_methods TEXT[] := ARRAY['CASH', 'UPI', 'CARD', 'BANK_TRANSFER'];
    notification_channels TEXT[] := ARRAY['EMAIL', 'SMS', 'PUSH'];
BEGIN

    -- Only seed if database is empty
    IF (SELECT COUNT(*) FROM customers) > 0 THEN
        RAISE NOTICE 'Seed data already exists, skipping...';
        RETURN;
    END IF;

    -- ==========================================================================
    -- 1. CUSTOMERS: 50 RECORDS
    -- ==========================================================================
    FOR i IN 1..50 LOOP
        INSERT INTO customers (
            first_name,
            last_name,
            email,
            phone,
            status,
            created_at,
            updated_at
        ) VALUES (
            first_names[(i - 1) % 10 + 1],
            last_names[(i - 1) % 10 + 1],
            'customer' || i || '@example.com',
            '900000' || LPAD(i::text, 4, '0'),
            CASE WHEN (i % 10) = 0 THEN 'INACTIVE' ELSE 'ACTIVE' END,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL
        );
    END LOOP;

    -- ==========================================================================
    -- 2. PRODUCTS: 50 RECORDS
    -- ==========================================================================
    FOR i IN 1..50 LOOP
        INSERT INTO products (
            sku,
            name,
            description,
            category,
            price,
            stock_quantity,
            status,
            created_at,
            updated_at
        ) VALUES (
            'SKU-' || LPAD(i::text, 4, '0'),
            product_names[(i - 1) % 10 + 1] || ' Model ' || i,
            'Sample product description for product ' || i,
            categories[(i - 1) % 5 + 1],
            ROUND(500 + (i * 125.50), 2),
            10 + (i * 3),
            CASE
                WHEN (i % 12) = 0 THEN 'OUT_OF_STOCK'
                WHEN (i % 8) = 0 THEN 'DISCONTINUED'
                ELSE 'AVAILABLE'
            END,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL
        );
    END LOOP;

    -- ==========================================================================
    -- 3. APPOINTMENTS: 50 RECORDS
    -- ==========================================================================
    FOR i IN 1..50 LOOP
        INSERT INTO appointments (
            customer_id,
            title,
            notes,
            appointment_time,
            status,
            created_at,
            updated_at
        ) VALUES (
            i,
            'Customer Meeting ' || i,
            'Discussion regarding customer requirement ' || i,
            CURRENT_TIMESTAMP + ((i - 25) || ' days')::INTERVAL,
            CASE
                WHEN (i % 5) = 0 THEN 'COMPLETED'
                WHEN (i % 7) = 0 THEN 'CANCELLED'
                WHEN (i % 4) = 0 THEN 'RESCHEDULED'
                ELSE 'SCHEDULED'
            END,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL
        );
    END LOOP;

    -- ==========================================================================
    -- 4. INVOICES & 5. INVOICE ITEMS: 50 RECORDS EACH
    -- ==========================================================================
    FOR i IN 1..50 LOOP
        SELECT price, name
        INTO v_price, v_product_name
        FROM products
        WHERE id = i;

        v_quantity := (i % 5) + 1;
        v_subtotal := ROUND(v_price * v_quantity, 2);
        v_tax := ROUND(v_subtotal * 0.18, 2);
        v_total := v_subtotal + v_tax;

        v_invoice_status := CASE
            WHEN (i % 5) = 0 THEN 'PAID'
            WHEN (i % 5) = 1 THEN 'DRAFT'
            WHEN (i % 5) = 2 THEN 'SENT'
            WHEN (i % 5) = 3 THEN 'OVERDUE'
            ELSE 'CANCELLED'
        END;

        INSERT INTO invoices (
            invoice_number,
            customer_id,
            subtotal,
            tax,
            total_amount,
            status,
            due_date,
            created_at,
            updated_at
        ) VALUES (
            'INV-2026-' || LPAD(i::text, 4, '0'),
            i,
            v_subtotal,
            v_tax,
            v_total,
            v_invoice_status,
            (CURRENT_DATE + ((i - 25) || ' days')::INTERVAL)::DATE,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL
        );

        INSERT INTO invoice_items (
            invoice_id,
            product_id,
            product_name,
            unit_price,
            quantity,
            line_total,
            created_at,
            updated_at
        ) VALUES (
            i,
            i,
            v_product_name,
            v_price,
            v_quantity,
            v_subtotal,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL
        );
    END LOOP;

    -- ==========================================================================
    -- 6. PAYMENTS: 50 RECORDS
    -- ==========================================================================
    FOR i IN 1..50 LOOP
        SELECT total_amount, status
        INTO v_total, v_invoice_status
        FROM invoices
        WHERE id = i;

        v_payment_status := CASE
            WHEN (i % 5) = 0 THEN 'SUCCESS'
            WHEN (i % 5) = 1 THEN 'PENDING'
            WHEN (i % 5) = 2 THEN 'FAILED'
            ELSE 'SUCCESS'
        END;

        INSERT INTO payments (
            transaction_ref,
            invoice_id,
            amount,
            payment_method,
            status,
            payment_date,
            notes,
            created_at,
            updated_at
        ) VALUES (
            'TXN-2026-' || LPAD(i::text, 4, '0'),
            i,
            CASE
                WHEN v_payment_status = 'FAILED' THEN 0.00
                WHEN v_payment_status = 'PENDING' THEN ROUND(v_total / 2, 2)
                ELSE v_total
            END,
            payment_methods[(i - 1) % 4 + 1],
            v_payment_status,
            CURRENT_TIMESTAMP + ((i - 25) || ' days')::INTERVAL,
            'Sample payment transaction ' || i,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL
        );
    END LOOP;

    -- ==========================================================================
    -- 7. NOTIFICATIONS: 50 RECORDS
    -- ==========================================================================
    FOR i IN 1..50 LOOP
        INSERT INTO notifications (
            customer_id,
            recipient,
            channel,
            subject,
            content,
            status,
            sent_at,
            read_at,
            failure_reason,
            created_at,
            updated_at
        ) VALUES (
            i,
            'customer' || i || '@example.com',
            notification_channels[(i - 1) % 3 + 1],
            'Notification Subject ' || i,
            'Hello customer ' || i || ', this is a sample notification message.',
            CASE
                WHEN (i % 5) = 0 THEN 'FAILED'
                WHEN (i % 4) = 0 THEN 'PENDING'
                WHEN (i % 3) = 0 THEN 'READ'
                ELSE 'SENT'
            END,
            CASE WHEN (i % 4) = 0 THEN NULL ELSE CURRENT_TIMESTAMP END,
            CASE WHEN (i % 3) = 0 THEN CURRENT_TIMESTAMP ELSE NULL END,
            CASE WHEN (i % 5) = 0 THEN 'Sample delivery failure' ELSE NULL END,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL,
            CURRENT_TIMESTAMP - (50 - i || ' days')::INTERVAL
        );
    END LOOP;

END $$;
