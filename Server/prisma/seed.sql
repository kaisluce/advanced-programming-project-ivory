-- =====================================================================
-- Mock data for stock visibility (UC14, EF-STK-01..06) - development only.
--
-- Covers: regions, sites (3 distribution centres, 6 client sites, 1 online channel),
-- suppliers, products, batches, stocks, stock items and the movement ledger.
-- Dates are relative to the day the script runs, so "near expiry" / "expired" stay true.
--
-- Run (from Server/):
--   docker exec -i postgres-dev-adv-prog psql -U supplychain -d supplychain \
--     -v ON_ERROR_STOP=1 < prisma/seed.sql
--
-- Not re-runnable: it refuses to run twice. To start over: npm run db:reset, then run it again.
-- No accounts or passwords: authentication is handled elsewhere (Firebase). A single technical
-- user (seed.author@solvana.test) exists only because a movement needs an author (PH-03).
--
-- Scenarios covered (to test the stock view):
--   * several batches of one product in one site, FEFO order
--   * near-expiry batches (<= 30 days: MEDIUM, <= 7 days: HIGH), expired batches
--   * QUARANTINED and RECALLED batches (available quantity = 0, RG-03)
--   * reserved quantities (available = physical - reserved)
--   * stocks under their reorder threshold, and stocks with no batch at all (stock-out)
--   * cold products (2-8 C) absent from the Toulouse centre (no cold storage, RG-02)
--   * an inactive product that still has stock
--   * fresh data (last movement a few minutes ago) and stale data (days ago), EF-STK-05
--   * batches not in stock anywhere yet
-- =====================================================================

BEGIN;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM regions WHERE code = 'IDF') THEN
        RAISE EXCEPTION 'Seed data already present (region IDF found). Run npm run db:reset first.';
    END IF;
END $$;

-- ---------------------------------------------------------------------
-- 1. Regions, sites, centres
-- ---------------------------------------------------------------------
INSERT INTO regions (code, name, country_code) VALUES
    ('IDF', 'Île-de-France',        'FR'),
    ('ARA', 'Auvergne-Rhône-Alpes', 'FR'),
    ('OCC', 'Occitanie',            'FR');

INSERT INTO sites (code, name, site_type, region_id, address_line, postal_code, city, country_code)
SELECT v.code, v.name, v.site_type, r.id, v.address_line, v.postal_code, v.city, 'FR'
FROM (VALUES
    ('DC-PAR',    'Centre de distribution Paris Nord', 'DISTRIBUTION_CENTER', 'IDF', '12 rue de la Logistique',   '93200', 'Saint-Denis'),
    ('DC-LYO',    'Centre de distribution Lyon Est',   'DISTRIBUTION_CENTER', 'ARA', '45 avenue du Rhône',        '69800', 'Saint-Priest'),
    ('DC-TLS',    'Centre de distribution Toulouse',   'DISTRIBUTION_CENTER', 'OCC', '8 chemin des Entrepôts',    '31120', 'Portet-sur-Garonne'),
    ('PH-PAR-01', 'Pharmacie Bastille',                'PHARMACY',            'IDF', '5 rue de la Roquette',      '75011', 'Paris'),
    ('PH-PAR-02', 'Pharmacie Montmartre',              'PHARMACY',            'IDF', '23 rue des Abbesses',       '75018', 'Paris'),
    ('HO-PAR-01', 'Hôpital Saint-Louis',               'HOSPITAL',            'IDF', '1 avenue Claude Vellefaux', '75010', 'Paris'),
    ('PH-LYO-01', 'Pharmacie Part-Dieu',               'PHARMACY',            'ARA', '10 rue de Bonnel',          '69003', 'Lyon'),
    ('HO-LYO-01', 'Hôpital Édouard Herriot',           'HOSPITAL',            'ARA', '5 place d''Arsonval',       '69003', 'Lyon'),
    ('PH-TLS-01', 'Pharmacie Capitole',                'PHARMACY',            'OCC', '3 place du Capitole',       '31000', 'Toulouse'),
    ('ONLINE-FR', 'Canal en ligne France',             'ONLINE',              'IDF', NULL::text,                  NULL::text, NULL::text)
) AS v(code, name, site_type, region_code, address_line, postal_code, city)
JOIN regions r ON r.code = v.region_code;

