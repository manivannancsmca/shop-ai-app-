#!/bin/bash
# Phase 2 databases. MySQL runs this file the first time it is created.
# If you already have data from Phase 1, run it yourself once. The README shows how.
set -e

mysql -uroot -p"$MYSQL_ROOT_PASSWORD" <<SQL
CREATE DATABASE IF NOT EXISTS inventory;
CREATE USER IF NOT EXISTS 'inventory'@'%' IDENTIFIED BY '$SERVICE_DB_PASSWORD';
GRANT ALL PRIVILEGES ON inventory.* TO 'inventory'@'%';

CREATE DATABASE IF NOT EXISTS orders;
CREATE USER IF NOT EXISTS 'orders'@'%' IDENTIFIED BY '$SERVICE_DB_PASSWORD';
GRANT ALL PRIVILEGES ON orders.* TO 'orders'@'%';
SQL
