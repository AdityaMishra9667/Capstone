-- Run once, as root, before the first backend start:
--   mysql -u root -p < db-setup/01-create-users.sql
-- It is safe to run again.
--
-- Creates the database, the test database and the application's user:
--   bank_app   the application. Full rights on calderbridge_bank and calderbridge_bank_test.

-- Migration V1 creates triggers. With binary logging on, bank_app (no SUPER) can only do that if this
-- is set; without it the migration fails with error 1419. Also put it in my.cnf (my.ini on Windows) to
-- survive a restart of MySQL.
SET GLOBAL log_bin_trust_function_creators = 1;

CREATE DATABASE IF NOT EXISTS calderbridge_bank
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

-- One more database, used only by `mvn test`. The database tests drop and rebuild it on every run, so they
-- never touch calderbridge_bank. (The tests skip themselves if it is missing.)
CREATE DATABASE IF NOT EXISTS calderbridge_bank_test
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'bank_app'@'localhost' IDENTIFIED BY 'bank_app_pw';
GRANT ALL PRIVILEGES ON calderbridge_bank.* TO 'bank_app'@'localhost';
GRANT ALL PRIVILEGES ON calderbridge_bank_test.* TO 'bank_app'@'localhost';

FLUSH PRIVILEGES;