INSERT INTO distribution_centers (site_id, capacity_pallets, cold_storage)
SELECT s.id, v.capacity, v.cold
FROM (VALUES ('DC-PAR', 2000, true), ('DC-LYO', 1500, true), ('DC-TLS', 1000, false)) AS v(code, capacity, cold)
JOIN sites s ON s.code = v.code;

INSERT INTO client_sites (site_id, default_center_id)
SELECT s.id, d.id
FROM (VALUES
    ('PH-PAR-01', 'DC-PAR'), ('PH-PAR-02', 'DC-PAR'), ('HO-PAR-01', 'DC-PAR'), ('ONLINE-FR', 'DC-PAR'),
    ('PH-LYO-01', 'DC-LYO'), ('HO-LYO-01', 'DC-LYO'), ('PH-TLS-01', 'DC-TLS')
) AS v(code, center_code)
JOIN sites s ON s.code = v.code
JOIN sites d ON d.code = v.center_code;

UPDATE regions r
SET main_center_id = s.id
FROM (VALUES ('IDF', 'DC-PAR'), ('ARA', 'DC-LYO'), ('OCC', 'DC-TLS')) AS v(region_code, center_code)
JOIN sites s ON s.code = v.center_code
WHERE r.code = v.region_code;

-- ---------------------------------------------------------------------
-- 2. Suppliers and the technical author of the movements
-- ---------------------------------------------------------------------
INSERT INTO suppliers (code, name, country_code, contact_email, contact_phone) VALUES
    ('SUP-001', 'Pharmalab France',     'FR', 'contact@pharmalab.example',   '+33 1 00 00 00 01'),
    ('SUP-002', 'BioNova Biologics',    'DE', 'contact@bionova.example',     '+49 30 0000 0002'),
    ('SUP-003', 'MediSupply Europe',    'BE', 'contact@medisupply.example',  '+32 2 000 00 03'),
    ('SUP-004', 'CryoPharma Logistics', 'FR', 'contact@cryopharma.example',  '+33 4 00 00 00 04');

INSERT INTO users (email, first_name, last_name, role, status)
VALUES ('seed.author@solvana.test', 'Seed', 'Author', 'ADMIN', 'ACTIVE');

-- ---------------------------------------------------------------------
-- 3. Products (base_reorder / base_target are scaled per site type below)
-- ---------------------------------------------------------------------
CREATE TEMP TABLE seed_products (
    key text PRIMARY KEY, official_code varchar(14), name text, description text,
    thermosensitive boolean, temp_min numeric(4,1), temp_max numeric(4,1),
    min_shelf_life_days int, pack_size int, active boolean, base_reorder int, base_target int
) ON COMMIT DROP;

INSERT INTO seed_products VALUES
    ('PARA500', '9990000000101', 'Paracétamol 500 mg - boîte de 16 comprimés',      'Antalgique et antipyrétique',                  false, NULL, NULL, 60, 20, true,  40, 120),
    ('IBU400',  '9990000000102', 'Ibuprofène 400 mg - boîte de 20 comprimés',       'Anti-inflammatoire non stéroïdien',            false, NULL, NULL, 60, 20, true,  30, 100),
    ('AMOX1G',  '9990000000103', 'Amoxicilline 1 g - boîte de 14 comprimés',        'Antibiotique de la famille des pénicillines',  false, NULL, NULL, 45, 10, true,  30,  90),
    ('INSGLAR', '9990000000104', 'Insuline glargine 100 U/mL - stylo 3 mL',         'Insuline basale, conservation au froid',       true,  2.0,  8.0,  90,  5, true,  20,  60),
    ('VACFLU',  '9990000000105', 'Vaccin grippe saisonnier - seringue',             'Vaccin antigrippal, conservation au froid',    true,  2.0,  8.0,  45, 10, true,  30, 100),
    ('ADALI',   '9990000000106', 'Adalimumab 40 mg - stylo prérempli',              'Anticorps monoclonal, conservation au froid',  true,  2.0,  8.0,  90,  2, true,   6,  20),
    ('SALB',    '9990000000107', 'Salbutamol 100 µg - aérosol doseur',              'Bronchodilatateur d''action rapide',           false, NULL, NULL, 60, 12, true,  24,  72),
    ('METF',    '9990000000108', 'Metformine 850 mg - boîte de 30 comprimés',       'Antidiabétique oral',                          false, NULL, NULL, 60, 30, true,  60, 180),
    ('ATORV',   '9990000000109', 'Atorvastatine 20 mg - boîte de 30 comprimés',     'Hypolipémiant',                                false, NULL, NULL, 60, 30, true,  40, 120),
    ('OMEP',    '9990000000110', 'Oméprazole 20 mg - boîte de 14 gélules',          'Inhibiteur de la pompe à protons',             false, NULL, NULL, 45, 14, true,  28,  84),
    ('NACL',    '9990000000111', 'Sérum physiologique 0,9 % - poche 500 mL',        'Solution isotonique pour perfusion',           false, NULL, NULL, 120, 12, true, 48, 144),
    ('HEPA',    '9990000000112', 'Héparine sodique 5 000 UI/mL - flacon 5 mL',      'Anticoagulant injectable',                     false, NULL, NULL, 60, 10, true,  20,  60),
    ('VACROR',  '9990000000113', 'Vaccin rougeole-oreillons-rubéole',               'Vaccin ROR, conservation au froid',            true,  2.0,  8.0,  60, 10, true,  15,  50),
    ('OLDPROD', '9990000000114', 'Pommade cicatrisante (retirée du catalogue)',     'Produit désactivé, reste du stock à écouler',  false, NULL, NULL, 30,  1, false, 10,  30);

