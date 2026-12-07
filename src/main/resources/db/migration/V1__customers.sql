-- Compatible with the original customer table. Existing databases must be
-- explicitly baselined at version 1 after backing up and checking the schema.
CREATE TABLE customers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    phone VARCHAR(15)
);
