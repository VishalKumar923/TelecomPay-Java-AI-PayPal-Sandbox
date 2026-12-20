CREATE DATABASE IF NOT EXISTS telecompay_payments CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
GRANT ALL PRIVILEGES ON telecompay_payments.* TO 'telecom_user'@'%';
FLUSH PRIVILEGES;