INSERT INTO products (official_code, name, description, thermosensitive, storage_temp_min_c, storage_temp_max_c,
                      min_shelf_life_days, pack_size, active)
SELECT official_code, name, description, thermosensitive, temp_min, temp_max, min_shelf_life_days, pack_size, active
FROM seed_products;

-- ---------------------------------------------------------------------
-- 4. Batches (offsets are in days from today; negative expiry = already expired)
-- ---------------------------------------------------------------------
CREATE TEMP TABLE seed_batches (
    product_key text, batch_number text, supplier_code text, mfg_offset int, exp_offset int, status text
) ON COMMIT DROP;

INSERT INTO seed_batches VALUES
    ('PARA500', 'B-PARA-2401', 'SUP-001', -100,  400, 'RELEASED'),
    ('PARA500', 'B-PARA-2402', 'SUP-001', -200,  220, 'RELEASED'),
    ('PARA500', 'B-PARA-2310', 'SUP-001', -500,   25, 'RELEASED'),
    ('PARA500', 'B-PARA-2301', 'SUP-001', -700,  -15, 'EXPIRED'),
    ('PARA500', 'B-PARA-2501', 'SUP-001',   -3,  700, 'RELEASED'),
    ('IBU400',  'B-IBU-2403',  'SUP-003', -120,  380, 'RELEASED'),
    ('IBU400',  'B-IBU-2404',  'SUP-003', -250,  150, 'RELEASED'),
    ('AMOX1G',  'B-AMX-2402',  'SUP-003',  -90,  300, 'RELEASED'),
    ('AMOX1G',  'B-AMX-2311',  'SUP-003', -300,   40, 'RELEASED'),
    ('AMOX1G',  'B-AMX-2307',  'SUP-003', -400,  200, 'QUARANTINED'),
    ('INSGLAR', 'B-INS-2406',  'SUP-002',  -60,  210, 'RELEASED'),
    ('INSGLAR', 'B-INS-2312',  'SUP-002', -200,   70, 'RELEASED'),
    ('INSGLAR', 'B-INS-2309',  'SUP-004', -300,   12, 'RELEASED'),
    ('INSGLAR', 'B-INS-2308',  'SUP-002', -280,  100, 'RECALLED'),
    ('INSGLAR', 'B-INS-2501',  'SUP-002',   -2,  500, 'RELEASED'),
    ('VACFLU',  'B-FLU-2509',  'SUP-004',  -30,  120, 'RELEASED'),
    ('VACFLU',  'B-FLU-2510',  'SUP-004',  -20,   60, 'RELEASED'),
    ('VACFLU',  'B-FLU-2411',  'SUP-004', -300,   -5, 'EXPIRED'),
    ('ADALI',   'B-ADA-2405',  'SUP-002',  -60,  260, 'RELEASED'),
    ('ADALI',   'B-ADA-2406',  'SUP-002',  -40,   95, 'RELEASED'),
    ('SALB',    'B-SAL-2401',  'SUP-001', -100,  330, 'RELEASED'),
    ('SALB',    'B-SAL-2308',  'SUP-001', -500,   18, 'RELEASED'),
    ('METF',    'B-MET-2402',  'SUP-003',  -80,  500, 'RELEASED'),
    ('METF',    'B-MET-2403',  'SUP-003',  -60,  420, 'RELEASED'),
    ('ATORV',   'B-ATO-2401',  'SUP-001',  -70,  480, 'RELEASED'),
    ('ATORV',   'B-ATO-2312',  'SUP-001', -250,   85, 'RELEASED'),
    ('OMEP',    'B-OME-2402',  'SUP-003', -110,  390, 'RELEASED'),
    ('OMEP',    'B-OME-2312',  'SUP-003', -330,   33, 'RELEASED'),
    ('NACL',    'B-NAC-2404',  'SUP-003',  -50,  600, 'RELEASED'),
    ('NACL',    'B-NAC-2405',  'SUP-003',  -40,  540, 'RELEASED'),
    ('HEPA',    'B-HEP-2403',  'SUP-001', -130,  270, 'RELEASED'),
    ('HEPA',    'B-HEP-2310',  'SUP-001', -400,    5, 'RELEASED'),
    ('VACROR',  'B-ROR-2407',  'SUP-004', -100,  200, 'RELEASED'),
    ('VACROR',  'B-ROR-2408',  'SUP-004',  -80,  140, 'RELEASED'),
    ('OLDPROD', 'B-OLD-2201',  'SUP-001', -400,   90, 'RELEASED');

