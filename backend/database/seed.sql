
INSERT INTO chargers (id, name, location)
VALUES
    ('10000000-0000-4000-8000-000000000001', 'Riverside Charge Point', 'London, UK'),
    ('10000000-0000-4000-8000-000000000002', 'Market Square Charge Point', 'Manchester, UK'),
    ('10000000-0000-4000-8000-000000000003', 'Harbour Charge Point', 'Bristol, UK')
ON CONFLICT (id) DO NOTHING;
