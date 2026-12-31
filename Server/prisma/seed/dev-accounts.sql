-- =====================================================================
-- DEVELOPMENT ONLY - fictional accounts to try the sign-in (ADR 0001).
-- Never run this file on a deployed database: the password below is public.
--
-- Run from Server/, after the migrations:   npm run db:seed
--
-- Password of every account that has one:   Solvana-Dev-2026
--
--   E-mail                          Role              Sign-in expected
--   admin@supplychain.example       ADMIN             yes
--   planner@supplychain.example     REGIONAL_PLANNER  yes
--   pharmacist@supplychain.example  PHARMACIST        yes
--   quality@supplychain.example     QUALITY_OFFICER   yes
--   partner@supplychain.example     PARTNER           yes
--   pending@supplychain.example     PHARMACIST        no: PENDING, no password yet
--   inactive@supplychain.example    QUALITY_OFFICER   no: INACTIVE
--   locked@supplychain.example      PHARMACIST        no: locked for 24 h after the seed
--
-- Can be run again at any time: it puts these accounts back in the state above
-- (failure counts, lock, password) and leaves every other row alone.
-- Hashes: bcrypt, cost 12, one salt per account (SEC-01), with the {bcrypt}
-- prefix read by DelegatingPasswordEncoder.
-- =====================================================================

BEGIN;

-- ck_users_scope: a planner needs a region, a pharmacist a site, a partner a supplier.
INSERT INTO regions (code, name, country_code)
VALUES ('DEV-REGION', 'Development region', 'FR')
ON CONFLICT (code) DO NOTHING;

INSERT INTO sites (code, name, site_type, region_id, address_line, postal_code, city, country_code)
SELECT s.code, s.name, s.site_type, r.id, s.address_line, '00000', 'Devville', 'FR'
FROM (VALUES
    ('DEV-CENTER',   'Development distribution center', 'DISTRIBUTION_CENTER', '1 Example Street'),
    ('DEV-PHARMACY', 'Development pharmacy',            'PHARMACY',            '2 Example Street')
) AS s (code, name, site_type, address_line)
JOIN regions r ON r.code = 'DEV-REGION'
ON CONFLICT (code) DO NOTHING;

INSERT INTO distribution_centers (site_id, capacity_pallets, cold_storage)
SELECT id, 100, true FROM sites WHERE code = 'DEV-CENTER'
ON CONFLICT (site_id) DO NOTHING;

INSERT INTO client_sites (site_id, default_center_id)
SELECT p.id, c.id FROM sites p JOIN sites c ON c.code = 'DEV-CENTER' WHERE p.code = 'DEV-PHARMACY'
ON CONFLICT (site_id) DO NOTHING;

UPDATE regions SET main_center_id = (SELECT id FROM sites WHERE code = 'DEV-CENTER')
WHERE code = 'DEV-REGION' AND main_center_id IS NULL;

INSERT INTO suppliers (code, name, country_code, contact_email)
VALUES ('DEV-SUPPLIER', 'Development supplier', 'FR', 'contact@supplier.example')
ON CONFLICT (code) DO NOTHING;

INSERT INTO users (email, first_name, last_name, role, status, password_hash, password_changed_at,
                   site_id, region_id, supplier_id,
                   failed_login_count, last_failed_login_at, locked_until,
                   deactivated_at, deactivation_reason)
SELECT a.email, a.first_name, a.last_name, a.role, a.status, a.password_hash,
       CASE WHEN a.password_hash IS NOT NULL THEN now() END,
       CASE WHEN a.role = 'PHARMACIST'       THEN (SELECT id FROM sites     WHERE code = 'DEV-PHARMACY') END,
       CASE WHEN a.role = 'REGIONAL_PLANNER' THEN (SELECT id FROM regions   WHERE code = 'DEV-REGION')   END,
       CASE WHEN a.role = 'PARTNER'          THEN (SELECT id FROM suppliers WHERE code = 'DEV-SUPPLIER') END,
       CASE WHEN a.locked THEN 5 ELSE 0 END,
       CASE WHEN a.locked THEN now() END,
       CASE WHEN a.locked THEN now() + interval '24 hours' END,
       CASE WHEN a.status = 'INACTIVE' THEN now() END,
       CASE WHEN a.status = 'INACTIVE' THEN 'Development data: deactivated account' END
FROM (VALUES
    ('admin@supplychain.example',      'Alice',  'Admin',      'ADMIN',            'ACTIVE',   false, '{bcrypt}$2y$12$wG1rIPHoJYZ1J32vzA.teOTRmWneNvTIwPm5omR6dym3vqshkJlT2'),
    ('planner@supplychain.example',    'Paul',   'Planner',    'REGIONAL_PLANNER', 'ACTIVE',   false, '{bcrypt}$2y$12$Vmn9mwsJoqoSmWUoUMkqbuGwI2rC8oL7nj9tAaTkCdtYz0mxxJz2O'),
    ('pharmacist@supplychain.example', 'Fiona',  'Pharmacist', 'PHARMACIST',       'ACTIVE',   false, '{bcrypt}$2y$12$5q6LEXJ9xYtQ5auBfsKvhuL6Hlaco7rJETX8rtw1en3nP5PziBgUS'),
    ('quality@supplychain.example',    'Quentin','Quality',    'QUALITY_OFFICER',  'ACTIVE',   false, '{bcrypt}$2y$12$6U7cqGoT6EQ5SGk73QZ/SObfzXdDP4a3qdyxkj5vscmuMhCmRVgri'),
    ('partner@supplychain.example',    'Petra',  'Partner',    'PARTNER',          'ACTIVE',   false, '{bcrypt}$2y$12$qGHmEB0/Abi40xFfTEifQeHTrRDdUDbX3xuGAACyAV5nw3Ks0eHnq'),
    ('pending@supplychain.example',    'Penny',  'Pending',    'PHARMACIST',       'PENDING',  false, NULL),
    ('inactive@supplychain.example',   'Ivan',   'Inactive',   'QUALITY_OFFICER',  'INACTIVE', false, '{bcrypt}$2y$12$.f4WxPXefuL4VwpWOaXWiuersCUWyyxY4oTxsAEnIXHk5kvMyS2ES'),
    ('locked@supplychain.example',     'Leo',    'Locked',     'PHARMACIST',       'ACTIVE',   true,  '{bcrypt}$2y$12$BWUfucEvGKr6FUGwix3BKe.nrw1WTTI3YA/ahCIhd5zOIKUdeiWlC')
) AS a (email, first_name, last_name, role, status, locked, password_hash)
ON CONFLICT (lower(email)) DO UPDATE SET
    first_name           = EXCLUDED.first_name,
    last_name            = EXCLUDED.last_name,
    role                 = EXCLUDED.role,
    status               = EXCLUDED.status,
    password_hash        = EXCLUDED.password_hash,
    password_changed_at  = EXCLUDED.password_changed_at,
    site_id              = EXCLUDED.site_id,
    region_id            = EXCLUDED.region_id,
    supplier_id          = EXCLUDED.supplier_id,
    failed_login_count   = EXCLUDED.failed_login_count,
    last_failed_login_at = EXCLUDED.last_failed_login_at,
    locked_until         = EXCLUDED.locked_until,
    deactivated_at       = EXCLUDED.deactivated_at,
    deactivation_reason  = EXCLUDED.deactivation_reason,
    updated_at           = now(),
    version              = users.version + 1;

COMMIT;
