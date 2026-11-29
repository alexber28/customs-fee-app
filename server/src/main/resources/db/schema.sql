-- ============================================================================
-- Скрипт генерации базы данных customs_db
-- ============================================================================

DROP TABLE IF EXISTS declaration_status_history CASCADE;
DROP TABLE IF EXISTS declaration_payments CASCADE;
DROP TABLE IF EXISTS declaration_items CASCADE;
DROP TABLE IF EXISTS customs_declarations CASCADE;
DROP TABLE IF EXISTS organization_products CASCADE;
DROP TABLE IF EXISTS counterparties CASCADE;
DROP TABLE IF EXISTS tnved_codes CASCADE;
DROP TABLE IF EXISTS customs_fee_rates CASCADE;
DROP TABLE IF EXISTS currencies CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- 1. Пользователи системы (3 роли: DECLARANT, INSPECTOR, ADMIN)
CREATE TABLE users (
                           id              SERIAL PRIMARY KEY,
                           username        VARCHAR(50) UNIQUE NOT NULL,
                           password_hash   VARCHAR(255) NOT NULL,
                           full_name       VARCHAR(120) NOT NULL,
                           role            VARCHAR(20) NOT NULL CHECK (role IN ('DECLARANT', 'INSPECTOR', 'ADMIN')),
                           position_title  VARCHAR(100) NOT NULL DEFAULT 'Специалист',
                           is_active       BOOLEAN NOT NULL DEFAULT TRUE,
                           created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Справочник курсов валют НБ РБ
CREATE TABLE currencies (
                            code            CHAR(3) PRIMARY KEY,
                            numeric_code    CHAR(3) UNIQUE NOT NULL,
                            name            VARCHAR(60) NOT NULL,
                            scale           INTEGER NOT NULL DEFAULT 1 CHECK (scale > 0),
                            rate_to_byn     NUMERIC(12, 4) NOT NULL CHECK (rate_to_byn > 0),
                            updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Справочник ставок таможенных сборов (РБ)
CREATE TABLE customs_fee_rates (
                                   id                  SERIAL PRIMARY KEY,
                                   fee_code            VARCHAR(30) UNIQUE NOT NULL,
                                   payment_type_code   CHAR(4) NOT NULL CHECK (payment_type_code IN ('1010', '1020')),
                                   description         VARCHAR(255) NOT NULL,
                                   rate_byn            NUMERIC(12, 2) NOT NULL CHECK (rate_byn >= 0),
                                   unit_type           VARCHAR(20) NOT NULL CHECK (unit_type IN ('PER_DECLARATION', 'PER_HOUR')),
                                   updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 4. Классификатор ТН ВЭД ЕАЭС и ставок пошлин/акцизов/НДС
CREATE TABLE tnved_codes (
                             code                        CHAR(10) PRIMARY KEY,
                             name                        VARCHAR(300) NOT NULL,
                             fee_rate_id                 INTEGER NOT NULL REFERENCES customs_fee_rates(id) ON UPDATE CASCADE,
                             duty_rate_type              VARCHAR(15) NOT NULL CHECK (duty_rate_type IN ('AD_VALOREM', 'SPECIFIC', 'COMBINED')),
                             import_duty_percent         NUMERIC(6, 2) NOT NULL DEFAULT 0 CHECK (import_duty_percent >= 0),
                             import_duty_specific_eur    NUMERIC(10, 2) NOT NULL DEFAULT 0 CHECK (import_duty_specific_eur >= 0),
                             export_duty_percent         NUMERIC(6, 2) NOT NULL DEFAULT 0 CHECK (export_duty_percent >= 0),
                             excise_rate_byn             NUMERIC(10, 2) NOT NULL DEFAULT 0 CHECK (excise_rate_byn >= 0),
                             vat_rate_percent            NUMERIC(5, 2) NOT NULL DEFAULT 20.00 CHECK (vat_rate_percent IN (0, 10, 20))
);

-- 5. Справочник контрагентов (участников ВЭД)
CREATE TABLE counterparties (
                                id              SERIAL PRIMARY KEY,
                                tax_id          VARCHAR(30) UNIQUE NOT NULL,
                                name            VARCHAR(200) NOT NULL,
                                country_code    CHAR(2) NOT NULL,
                                address         VARCHAR(255) NOT NULL,
                                is_resident_by  BOOLEAN NOT NULL DEFAULT FALSE
);

-- 6. Справочник товаров организации (для автоподстановки декларантом)
CREATE TABLE organization_products (
                                       id                      SERIAL PRIMARY KEY,
                                       sku_article             VARCHAR(50) UNIQUE NOT NULL,
                                       commercial_name         VARCHAR(255) NOT NULL,
                                       tnved_code              CHAR(10) NOT NULL REFERENCES tnved_codes(code) ON UPDATE CASCADE,
                                       origin_country_code     CHAR(2) NOT NULL,
                                       unit_name               VARCHAR(20) NOT NULL DEFAULT 'ШТ',
                                       default_gross_weight_kg NUMERIC(12, 3) NOT NULL CHECK (default_gross_weight_kg > 0),
                                       default_net_weight_kg   NUMERIC(12, 3) NOT NULL CHECK (default_net_weight_kg > 0 AND default_net_weight_kg <= default_gross_weight_kg),
                                       default_unit_price      NUMERIC(14, 2) NOT NULL CHECK (default_unit_price > 0),
                                       default_currency_code   CHAR(3) NOT NULL REFERENCES currencies(code) ON UPDATE CASCADE
);

-- 7. Таможенные декларации (шапка документа: ИМ40, ЭК10, ТР80)
CREATE TABLE customs_declarations (
                                      id                          SERIAL PRIMARY KEY,
                                      registration_number         VARCHAR(30) UNIQUE,
                                      procedure_type              VARCHAR(10) NOT NULL CHECK (procedure_type IN ('IM40', 'EK10', 'TR80')),
                                      status                      VARCHAR(25) NOT NULL DEFAULT 'DRAFT'
                                          CHECK (status IN ('DRAFT', 'SUBMITTED', 'RETURNED', 'KT_ADJUSTED', 'RELEASED', 'REJECTED')),
                                      declarant_id                INTEGER NOT NULL REFERENCES users(id),
                                      inspector_id                INTEGER REFERENCES users(id),
                                      consignor_id                INTEGER NOT NULL REFERENCES counterparties(id),
                                      consignee_id                INTEGER NOT NULL REFERENCES counterparties(id),
                                      trading_country_code        CHAR(2) NOT NULL,
                                      dispatch_country_code       CHAR(2) NOT NULL,
                                      destination_country_code    CHAR(2) NOT NULL,
                                      incoterms_code              CHAR(3) NOT NULL DEFAULT 'DAP',
                                      transport_info              VARCHAR(100) NOT NULL DEFAULT 'АВТО',
                                      customs_office_code         VARCHAR(80) NOT NULL DEFAULT '06529 Минская региональная таможня',
                                      total_packages              INTEGER NOT NULL DEFAULT 1 CHECK (total_packages > 0),
                                      contract_currency_code      CHAR(3) NOT NULL REFERENCES currencies(code),
                                      applied_exchange_rate       NUMERIC(12, 4) NOT NULL CHECK (applied_exchange_rate > 0),
                                      transport_costs_currency    NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (transport_costs_currency >= 0),
                                      escort_fee_rate_id          INTEGER REFERENCES customs_fee_rates(id),
                                      escort_hours                INTEGER NOT NULL DEFAULT 0 CHECK (escort_hours >= 0),
                                      total_invoice_amount        NUMERIC(14, 2) NOT NULL DEFAULT 0,
                                      total_customs_value_byn     NUMERIC(14, 2) NOT NULL DEFAULT 0,
                                      total_fee_byn               NUMERIC(14, 2) NOT NULL DEFAULT 0,
                                      total_payments_byn          NUMERIC(14, 2) NOT NULL DEFAULT 0,
                                      inspector_comment           TEXT,
                                      created_at                  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                      submitted_at                TIMESTAMP,
                                      decided_at                  TIMESTAMP
);

-- 8. Товарные позиции декларации (Идентифицирующая связь: составной PK)
CREATE TABLE declaration_items (
                                   declaration_id          INTEGER NOT NULL REFERENCES customs_declarations(id) ON DELETE CASCADE,
                                   item_number             INTEGER NOT NULL CHECK (item_number BETWEEN 1 AND 999),
                                   product_id              INTEGER REFERENCES organization_products(id) ON DELETE SET NULL,
                                   tnved_code              CHAR(10) NOT NULL REFERENCES tnved_codes(code),
                                   description             VARCHAR(300) NOT NULL,
                                   origin_country_code     CHAR(2) NOT NULL,
                                   quantity                NUMERIC(12, 2) NOT NULL DEFAULT 1 CHECK (quantity > 0),
                                   unit_name               VARCHAR(20) NOT NULL DEFAULT 'ШТ',
                                   gross_weight_kg         NUMERIC(12, 3) NOT NULL CHECK (gross_weight_kg > 0),
                                   net_weight_kg           NUMERIC(12, 3) NOT NULL CHECK (net_weight_kg > 0 AND net_weight_kg <= gross_weight_kg),
                                   invoice_value_currency  NUMERIC(14, 2) NOT NULL CHECK (invoice_value_currency >= 0),
                                   commercial_doc_number   VARCHAR(80),
                                   allocated_transport_byn NUMERIC(14, 2) NOT NULL DEFAULT 0,
                                   kts_adjustment_byn      NUMERIC(14, 2) NOT NULL DEFAULT 0,
                                   customs_value_byn       NUMERIC(14, 2) NOT NULL DEFAULT 0,
                                   PRIMARY KEY (declaration_id, item_number)
);

-- 9. Исчисление таможенных сборов и платежей (Графа 47 и Графа B)
CREATE TABLE declaration_payments (
                                      id                  SERIAL PRIMARY KEY,
                                      declaration_id      INTEGER NOT NULL REFERENCES customs_declarations(id) ON DELETE CASCADE,
                                      item_number         INTEGER,
                                      payment_type_code   CHAR(4) NOT NULL CHECK (payment_type_code IN ('1010', '1020', '2010', '2030', '4010', '5010')),
                                      payment_name        VARCHAR(150) NOT NULL,
                                      tax_base            NUMERIC(14, 2) NOT NULL DEFAULT 0,
                                      rate_description    VARCHAR(60) NOT NULL,
                                      amount_byn          NUMERIC(14, 2) NOT NULL CHECK (amount_byn >= 0),
                                      FOREIGN KEY (declaration_id, item_number)
                                          REFERENCES declaration_items(declaration_id, item_number) ON DELETE CASCADE
);

-- 10. История смены статусов и решений по декларации (Журнал аудита)
CREATE TABLE declaration_status_history (
                                            id                  SERIAL PRIMARY KEY,
                                            declaration_id      INTEGER NOT NULL REFERENCES customs_declarations(id) ON DELETE CASCADE,
                                            changed_by_user_id  INTEGER NOT NULL REFERENCES users(id),
                                            old_status          VARCHAR(25),
                                            new_status          VARCHAR(25) NOT NULL,
                                            comment             TEXT,
                                            changed_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_decl_status ON customs_declarations(status);
CREATE INDEX idx_decl_procedure ON customs_declarations(procedure_type);
CREATE INDEX idx_decl_reg_num ON customs_declarations(registration_number);