INSERT INTO batches (batch_number, product_id, supplier_id, manufactured_on, expiry_date, status)
SELECT b.batch_number, p.id, s.id, CURRENT_DATE + b.mfg_offset, CURRENT_DATE + b.exp_offset, b.status
FROM seed_batches b
JOIN seed_products sp ON sp.key = b.product_key
JOIN products p ON p.official_code = sp.official_code
JOIN suppliers s ON s.code = b.supplier_code;

-- ---------------------------------------------------------------------
-- 5. Stock lines: site, product, batch, initial quantity, dispensed/shipped out,
--    inventory adjustment (signed) and reserved quantity.
--    Final physical = initial - out + adjustment ; the ledger below is derived from these.
-- ---------------------------------------------------------------------
CREATE TEMP TABLE seed_items (
    n int GENERATED ALWAYS AS IDENTITY,
    site_code text, product_key text, batch_number text,
    init_qty int, out_qty int, adj_qty int, res_qty int
) ON COMMIT DROP;

INSERT INTO seed_items (site_code, product_key, batch_number, init_qty, out_qty, adj_qty, res_qty) VALUES
    -- Paris centre (cold storage): the full catalogue, every scenario
    ('DC-PAR', 'PARA500', 'B-PARA-2401',  900, 100,   0, 150),
    ('DC-PAR', 'PARA500', 'B-PARA-2402',  400,   0,   0,   0),
    ('DC-PAR', 'PARA500', 'B-PARA-2310',  200,  40,   0,   0),
    ('DC-PAR', 'PARA500', 'B-PARA-2301',  120,   0,   0,   0),
    ('DC-PAR', 'IBU400',  'B-IBU-2403',   700,  50,   0, 100),
    ('DC-PAR', 'IBU400',  'B-IBU-2404',   300,   0,   0,   0),
    ('DC-PAR', 'AMOX1G',  'B-AMX-2402',   500,  60,   0,   0),
    ('DC-PAR', 'AMOX1G',  'B-AMX-2307',   150,   0,   0,   0),
    ('DC-PAR', 'INSGLAR', 'B-INS-2406',   200,  30,   0,  20),
    ('DC-PAR', 'INSGLAR', 'B-INS-2312',    80,  10,   0,   0),
    ('DC-PAR', 'INSGLAR', 'B-INS-2309',    40,   0,   0,   0),
    ('DC-PAR', 'VACFLU',  'B-FLU-2509',   300,  50,   0,  60),
    ('DC-PAR', 'VACFLU',  'B-FLU-2510',   150,   0,   0,   0),
    ('DC-PAR', 'ADALI',   'B-ADA-2405',    60,  10,   0,   6),
    ('DC-PAR', 'ADALI',   'B-ADA-2406',    40,   0,   0,   0),
    ('DC-PAR', 'SALB',    'B-SAL-2401',   400,  50,   0,   0),
    ('DC-PAR', 'SALB',    'B-SAL-2308',   100,  20,   0,   0),
    ('DC-PAR', 'METF',    'B-MET-2402',   800, 120,   0,  80),
    ('DC-PAR', 'METF',    'B-MET-2403',   500,   0,   0,   0),
    ('DC-PAR', 'ATORV',   'B-ATO-2401',   700, 100, -12,   0),
    ('DC-PAR', 'ATORV',   'B-ATO-2312',   200,   0,   0,   0),
    ('DC-PAR', 'OMEP',    'B-OME-2402',   450,  50,   0,   0),
    ('DC-PAR', 'OMEP',    'B-OME-2312',   120,   0,   0,   0),
    ('DC-PAR', 'NACL',    'B-NAC-2404',  1000, 200,   0, 100),
    ('DC-PAR', 'NACL',    'B-NAC-2405',   600,   0,   0,   0),
    ('DC-PAR', 'HEPA',    'B-HEP-2403',   200,  20,   0,   0),
    ('DC-PAR', 'HEPA',    'B-HEP-2310',    60,  10,   0,   0),
    ('DC-PAR', 'VACROR',  'B-ROR-2407',   120,  10,   0,   0),
    ('DC-PAR', 'VACROR',  'B-ROR-2408',    80,   0,   0,   0),
    ('DC-PAR', 'OLDPROD', 'B-OLD-2201',    50,   0,   0,   0),
    -- Lyon centre (cold storage): several products under their threshold
    ('DC-LYO', 'PARA500', 'B-PARA-2401',  400, 150,   0,   0),
    ('DC-LYO', 'PARA500', 'B-PARA-2310',  100,  60,   0,   0),
    ('DC-LYO', 'IBU400',  'B-IBU-2403',   450,  60,   0,   0),
    ('DC-LYO', 'INSGLAR', 'B-INS-2406',   150,  30,   0,  10),
    ('DC-LYO', 'INSGLAR', 'B-INS-2309',    30,   0,   0,   0),
    ('DC-LYO', 'VACFLU',  'B-FLU-2509',   200,  40,   0,   0),
    ('DC-LYO', 'VACFLU',  'B-FLU-2411',    60,   0,   0,   0),
    ('DC-LYO', 'ADALI',   'B-ADA-2405',    40,   5,   0,   0),
    ('DC-LYO', 'METF',    'B-MET-2402',   600, 100,   0,   0),
    ('DC-LYO', 'NACL',    'B-NAC-2404',   700, 150,   0,  50),
    ('DC-LYO', 'VACROR',  'B-ROR-2407',    80,  20,   0,   0),
    -- Toulouse centre (no cold storage): no thermosensitive product
    ('DC-TLS', 'PARA500', 'B-PARA-2402',  350,  50,   0,   0),
    ('DC-TLS', 'IBU400',  'B-IBU-2404',   250,  30,   0,   0),
    ('DC-TLS', 'AMOX1G',  'B-AMX-2311',   200,  40,   0,  30),
    ('DC-TLS', 'SALB',    'B-SAL-2401',   150,  20,   0,   0),
    ('DC-TLS', 'METF',    'B-MET-2403',   400,  50,   0,   0),
    ('DC-TLS', 'ATORV',   'B-ATO-2312',   250,  50,   0,   0),
    ('DC-TLS', 'OMEP',    'B-OME-2402',   300,  40,   0,   0),
    ('DC-TLS', 'NACL',    'B-NAC-2405',   500, 100,   0,   0),
    ('DC-TLS', 'HEPA',    'B-HEP-2403',   120,  20,   0,   0),
    -- Pharmacie Bastille
    ('PH-PAR-01', 'PARA500', 'B-PARA-2401', 100,  70,   0,   5),
    ('PH-PAR-01', 'PARA500', 'B-PARA-2310',  20,  12,   0,   0),
    ('PH-PAR-01', 'IBU400',  'B-IBU-2403',   80,  20,   0,   0),
    ('PH-PAR-01', 'AMOX1G',  'B-AMX-2402',   60,  15,   0,   5),
    ('PH-PAR-01', 'INSGLAR', 'B-INS-2406',   40,  12,   0,   4),
    ('PH-PAR-01', 'VACFLU',  'B-FLU-2509',   50,  35,   0,   0),
    ('PH-PAR-01', 'SALB',    'B-SAL-2401',   60,  20,   0,   0),
    ('PH-PAR-01', 'SALB',    'B-SAL-2308',   24,  10,   0,   0),
    ('PH-PAR-01', 'METF',    'B-MET-2402',   90,  30,  -3,   0),
    ('PH-PAR-01', 'NACL',    'B-NAC-2404',  100,  40,   0,   0),
    -- Pharmacie Montmartre (INSGLAR and VACFLU: stock lines with no batch, see below)
    ('PH-PAR-02', 'PARA500', 'B-PARA-2402',  90,  10,   0,   0),
    ('PH-PAR-02', 'IBU400',  'B-IBU-2404',   70,  40,   0,   5),
    ('PH-PAR-02', 'OMEP',    'B-OME-2402',   60,  10,   0,   0),
    ('PH-PAR-02', 'ATORV',   'B-ATO-2401',   80,  20,   0,   0),
    ('PH-PAR-02', 'SALB',    'B-SAL-2401',   40,  15,   0,   0),
    -- Hôpital Saint-Louis (larger volumes, quarantined and recalled batches)
    ('HO-PAR-01', 'PARA500', 'B-PARA-2401', 400, 120,   0,  30),
    ('HO-PAR-01', 'IBU400',  'B-IBU-2403',  250,  60,   0,  20),
    ('HO-PAR-01', 'AMOX1G',  'B-AMX-2402',  200,  50,   0,  20),
    ('HO-PAR-01', 'AMOX1G',  'B-AMX-2307',   60,   0,   0,   0),
    ('HO-PAR-01', 'INSGLAR', 'B-INS-2406',   90,  20,   0,  10),
    ('HO-PAR-01', 'INSGLAR', 'B-INS-2308',   30,   0,   0,   0),
    ('HO-PAR-01', 'ADALI',   'B-ADA-2405',   30,   8,   0,   4),
    ('HO-PAR-01', 'VACFLU',  'B-FLU-2509',  120,  40,   0,   0),
    ('HO-PAR-01', 'HEPA',    'B-HEP-2403',  100,  30,   0,  10),
    ('HO-PAR-01', 'HEPA',    'B-HEP-2310',   40,   5,   0,   0),
    ('HO-PAR-01', 'NACL',    'B-NAC-2404',  400, 150,   0,  50),
    ('HO-PAR-01', 'VACROR',  'B-ROR-2407',   40,  15,   0,   0),
    -- Pharmacie Part-Dieu
    ('PH-LYO-01', 'PARA500', 'B-PARA-2401', 150,  50,   0,   0),
    ('PH-LYO-01', 'IBU400',  'B-IBU-2404',   90,  20,   0,   0),
    ('PH-LYO-01', 'INSGLAR', 'B-INS-2312',   40,   5,   0,   0),
    ('PH-LYO-01', 'INSGLAR', 'B-INS-2309',   15,  10,   0,   0),
    ('PH-LYO-01', 'METF',    'B-MET-2403',  120,  40,   0,  10),
    ('PH-LYO-01', 'ATORV',   'B-ATO-2312',   70,  10,   0,   0),
    ('PH-LYO-01', 'OMEP',    'B-OME-2312',   50,  20,   0,   0),
    ('PH-LYO-01', 'VACFLU',  'B-FLU-2411',   40,   0,   0,   0),
    ('PH-LYO-01', 'VACFLU',  'B-FLU-2510',   30,   5,   0,   0),
    -- Hôpital Édouard Herriot
    ('HO-LYO-01', 'PARA500', 'B-PARA-2402', 300, 100,   0,  40),
    ('HO-LYO-01', 'NACL',    'B-NAC-2405',  350, 100,   0,   0),
    ('HO-LYO-01', 'ADALI',   'B-ADA-2406',   25,   5,   0,   3),
    ('HO-LYO-01', 'HEPA',    'B-HEP-2403',   80,  20,   0,   0),
    ('HO-LYO-01', 'INSGLAR', 'B-INS-2406',   60,  10,   0,   5),
    ('HO-LYO-01', 'VACROR',  'B-ROR-2408',   30,   5,   0,   0),
    -- Pharmacie Capitole (ATORV: stock line with no batch, see below)
    ('PH-TLS-01', 'PARA500', 'B-PARA-2402', 100,  40,   0,   0),
    ('PH-TLS-01', 'IBU400',  'B-IBU-2403',   60,  45,   0,   0),
    ('PH-TLS-01', 'AMOX1G',  'B-AMX-2311',   50,  10,   0,   0),
    ('PH-TLS-01', 'SALB',    'B-SAL-2401',   48,  12,   0,   0),
    ('PH-TLS-01', 'METF',    'B-MET-2402',  100,  20,   0,   0),
    ('PH-TLS-01', 'OMEP',    'B-OME-2402',   50,  10,   0,   0),
    ('PH-TLS-01', 'NACL',    'B-NAC-2404',   80,  30,   0,   0);

