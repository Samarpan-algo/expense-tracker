-- Runs once, on the very first start of the MySQL container (empty volume).
-- One database per service: a service never reads another service's tables.
CREATE DATABASE IF NOT EXISTS auth_db;
CREATE DATABASE IF NOT EXISTS expense_db;
CREATE DATABASE IF NOT EXISTS budget_db;

-- The "app" user is created by the MYSQL_USER / MYSQL_PASSWORD settings in docker-compose.yml.
GRANT ALL PRIVILEGES ON auth_db.* TO 'app'@'%';
GRANT ALL PRIVILEGES ON expense_db.* TO 'app'@'%';
GRANT ALL PRIVILEGES ON budget_db.* TO 'app'@'%';
FLUSH PRIVILEGES;
