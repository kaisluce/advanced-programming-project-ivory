-- Fictional data for the stock tests. Removed first, so it can be loaded before each test.
delete from stock_items where id in (900001, 900002);
delete from stocks where id = 900001;
delete from batches where id in (900001, 900002);
delete from products where id = 900001;
delete from sites where id = 900001;

insert into sites (id, code, name, site_type, region_id, country_code, active, created_at, updated_at, version)
values (900001, 'TEST-STK-01', 'Test Pharmacy', 'PHARMACY', 1, 'FR', true, current_timestamp, current_timestamp, 0);

insert into products (id, official_code, name, thermosensitive, min_shelf_life_days, pack_size, active, created_at, updated_at, version)
values (900001, '9990000000301', 'Stock Test Product', false, 30, 1, true, current_timestamp, current_timestamp, 0);

-- LOT-B expires before LOT-A
insert into batches (id, batch_number, product_id, supplier_id, expiry_date, status, status_changed_at, created_at, updated_at, version)
values (900001, 'LOT-A', 900001, 1, current_date + 200, 'RELEASED', current_timestamp, current_timestamp, current_timestamp, 0),
       (900002, 'LOT-B', 900001, 1, current_date + 90, 'RELEASED', current_timestamp, current_timestamp, current_timestamp, 0);

insert into stocks (id, site_id, product_id, reorder_threshold, target_level, created_at, updated_at, version)
values (900001, 900001, 900001, 20, 100, current_timestamp, current_timestamp, 0);

-- Available: 40 for LOT-A, 30 for LOT-B
insert into stock_items (id, stock_id, batch_id, product_id, physical_quantity, reserved_quantity, created_at, updated_at, version)
values (900001, 900001, 900001, 900001, 50, 10, current_timestamp, current_timestamp, 0),
       (900002, 900001, 900002, 900001, 30, 0, current_timestamp, current_timestamp, 0);
