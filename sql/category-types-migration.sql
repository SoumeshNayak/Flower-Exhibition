-- One-time update of an EXISTING database (the seed files are for a fresh one).
-- Run the backend once first, so Hibernate adds the applies_to column (default BOTH).
-- Run the steps one at a time.

-- Step 1: find the name of the old unique key (class_code + sub_code only)
SHOW INDEX FROM categories;

-- Step 2: drop it (replace <old_key_name> with the Key_name that has only class_code and sub_code)
-- ALTER TABLE categories DROP INDEX <old_key_name>;

-- Step 3: mark the type-specific rows
UPDATE categories SET applies_to = 'INDIVIDUAL' WHERE id IN (SELECT id FROM (SELECT id FROM categories WHERE class_code = 'A' AND sub_code = '-') t);
UPDATE categories SET applies_to = 'ORGANIZATION' WHERE id IN (SELECT id FROM (SELECT id FROM categories WHERE class_code = 'M' AND sub_code = 'a') t);
UPDATE categories SET applies_to = 'INDIVIDUAL' WHERE id IN (SELECT id FROM (SELECT id FROM categories WHERE class_code = 'O' AND sub_code = 'a') t);

-- Step 4: add the three new rows
INSERT INTO categories (class_code, class_name, sub_code, sub_name, applies_to) VALUES
('A','Special Titles','-','King of the Show','ORGANIZATION'),
('M','Display of Mixed Potted Plants','-','Display of Mixed Potted Plants','INDIVIDUAL'),
('M','Display of Mixed Potted Plants','b','Minimum 200 pots','ORGANIZATION');

-- Step 5: check, expect 69 rows (63 BOTH, 3 INDIVIDUAL, 3 ORGANIZATION)
SELECT applies_to, COUNT(*) FROM categories GROUP BY applies_to;
