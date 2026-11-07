-- Blood Donation Coordination - MySQL schema (hospital + administrator web platform)
-- Optional: the backend creates/updates these tables itself (spring.jpa.hibernate.ddl-auto=update).
-- Use this script if you prefer to manage the schema manually (set ddl-auto=validate).

CREATE DATABASE IF NOT EXISTS blooddonation CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE blooddonation;

CREATE TABLE users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name     VARCHAR(120) NOT NULL,
  email         VARCHAR(160) NOT NULL,
  phone         VARCHAR(30),
  password_hash VARCHAR(255) NOT NULL,                       -- BCrypt
  role          ENUM('DONOR','HOSPITAL_STAFF','ADMIN') NOT NULL,
  status        ENUM('ACTIVE','BLOCKED') NOT NULL DEFAULT 'ACTIVE',
  consent_given TINYINT(1) NOT NULL,
  consent_date  DATETIME(6),
  created_at    DATETIME(6) NOT NULL,
  CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE hospitals (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  name        VARCHAR(160) NOT NULL,
  address     VARCHAR(255) NOT NULL,
  latitude    DOUBLE NOT NULL,
  longitude   DOUBLE NOT NULL,
  phone       VARCHAR(30) NOT NULL,
  status      ENUM('PENDING','VERIFIED','REJECTED') NOT NULL DEFAULT 'PENDING',
  owner_id    BIGINT NOT NULL,                               -- staff member who registered it (0..1 hospital per user)
  created_at  DATETIME(6) NOT NULL,
  reviewed_at DATETIME(6),
  reviewed_by BIGINT,
  CONSTRAINT uk_hospital_owner UNIQUE (owner_id),
  CONSTRAINT uk_hospital_name_address UNIQUE (name, address),
  CONSTRAINT fk_hospital_owner    FOREIGN KEY (owner_id)    REFERENCES users(id),
  CONSTRAINT fk_hospital_reviewer FOREIGN KEY (reviewed_by) REFERENCES users(id),
  CONSTRAINT ck_hospital_lat CHECK (latitude  BETWEEN -90  AND 90),
  CONSTRAINT ck_hospital_lon CHECK (longitude BETWEEN -180 AND 180)
);
CREATE INDEX idx_hospital_status ON hospitals(status);

CREATE TABLE blood_requests (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  hospital_id      BIGINT NOT NULL,                          -- must be a VERIFIED hospital (enforced by the API)
  blood_group      ENUM('A_POS','A_NEG','B_POS','B_NEG','AB_POS','AB_NEG','O_POS','O_NEG') NOT NULL,
  units_needed     INT NOT NULL,
  urgency          ENUM('NORMAL','URGENT','CRITICAL') NOT NULL DEFAULT 'NORMAL',
  needed_by        DATE NOT NULL,
  notes            VARCHAR(500),
  status           ENUM('OPEN','FULFILLED','CANCELLED') NOT NULL DEFAULT 'OPEN',
  created_at       DATETIME(6) NOT NULL,
  closed_at        DATETIME(6),
  cancel_reason    VARCHAR(300),                             -- filled when an administrator cancels
  cancelled_by_admin TINYINT(1) NOT NULL DEFAULT 0,
  cancelled_by     BIGINT,                                   -- administrator who cancelled it (audit)
  CONSTRAINT fk_request_hospital FOREIGN KEY (hospital_id) REFERENCES hospitals(id),
  CONSTRAINT fk_request_cancelled_by FOREIGN KEY (cancelled_by) REFERENCES users(id),
  CONSTRAINT ck_request_units CHECK (units_needed BETWEEN 1 AND 50)
);
CREATE INDEX idx_request_status ON blood_requests(status);
CREATE INDEX idx_request_hospital ON blood_requests(hospital_id);

-- Donor profile, written by the mobile app through /api/donor/profile (US03). 0..1 per donor account.
CREATE TABLE donor_profiles (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT NOT NULL,
  blood_group ENUM('A_POS','A_NEG','B_POS','B_NEG','AB_POS','AB_NEG','O_POS','O_NEG'),
  birth_date  DATE,
  gender      ENUM('MALE','FEMALE'),
  latitude    DOUBLE,
  longitude   DOUBLE,
  available   TINYINT(1) NOT NULL DEFAULT 1,
  updated_at  DATETIME(6) NOT NULL,
  CONSTRAINT uk_donor_user UNIQUE (user_id),
  CONSTRAINT fk_donor_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Audit trail of administrator decisions (hospital approve/reject, block/unblock, request cancellation)
CREATE TABLE audit_logs (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  actor_id    BIGINT NOT NULL,
  actor_name  VARCHAR(120) NOT NULL,
  action      ENUM('HOSPITAL_APPROVED','HOSPITAL_REJECTED','USER_BLOCKED','USER_UNBLOCKED','REQUEST_CANCELLED_BY_ADMIN') NOT NULL,
  target_type VARCHAR(30) NOT NULL,
  target_id   BIGINT,
  details     VARCHAR(500),
  created_at  DATETIME(6) NOT NULL
);
CREATE INDEX idx_audit_created ON audit_logs(created_at);
CREATE INDEX idx_audit_action  ON audit_logs(action);
