-- ============================================================================
-- Стартовое наполнение БД customs_db
-- Пароли (SHA-256):
--   admin     -> admin123 (240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9)
--   declarant -> decl123  (d6f0c71ef0c88e45e4b3a2118fcb83b0def392d759c901e9d755d0e879028727)
--   inspector -> insp123  (5f92f6c19b58cf32bb2fb696b1f81d62d9fd0f7c61f29a2eb019582680f8c1d4)
-- ============================================================================

-- 1. Пользователи (3 роли)
INSERT INTO users (username, password_hash, full_name, role, position_title) VALUES
                                                                                 ('admin',     '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'Сидоров Алексей Викторович', 'ADMIN',     'Администратор АИС'),
                                                                                 ('declarant', 'd6f0c71ef0c88e45e4b3a2118fcb83b0def392d759c901e9d755d0e879028727', 'Иванов Иван Иванович',       'DECLARANT', 'Специалист по таможенному декларированию'),
                                                                                 ('inspector', '5f92f6c19b58cf32bb2fb696b1f81d62d9fd0f7c61f29a2eb019582680f8c1d4', 'Петров Пётр Сергеевич',      'INSPECTOR', 'Старший инспектор отдела таможенного оформления');

-- 2. Курсы валют НБ РБ
INSERT INTO currencies (code, numeric_code, name, scale, rate_to_byn) VALUES
                                                                          ('BYN', '933', 'Белорусский рубль', 1,   1.0000),
                                                                          ('USD', '840', 'Доллар США',        1,   3.3200),
                                                                          ('EUR', '978', 'Евро',              1,   3.5400),
                                                                          ('CNY', '156', 'Китайский юань',    10,  4.5800),
                                                                          ('RUB', '643', 'Российский рубль',  100, 3.4200);

-- 3. Ставки таможенных сборов РБ (актуальные категории)
INSERT INTO customs_fee_rates (id, fee_code, payment_type_code, description, rate_byn, unit_type) VALUES
                                                                                                      (1, 'OP_TECH_120',      '1010', 'Таможенный сбор за совершение таможенных операций (группы ТН ВЭД 27-29, 32-40, 71, 84-97)', 120.00, 'PER_DECLARATION'),
                                                                                                      (2, 'OP_OTHER_50',      '1010', 'Таможенный сбор за совершение таможенных операций (прочие группы товаров ТН ВЭД)',           50.00, 'PER_DECLARATION'),
                                                                                                      (3, 'ESCORT_CARRIER',   '1020', 'Таможенный сбор за сопровождение товаров (на транспорте перевозчика)',                       12.00, 'PER_HOUR'),
                                                                                                      (4, 'ESCORT_CUSTOMS_1', '1020', 'Таможенный сбор за сопровождение товаров (1 транспортное средство таможенного органа)',       60.00, 'PER_HOUR'),
                                                                                                      (5, 'ESCORT_CUSTOMS_2', '1020', 'Таможенный сбор за сопровождение товаров (2 транспортных средства таможенного органа)',      100.00, 'PER_HOUR');

SELECT setval('customs_fee_rates_id_seq', 5, true);

-- 4. Классификатор ТН ВЭД ЕАЭС (12 реальных позиций с разными типами пошлин, акцизом и НДС)
INSERT INTO tnved_codes (code, name, fee_rate_id, duty_rate_type, import_duty_percent, import_duty_specific_eur, export_duty_percent, excise_rate_byn, vat_rate_percent) VALUES
                                                                                                                                                                             ('8471300000', 'Машины вычислительные портативные массой не более 10 кг (ноутбуки)',             1, 'AD_VALOREM', 0.00,  0.00, 0.00, 0.00, 20.00),
                                                                                                                                                                             ('8708309109', 'Тормозные диски и части тормозных систем для моторных транспортных средств',     1, 'AD_VALOREM', 5.00,  0.00, 0.00, 0.00, 20.00),
                                                                                                                                                                             ('8517130000', 'Смартфоны и аппараты телефонные для сотовых сетей связи',                        1, 'AD_VALOREM', 5.00,  0.00, 0.00, 0.00, 20.00),
                                                                                                                                                                             ('3920102400', 'Плиты, листы, пленка из полимеров этилена ненапечатанные',                       1, 'COMBINED',   6.50,  0.30, 0.00, 0.00, 20.00),
                                                                                                                                                                             ('6403911300', 'Обувь с верхом из натуральной кожи, закрывающая лодыжку',                        2, 'COMBINED',  10.00,  1.80, 0.00, 0.00, 20.00),
                                                                                                                                                                             ('0808108002', 'Яблоки свежие прочие',                                                           2, 'SPECIFIC',   0.00,  0.10, 0.00, 0.00, 10.00),
                                                                                                                                                                             ('0901210001', 'Кофе жареный с кофеином в зернах',                                               2, 'COMBINED',   8.00,  0.20, 0.00, 0.00, 20.00),
                                                                                                                                                                             ('3004900002', 'Лекарственные средства расфасованные для розничной продажи',                     2, 'AD_VALOREM', 3.00,  0.00, 0.00, 0.00,  0.00),
                                                                                                                                                                             ('2710198200', 'Масла моторные синтетические и полусинтетические (подакцизные)',                 1, 'AD_VALOREM', 5.00,  0.00, 5.00, 0.95, 20.00),
                                                                                                                                                                             ('2204219400', 'Вина виноградные натуральные в сосудах емкостью не более 2 л (подакцизные)',     2, 'AD_VALOREM',12.50,  0.00, 0.00, 2.80, 20.00),
                                                                                                                                                                             ('4407119000', 'Лесоматериалы распиленные хвойных пород (сосна обыкновенная)',                   2, 'AD_VALOREM', 8.00,  0.00,10.00, 0.00, 20.00),
                                                                                                                                                                             ('9403301900', 'Мебель деревянная типа используемой в учреждениях и офисах',                     1, 'COMBINED',   9.00,  0.55, 0.00, 0.00, 20.00);

-- 5. Контрагенты (белорусские резиденты и зарубежные партнёры)
INSERT INTO counterparties (id, tax_id, name, country_code, address, is_resident_by) VALUES
                                                                                         (1, '190063577',   'ООО "Еврозапчасть"',           'BY', '220140, г. Минск, ул. Притыцкого, 62',           TRUE),
                                                                                         (2, '100211458',   'ОАО "БелЛесЭкспорт"',          'BY', '220030, г. Минск, пр-т Независимости, 44',       TRUE),
                                                                                         (3, 'DE811234567', 'AutoParts Berlin GmbH',        'DE', '10115 Berlin, Industriestrasse 14, Germany',     FALSE),
                                                                                         (4, 'CN914403001', 'Shenzhen TechTrade Co., Ltd.', 'CN', '518000 Shenzhen, Nanshan Hi-Tech Park, China',   FALSE),
                                                                                         (5, 'PL526104082', 'PolFruit Sp. z o.o.',          'PL', '02-676 Warszawa, ul. Postepu 18, Poland',        FALSE),
                                                                                         (6, '7708123456',  'ООО "ТрансЛогистик МСК"',      'RU', '125047, г. Москва, ул. Лесная, 9',               FALSE);

SELECT setval('counterparties_id_seq', 6, true);

-- 6. Справочник товаров организации
INSERT INTO organization_products (sku_article, commercial_name, tnved_code, origin_country_code, unit_name, default_gross_weight_kg, default_net_weight_kg, default_unit_price, default_currency_code) VALUES
                                                                                                                                                                                                            ('AP-BRK-01', 'Диск тормозной вентилируемый Bosch BD102',     '8708309109', 'DE', 'ШТ', 8.400,  8.000,   45.00, 'EUR'),
                                                                                                                                                                                                            ('AP-OIL-5W', 'Масло моторное синтетическое 5W-30 (канистра)','2710198200', 'DE', 'Л',  4.200,  3.800,   32.00, 'EUR'),
                                                                                                                                                                                                            ('IT-LPT-15', 'Ноутбук офисный TechBook Pro 15',              '8471300000', 'CN', 'ШТ', 2.300,  1.850,  520.00, 'USD'),
                                                                                                                                                                                                            ('IT-PHN-12', 'Смартфон SmartX 5G 256GB',                     '8517130000', 'CN', 'ШТ', 0.420,  0.210,  280.00, 'USD'),
                                                                                                                                                                                                            ('AG-APL-01', 'Яблоки свежие сорт Гала (ящик 15 кг)',         '0808108002', 'PL', 'ЯЩ', 16.000, 15.000,  12.50, 'EUR'),
                                                                                                                                                                                                            ('WD-PIN-50', 'Пиломатериал обрезной сосна 50х150х6000 мм',   '4407119000', 'BY', 'М3', 520.000,500.000,210.00, 'EUR');

-- 7. Пример готовой декларации (ИМ 40, статус SUBMITTED — чтобы сразу было что смотреть Инспектору)
INSERT INTO customs_declarations (
    id, registration_number, procedure_type, status, declarant_id, inspector_id,
    consignor_id, consignee_id, trading_country_code, dispatch_country_code, destination_country_code,
    incoterms_code, transport_info, total_packages, contract_currency_code, applied_exchange_rate,
    transport_costs_currency, total_invoice_amount, total_customs_value_byn, total_fee_byn, total_payments_byn,
    submitted_at
) VALUES (
             1, '06529/291126/0000001', 'IM40', 'SUBMITTED', 2, NULL,
             3, 1, 'DE', 'DE', 'BY',
             'DAP', 'АВТО AA4521-7', 20, 'EUR', 3.5400,
             500.00, 9000.00, 33630.00, 120.00, 8863.80,
             CURRENT_TIMESTAMP
         );

SELECT setval('customs_declarations_id_seq', 1, true);

INSERT INTO declaration_items (
    declaration_id, item_number, product_id, tnved_code, description, origin_country_code,
    quantity, unit_name, gross_weight_kg, net_weight_kg, invoice_value_currency,
    commercial_doc_number, allocated_transport_byn, kts_adjustment_byn, customs_value_byn
) VALUES (
             1, 1, 1, '8708309109', 'Диск тормозной вентилируемый Bosch BD102 (200 шт.)', 'DE',
             200, 'ШТ', 1680.000, 1600.000, 9000.00,
             'INV-2026/114 от 25.11.2026', 1770.00, 0.00, 33630.00
         );

INSERT INTO declaration_payments (declaration_id, item_number, payment_type_code, payment_name, tax_base, rate_description, amount_byn) VALUES
                                                                                                                                            (1, NULL, '1010', 'Таможенный сбор за совершение таможенных операций', 33630.00, '120.00 BYN', 120.00),
                                                                                                                                            (1, 1,    '2010', 'Ввозная таможенная пошлина',                        33630.00, '5.00 %',     1681.50),
                                                                                                                                            (1, 1,    '5010', 'Налог на добавленную стоимость (НДС)',              35311.50, '20.00 %',    7062.30);

INSERT INTO declaration_status_history (declaration_id, changed_by_user_id, old_status, new_status, comment) VALUES
                                                                                                                 (1, 2, NULL,    'DRAFT',     'Создан черновик декларации'),
                                                                                                                 (1, 2, 'DRAFT', 'SUBMITTED', 'Форматно-логический контроль пройден, подана на проверку');