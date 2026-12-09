-- The base price and recurring surcharges are monthly and stored in euro cents.
-- Configurable values without a price row have no surcharge.

INSERT INTO cpq_product (id, code, name, description, base_price, isparent__)
VALUES ('product-1', 'BUSINESS_INTERNET', 'Business Internet',
        'Dedicated internet connectivity for businesses', 5000, '0')
ON CONFLICT (id) DO NOTHING;

INSERT INTO cpq_product_item (id, product_id, code, name, allowed_values, mandatory, isparent__)
VALUES
    ('item-1', 'product-1', 'TECHNOLOGY', 'Technology', '["FTTH", "FTTO"]', '1', '0'),
    ('item-2', 'product-1', 'BANDWIDTH', 'Bandwidth', '["100M", "1G", "10G"]', '1', '0'),
    ('item-3', 'product-1', 'SLA', 'Service level', '["BRONZE", "SILVER", "GOLD"]', '1', '0'),
    ('item-4', 'product-1', 'BACKUP', 'Backup connection', '["true", "false"]', '0', '0')
ON CONFLICT (id) DO NOTHING;

INSERT INTO cpq_product_item_price (id, product_item_id, item_value, amount, charge_type, isparent__)
VALUES
    ('price-1', 'item-2', '1G', 3000, 'RECURRING', '0'),
    ('price-2', 'item-2', '10G', 10000, 'RECURRING', '0'),
    ('price-3', 'item-3', 'SILVER', 2000, 'RECURRING', '0'),
    ('price-4', 'item-3', 'GOLD', 5000, 'RECURRING', '0'),
    ('price-5', 'item-4', 'true', 4000, 'RECURRING', '0')
ON CONFLICT (id) DO NOTHING;

INSERT INTO cpq_discount (id, name, discount_type, discount_value, isparent__)
VALUES
    ('NEW_CUSTOMER', 'New customer discount', 'PERCENTAGE', 1000, '0'),
    ('PROMO_2026', 'Promotional discount', 'FIXED', 2000, '0')
ON CONFLICT (id) DO NOTHING;
