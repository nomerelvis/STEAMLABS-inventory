CREATE TABLE inventory_event (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(180) NOT NULL,
    type VARCHAR(80) NOT NULL,
    starts_at TIMESTAMP NOT NULL,
    ends_at TIMESTAMP NOT NULL,
    venue VARCHAR(180) NOT NULL,
    county VARCHAR(120) NULL,
    status VARCHAR(24) NOT NULL,
    organiser VARCHAR(160) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    INDEX idx_event_status_date (status, starts_at)
);

CREATE TABLE event_equipment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    event_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    planned_quantity INT NOT NULL,
    issued_quantity INT NOT NULL DEFAULT 0,
    returned_quantity INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_event_equipment UNIQUE (event_id, item_id),
    CONSTRAINT ck_event_plan_quantity CHECK (planned_quantity > 0),
    CONSTRAINT fk_equipment_event FOREIGN KEY (event_id) REFERENCES inventory_event (id),
    CONSTRAINT fk_equipment_item FOREIGN KEY (item_id) REFERENCES item (id)
);

CREATE TABLE asset_unit (
    id BIGINT NOT NULL AUTO_INCREMENT,
    item_id BIGINT NOT NULL,
    asset_tag VARCHAR(100) NOT NULL,
    condition_name VARCHAR(80) NOT NULL,
    status VARCHAR(24) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_asset_tag UNIQUE (asset_tag),
    CONSTRAINT fk_asset_item FOREIGN KEY (item_id) REFERENCES item (id)
);

CREATE TABLE inventory_loan (
    id BIGINT NOT NULL AUTO_INCREMENT,
    item_id BIGINT NOT NULL,
    asset_unit_id BIGINT NULL,
    quantity INT NOT NULL,
    borrower_user_id BIGINT NULL,
    event_id BIGINT NULL,
    issued_at TIMESTAMP NOT NULL,
    due_at TIMESTAMP NOT NULL,
    returned_at TIMESTAMP NULL,
    return_condition VARCHAR(80) NULL,
    status VARCHAR(24) NOT NULL,
    issued_from_location_id BIGINT NOT NULL,
    returned_to_location_id BIGINT NULL,
    PRIMARY KEY (id),
    CONSTRAINT ck_loan_quantity CHECK (quantity > 0),
    CONSTRAINT fk_loan_item FOREIGN KEY (item_id) REFERENCES item (id),
    CONSTRAINT fk_loan_asset FOREIGN KEY (asset_unit_id) REFERENCES asset_unit (id),
    CONSTRAINT fk_loan_borrower FOREIGN KEY (borrower_user_id) REFERENCES app_user (id),
    CONSTRAINT fk_loan_event FOREIGN KEY (event_id) REFERENCES inventory_event (id),
    CONSTRAINT fk_loan_issue_location FOREIGN KEY (issued_from_location_id) REFERENCES location (id),
    CONSTRAINT fk_loan_return_location FOREIGN KEY (returned_to_location_id) REFERENCES location (id),
    INDEX idx_loan_status_due (status, due_at),
    INDEX idx_loan_borrower (borrower_user_id),
    INDEX idx_loan_event (event_id)
);

CREATE TABLE reimbursement (
    id BIGINT NOT NULL AUTO_INCREMENT,
    event_id BIGINT NOT NULL,
    claimant_name VARCHAR(160) NOT NULL,
    claimant_reference VARCHAR(160) NULL,
    category VARCHAR(32) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'KES',
    status VARCHAR(24) NOT NULL,
    requested_by BIGINT NOT NULL,
    decided_by BIGINT NULL,
    requested_at TIMESTAMP NOT NULL,
    decided_at TIMESTAMP NULL,
    paid_at TIMESTAMP NULL,
    rejection_reason VARCHAR(500) NULL,
    payment_reference VARCHAR(160) NULL,
    receipt_path VARCHAR(500) NULL,
    PRIMARY KEY (id),
    CONSTRAINT ck_reimbursement_amount CHECK (amount > 0),
    CONSTRAINT fk_reimbursement_event FOREIGN KEY (event_id) REFERENCES inventory_event (id),
    CONSTRAINT fk_reimbursement_requester FOREIGN KEY (requested_by) REFERENCES app_user (id),
    CONSTRAINT fk_reimbursement_decider FOREIGN KEY (decided_by) REFERENCES app_user (id),
    INDEX idx_reimbursement_status_date (status, requested_at),
    INDEX idx_reimbursement_event (event_id)
);

CREATE TABLE audit_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    actor_id BIGINT NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(100) NULL,
    before_json JSON NULL,
    after_json JSON NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES app_user (id),
    INDEX idx_audit_created_at (created_at),
    INDEX idx_audit_entity (entity_type, entity_id)
);

CREATE TABLE notification (
    id BIGINT NOT NULL AUTO_INCREMENT,
    recipient VARCHAR(254) NOT NULL,
    channel VARCHAR(16) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    status VARCHAR(24) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_notification_status (status, created_at)
);
