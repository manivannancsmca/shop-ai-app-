#!/bin/bash
# MySQL runs this file once, the first time the database is created.
# Each service gets its own database and its own login.
set -e

mysql -uroot -p"$MYSQL_ROOT_PASSWORD" <<SQL
CREATE DATABASE product_command;
CREATE USER 'product_command'@'%' IDENTIFIED BY '$SERVICE_DB_PASSWORD';
GRANT ALL PRIVILEGES ON product_command.* TO 'product_command'@'%';

-- Debezium needs these rights to read the MySQL change log (binlog)
CREATE USER 'debezium'@'%' IDENTIFIED BY '$DEBEZIUM_DB_PASSWORD';
GRANT SELECT, RELOAD, SHOW DATABASES, REPLICATION SLAVE, REPLICATION CLIENT ON *.* TO 'debezium'@'%';
SQL
