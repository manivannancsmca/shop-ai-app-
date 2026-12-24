#!/bin/bash
# Phase 17 database. MySQL runs this file the first time it is created.
# If you already have data from an earlier phase, run it yourself once. The README shows how.
set -e

mysql -uroot -p"$MYSQL_ROOT_PASSWORD" <<SQL
CREATE DATABASE IF NOT EXISTS ai_governance;
CREATE USER IF NOT EXISTS 'ai_governance'@'%' IDENTIFIED BY '$SERVICE_DB_PASSWORD';
GRANT ALL PRIVILEGES ON ai_governance.* TO 'ai_governance'@'%';
SQL
