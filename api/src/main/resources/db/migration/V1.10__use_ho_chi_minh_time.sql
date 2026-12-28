-- =========================================
-- Use Ho Chi Minh time for created_at defaults (the database session runs in UTC)
-- =========================================
ALTER TABLE shops
ALTER COLUMN created_at SET DEFAULT (now() AT TIME ZONE 'Asia/Ho_Chi_Minh');

ALTER TABLE profiles
ALTER COLUMN created_at SET DEFAULT (now() AT TIME ZONE 'Asia/Ho_Chi_Minh');

ALTER TABLE profile_shops
ALTER COLUMN created_at SET DEFAULT (now() AT TIME ZONE 'Asia/Ho_Chi_Minh');

ALTER TABLE invoices
ALTER COLUMN created_at SET DEFAULT (now() AT TIME ZONE 'Asia/Ho_Chi_Minh');

ALTER TABLE shop_tables
ALTER COLUMN created_at SET DEFAULT (now() AT TIME ZONE 'Asia/Ho_Chi_Minh');

-- =========================================
-- profiles.deleted_at: same type as every other table
-- The app wrote Ho Chi Minh time in a UTC session, so reading it back in UTC keeps that value
-- =========================================
ALTER TABLE profiles
ALTER COLUMN deleted_at TYPE TIMESTAMP USING deleted_at AT TIME ZONE 'UTC';
