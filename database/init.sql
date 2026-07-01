CREATE DATABASE IF NOT EXISTS origin_auth_db;
CREATE DATABASE IF NOT EXISTS origin_catalog_db;
CREATE DATABASE IF NOT EXISTS origin_garment_db;
CREATE DATABASE IF NOT EXISTS origin_qr_db;
CREATE DATABASE IF NOT EXISTS origin_production_db;
CREATE DATABASE IF NOT EXISTS origin_inventory_db;
CREATE DATABASE IF NOT EXISTS origin_sales_db;

GRANT ALL PRIVILEGES ON origin_auth_db.* TO 'origin_user'@'%';
GRANT ALL PRIVILEGES ON origin_catalog_db.* TO 'origin_user'@'%';
GRANT ALL PRIVILEGES ON origin_garment_db.* TO 'origin_user'@'%';
GRANT ALL PRIVILEGES ON origin_qr_db.* TO 'origin_user'@'%';
GRANT ALL PRIVILEGES ON origin_production_db.* TO 'origin_user'@'%';
GRANT ALL PRIVILEGES ON origin_inventory_db.* TO 'origin_user'@'%';
GRANT ALL PRIVILEGES ON origin_sales_db.* TO 'origin_user'@'%';

FLUSH PRIVILEGES;