-- Stock lines (site x product) with no batch at all: stock-out
CREATE TEMP TABLE seed_empty_stocks (site_code text, product_key text) ON COMMIT DROP;
INSERT INTO seed_empty_stocks VALUES
    ('PH-PAR-02', 'INSGLAR'),
    ('PH-PAR-02', 'VACFLU'),
    ('PH-TLS-01', 'ATORV');

-- Stocks: thresholds scaled by site type (centre x10, hospital x3, other x1)
INSERT INTO stocks (site_id, product_id, reorder_threshold, target_level)
SELECT s.id, p.id,
       sp.base_reorder * CASE s.site_type WHEN 'DISTRIBUTION_CENTER' THEN 10 WHEN 'HOSPITAL' THEN 3 ELSE 1 END,
       sp.base_target  * CASE s.site_type WHEN 'DISTRIBUTION_CENTER' THEN 10 WHEN 'HOSPITAL' THEN 3 ELSE 1 END
FROM (SELECT site_code, product_key FROM seed_items
      UNION
      SELECT site_code, product_key FROM seed_empty_stocks) k
JOIN sites s ON s.code = k.site_code
JOIN seed_products sp ON sp.key = k.product_key
JOIN products p ON p.official_code = sp.official_code;

-- ---------------------------------------------------------------------
-- 6. Resolve ids, then derive the movement ledger and the stock items from it.
--    The balance chain (physical_after / reserved_after) is computed per item, so the stock
--    items always match the last movement (EF-STK-01: "values match the base after each movement").
-- ---------------------------------------------------------------------
CREATE TEMP TABLE seed_resolved ON COMMIT DROP AS
SELECT i.n, st.id AS stock_id, b.id AS batch_id, p.id AS product_id, s.site_type,
       i.init_qty, i.out_qty, i.adj_qty, i.res_qty,
       (SELECT id FROM users WHERE lower(email) = 'seed.author@solvana.test') AS author_id
