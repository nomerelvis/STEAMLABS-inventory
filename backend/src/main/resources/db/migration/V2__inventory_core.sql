CREATE TABLE category (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_category_name UNIQUE (name)
);

CREATE TABLE supplier (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(160) NOT NULL,
    description VARCHAR(500) NULL,
    contact_details VARCHAR(500) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_supplier_name UNIQUE (name)
);

CREATE TABLE item (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(160) NOT NULL,
    sku VARCHAR(80) NOT NULL,
    type VARCHAR(24) NOT NULL,
    unit VARCHAR(40) NOT NULL,
    reorder_level INT NOT NULL,
    photo_path VARCHAR(500) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    category_id BIGINT NULL,
    supplier_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_item_sku UNIQUE (sku),
    CONSTRAINT fk_item_category FOREIGN KEY (category_id) REFERENCES category (id),
    CONSTRAINT fk_item_supplier FOREIGN KEY (supplier_id) REFERENCES supplier (id),
    INDEX idx_item_name (name),
    INDEX idx_item_active (active)
);

CREATE TABLE location (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(160) NOT NULL,
    type VARCHAR(32) NOT NULL,
    county VARCHAR(120) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uk_location_name UNIQUE (name)
);

CREATE TABLE stock_level (
    id BIGINT NOT NULL AUTO_INCREMENT,
    item_id BIGINT NOT NULL,
    location_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_stock_item_location UNIQUE (item_id, location_id),
    CONSTRAINT ck_stock_nonnegative CHECK (quantity >= 0),
    CONSTRAINT fk_stock_item FOREIGN KEY (item_id) REFERENCES item (id),
    CONSTRAINT fk_stock_location FOREIGN KEY (location_id) REFERENCES location (id),
    INDEX idx_stock_location_item (location_id, item_id)
);

CREATE TABLE stock_movement (
    id BIGINT NOT NULL AUTO_INCREMENT,
    item_id BIGINT NOT NULL,
    from_location_id BIGINT NULL,
    to_location_id BIGINT NULL,
    type VARCHAR(24) NOT NULL,
    quantity INT NOT NULL,
    adjustment_direction VARCHAR(16) NULL,
    unit_cost DECIMAL(12, 2) NULL,
    reference_id VARCHAR(100) NULL,
    reason VARCHAR(500) NULL,
    performed_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT ck_movement_quantity_positive CHECK (quantity > 0),
    CONSTRAINT fk_movement_item FOREIGN KEY (item_id) REFERENCES item (id),
    CONSTRAINT fk_movement_from FOREIGN KEY (from_location_id) REFERENCES location (id),
    CONSTRAINT fk_movement_to FOREIGN KEY (to_location_id) REFERENCES location (id),
    CONSTRAINT fk_movement_actor FOREIGN KEY (performed_by) REFERENCES app_user (id),
    INDEX idx_movement_item_date (item_id, created_at),
    INDEX idx_movement_date (created_at)
);
