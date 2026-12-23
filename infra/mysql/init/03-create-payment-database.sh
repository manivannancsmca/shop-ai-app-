#!/bin/bash
# Phase 3 database. MySQL runs this file the first time it is created.
# If you already have data from an earlier phase, run it yourself once. The README shows how.
set -e

mysql -uroot -p"$MYSQL_ROOT_PASSWORD" <<SQL
CREATE DATABASE IF NOT EXISTS payments;
CREATE USER IF NOT EXISTS 'payments'@'%' IDENTIFIED BY '$SERVICE_DB_PASSWORD';
GRANT ALL PRIVILEGES ON payments.* TO 'payments'@'%';
SQL