FROM seed_items i
JOIN sites s ON s.code = i.site_code
JOIN seed_products sp ON sp.key = i.product_key
JOIN products p ON p.official_code = sp.official_code
JOIN stocks st ON st.site_id = s.id AND st.product_id = p.id
JOIN batches b ON b.product_id = p.id AND b.batch_number = i.batch_number;

DO $$
BEGIN
    IF (SELECT count(*) FROM seed_resolved) <> (SELECT count(*) FROM seed_items) THEN
        RAISE EXCEPTION 'Seed error: % stock lines could not be resolved (unknown site, product or batch)',
            (SELECT count(*) FROM seed_items) - (SELECT count(*) FROM seed_resolved);
    END IF;
END $$;

CREATE TEMP TABLE seed_events ON COMMIT DROP AS
WITH raw AS (
    -- 1. initial receipt / load
    SELECT r.n, 1 AS seq, 'IN'::text AS movement_type,
           CASE WHEN r.site_type = 'DISTRIBUTION_CENTER' THEN 'INITIAL_LOAD' ELSE 'SHIPMENT_RECEIPT' END AS reason_code,
           NULL::text AS reason_comment,
           r.init_qty AS quantity, r.init_qty AS physical_delta, 0 AS reserved_delta,
           make_interval(days => 30 + r.n % 25) AS ago,
           CASE WHEN r.site_type = 'DISTRIBUTION_CENTER' THEN NULL ELSE r.author_id END AS author_id
    FROM seed_resolved r
    UNION ALL
    -- 2. first outgoing movement (dispensed, or shipped from a centre)
    SELECT r.n, 2, 'OUT',
           CASE WHEN r.site_type = 'DISTRIBUTION_CENTER' THEN 'SHIPMENT_DEPARTURE' ELSE 'DISPENSE' END,
           NULL::text,
           GREATEST(r.out_qty / 2, 1), -GREATEST(r.out_qty / 2, 1), 0,
           make_interval(days => 15 + r.n % 10), r.author_id
    FROM seed_resolved r WHERE r.out_qty > 0
    UNION ALL
    -- 3. second outgoing movement
    SELECT r.n, 3, 'OUT',
           CASE WHEN r.site_type = 'DISTRIBUTION_CENTER' THEN 'SHIPMENT_DEPARTURE' ELSE 'DISPENSE' END,
           NULL::text,
           r.out_qty - GREATEST(r.out_qty / 2, 1), -(r.out_qty - GREATEST(r.out_qty / 2, 1)), 0,
           make_interval(days => 8 + r.n % 6), r.author_id
    FROM seed_resolved r WHERE r.out_qty - GREATEST(r.out_qty / 2, 1) > 0
    UNION ALL
    -- 4. inventory adjustment (EF-STK-07: a written reason is mandatory)
    SELECT r.n, 4, 'ADJUSTMENT', 'INVENTORY_COUNT', 'Écart constaté lors de l''inventaire mensuel',
           abs(r.adj_qty), r.adj_qty, 0, make_interval(days => 3), r.author_id
    FROM seed_resolved r WHERE r.adj_qty <> 0
    UNION ALL
    -- 5. reservation
    SELECT r.n, 5, 'RESERVATION', 'SHIPMENT_RESERVATION', NULL::text,
           r.res_qty, 0, r.res_qty, make_interval(hours => 2 + r.n % 20), r.author_id
    FROM seed_resolved r WHERE r.res_qty > 0
),
chained AS (
    SELECT raw.*,
           (SUM(physical_delta) OVER (PARTITION BY n ORDER BY seq))::int AS physical_after,
           (SUM(reserved_delta) OVER (PARTITION BY n ORDER BY seq))::int AS reserved_after,
           ROW_NUMBER() OVER (PARTITION BY n ORDER BY seq DESC) AS rank_from_last
    FROM raw
)
SELECT n, seq, movement_type, reason_code, reason_comment, quantity, physical_delta, reserved_delta,
       physical_after, reserved_after, author_id,
       -- one stock line in five has a movement from a few minutes ago (fresh data, EF-STK-05)
       CASE WHEN rank_from_last = 1 AND n % 5 = 0 THEN now() - interval '3 minutes'
            ELSE now() - ago END AS occurred_at
