#!/bin/bash
# Se ejecuta solo la primera vez que se crea el volumen de MySQL.
# Crea una base de datos por microservicio y le da permisos al usuario de la aplicación (MYSQL_USER del .env).
set -e

mysql -u root -p"$MYSQL_ROOT_PASSWORD" <<SQL
CREATE DATABASE IF NOT EXISTS origin_auth_db;
CREATE DATABASE IF NOT EXISTS origin_catalog_db;
CREATE DATABASE IF NOT EXISTS origin_garment_db;
CREATE DATABASE IF NOT EXISTS origin_qr_db;
CREATE DATABASE IF NOT EXISTS origin_production_db;
CREATE DATABASE IF NOT EXISTS origin_inventory_db;
CREATE DATABASE IF NOT EXISTS origin_sales_db;

GRANT ALL PRIVILEGES ON origin_auth_db.* TO '${MYSQL_USER}'@'%';
GRANT ALL PRIVILEGES ON origin_catalog_db.* TO '${MYSQL_USER}'@'%';
GRANT ALL PRIVILEGES ON origin_garment_db.* TO '${MYSQL_USER}'@'%';
GRANT ALL PRIVILEGES ON origin_qr_db.* TO '${MYSQL_USER}'@'%';
GRANT ALL PRIVILEGES ON origin_production_db.* TO '${MYSQL_USER}'@'%';
GRANT ALL PRIVILEGES ON origin_inventory_db.* TO '${MYSQL_USER}'@'%';
GRANT ALL PRIVILEGES ON origin_sales_db.* TO '${MYSQL_USER}'@'%';

FLUSH PRIVILEGES;
SQL