FROM chained;

INSERT INTO stock_items (stock_id, batch_id, product_id, physical_quantity, reserved_quantity,
                         last_movement_at, created_at, updated_at)
SELECT r.stock_id, r.batch_id, r.product_id,
       SUM(e.physical_delta)::int, SUM(e.reserved_delta)::int,
       MAX(e.occurred_at), MIN(e.occurred_at), MAX(e.occurred_at)
FROM seed_resolved r
JOIN seed_events e ON e.n = r.n
GROUP BY r.stock_id, r.batch_id, r.product_id;

INSERT INTO stock_movements (stock_item_id, movement_type, reason_code, reason_comment, quantity,
                             physical_delta, reserved_delta, physical_after, reserved_after,
                             occurred_at, performed_by_user_id)
SELECT si.id, e.movement_type, e.reason_code, e.reason_comment, e.quantity,
       e.physical_delta, e.reserved_delta, e.physical_after, e.reserved_after,
       e.occurred_at, e.author_id
FROM seed_events e
JOIN seed_resolved r ON r.n = e.n
JOIN stock_items si ON si.stock_id = r.stock_id AND si.batch_id = r.batch_id
ORDER BY e.n, e.seq;

-- ---------------------------------------------------------------------
-- 7. Summary
-- ---------------------------------------------------------------------
SELECT 'regions' AS table_name, count(*) AS rows FROM regions
UNION ALL SELECT 'sites',           count(*) FROM sites
UNION ALL SELECT 'suppliers',       count(*) FROM suppliers
UNION ALL SELECT 'products',        count(*) FROM products
UNION ALL SELECT 'batches',         count(*) FROM batches
UNION ALL SELECT 'stocks',          count(*) FROM stocks
UNION ALL SELECT 'stock_items',     count(*) FROM stock_items
UNION ALL SELECT 'stock_movements', count(*) FROM stock_movements;

COMMIT;
