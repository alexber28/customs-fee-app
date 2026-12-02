package by.bsuir.customs.server.service;

import by.bsuir.customs.common.enums.DutyRateType;
import by.bsuir.customs.common.enums.FeeUnitType;
import by.bsuir.customs.common.enums.ProcedureType;
import by.bsuir.customs.common.exception.CustomsCalculationException;
import by.bsuir.customs.common.model.*;
import by.bsuir.customs.common.payment.AbstractCustomsPayment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тестирование расчёта таможенной стоимости, сборов и платежей (CalculationService)")
class CalculationServiceTest {

    private CalculationService calculationService;
    private Currency eurCurrency;
    private BigDecimal eurRate;
    private Map<Integer, CustomsFeeRate> feeRateMap;
    private Map<String, TnvedCode> tnvedMap;

    @BeforeEach
    void setUp() {
        calculationService = new CalculationService(null, null, null);
        eurRate = new BigDecimal("3.5400");
        eurCurrency = new Currency("EUR", "978", "Евро", 1, eurRate);

        feeRateMap = new HashMap<>();
        feeRateMap.put(1, new CustomsFeeRate(1, "OP_TECH_120", "1010",
                "Сбор за таможенные операции (техн. группы)", new BigDecimal("120.00"), FeeUnitType.PER_DECLARATION));
        feeRateMap.put(2, new CustomsFeeRate(2, "OP_OTHER_50", "1010",
                "Сбор за таможенные операции (прочие группы)", new BigDecimal("50.00"), FeeUnitType.PER_DECLARATION));
        feeRateMap.put(4, new CustomsFeeRate(4, "ESCORT_CUSTOMS_1", "1020",
                "Сбор за сопровождение (1 авто таможни)", new BigDecimal("60.00"), FeeUnitType.PER_HOUR));

        tnvedMap = new HashMap<>();

        // 1. Тормозные диски: сбор 120 BYN, адвалорная пошлина 5%, НДС 20%
        TnvedCode brakeDiscs = new TnvedCode();
        brakeDiscs.setCode("8708309109");
        brakeDiscs.setName("Тормозные диски");
        brakeDiscs.setFeeRateId(1);
        brakeDiscs.setDutyRateType(DutyRateType.AD_VALOREM);
        brakeDiscs.setImportDutyPercent(new BigDecimal("5.00"));
        brakeDiscs.setVatRatePercent(new BigDecimal("20.00"));
        tnvedMap.put(brakeDiscs.getCode(), brakeDiscs);

        // 2. Яблоки: сбор 50 BYN, специфическая пошлина 0.10 EUR/кг, льготный НДС 10%
        TnvedCode apples = new TnvedCode();
        apples.setCode("0808108002");
        apples.setName("Яблоки свежие");
        apples.setFeeRateId(2);
        apples.setDutyRateType(DutyRateType.SPECIFIC);
        apples.setImportDutySpecificEur(new BigDecimal("0.10"));
        apples.setVatRatePercent(new BigDecimal("10.00"));
        tnvedMap.put(apples.getCode(), apples);

        // 3. Кожаная обувь: сбор 50 BYN, комбинированная пошлина (10%, но не менее 1.80 EUR/кг), НДС 20%
        TnvedCode shoes = new TnvedCode();
        shoes.setCode("6403911300");
        shoes.setName("Обувь кожаная");
        shoes.setFeeRateId(2);
        shoes.setDutyRateType(DutyRateType.COMBINED);
        shoes.setImportDutyPercent(new BigDecimal("10.00"));
        shoes.setImportDutySpecificEur(new BigDecimal("1.80"));
        shoes.setVatRatePercent(new BigDecimal("20.00"));
        tnvedMap.put(shoes.getCode(), shoes);

        // 4. Моторное масло (подакцизный товар): сбор 120 BYN, пошлина 5%, акциз 0.95 BYN/л, НДС 20%
        TnvedCode motorOil = new TnvedCode();
        motorOil.setCode("2710198200");
        motorOil.setName("Масло моторное");
        motorOil.setFeeRateId(1);
        motorOil.setDutyRateType(DutyRateType.AD_VALOREM);
        motorOil.setImportDutyPercent(new BigDecimal("5.00"));
        motorOil.setExciseRateByn(new BigDecimal("0.95"));
        motorOil.setVatRatePercent(new BigDecimal("20.00"));
        tnvedMap.put(motorOil.getCode(), motorOil);

        // 5. Лесоматериалы (для экспорта): сбор 50 BYN, экспортная пошлина 10%
        TnvedCode timber = new TnvedCode();
        timber.setCode("4407119000");
        timber.setName("Пиломатериалы хвойные");
        timber.setFeeRateId(2);
        timber.setDutyRateType(DutyRateType.AD_VALOREM);
        timber.setExportDutyPercent(new BigDecimal("10.00"));
        tnvedMap.put(timber.getCode(), timber);
    }

    @Test
    @DisplayName("ИМ 40: распределение транспорта по весу брутто и выбор наибольшей ставки сбора (120 BYN)")
    void testImportTransportAllocationAndMaxFeeSelection() throws CustomsCalculationException {
        CustomsDeclaration decl = new CustomsDeclaration();
        decl.setProcedureType(ProcedureType.IM40);
        decl.setContractCurrencyCode("EUR");
        decl.setTransportCostsCurrency(new BigDecimal("1000.00")); // 3540.00 BYN общих трансп. расходов

        // Позиция 1: 300 кг брутто (30% транспорта = 1062.00 BYN), группа со сбором 120 BYN
        DeclarationItem item1 = buildItem(1, "8708309109", "300.000", "280.000", "2000.00", "100");
        // Позиция 2: 700 кг брутто (70% транспорта = 2478.00 BYN), группа со сбором 50 BYN
        DeclarationItem item2 = buildItem(2, "0808108002", "700.000", "650.000", "1000.00", "50");

        decl.setItems(List.of(item1, item2));

        calculationService.performCalculation(decl, eurCurrency, eurRate, tnvedMap, feeRateMap);

        assertEquals(new BigDecimal("1062.00"), item1.getAllocatedTransportByn());
        assertEquals(new BigDecimal("2478.00"), item2.getAllocatedTransportByn());

        // ТС позиции 1 = 2000*3.54 + 1062 = 8142.00 BYN; ТС позиции 2 = 1000*3.54 + 2478 = 6018.00 BYN
        assertEquals(new BigDecimal("8142.00"), item1.getCustomsValueByn());
        assertEquals(new BigDecimal("6018.00"), item2.getCustomsValueByn());
        assertEquals(new BigDecimal("14160.00"), decl.getTotalCustomsValueByn());

        // Из ставок 120 BYN и 50 BYN должна выбраться наибольшая — 120.00 BYN
        assertEquals(new BigDecimal("120.00"), decl.getTotalFeeByn());
    }

    @Test
    @DisplayName("ИМ 40: комбинированная пошлина выбирает специфическую составляющую, если она выше процентной")
    void testCombinedDutySelectsSpecificMinimum() throws CustomsCalculationException {
        CustomsDeclaration decl = new CustomsDeclaration();
        decl.setProcedureType(ProcedureType.IM40);
        decl.setContractCurrencyCode("EUR");
        decl.setTransportCostsCurrency(BigDecimal.ZERO);

        // Фактурная стоимость 1000 EUR (3540 BYN -> 10% = 354 BYN), вес нетто 200 кг (200 * 1.80 * 3.54 = 1274.40 BYN)
        DeclarationItem shoesItem = buildItem(1, "6403911300", "220.000", "200.000", "1000.00", "150");
        decl.setItems(List.of(shoesItem));

        calculationService.performCalculation(decl, eurCurrency, eurRate, tnvedMap, feeRateMap);

        AbstractCustomsPayment duty = findPaymentByCode(decl.getPayments(), "2010");
        assertNotNull(duty);
        assertEquals(new BigDecimal("1274.40"), duty.getAmountByn(),
                "Должна примениться специфическая составляющая 1.80 EUR/кг");
    }

    @Test
    @DisplayName("ИМ 40: расчёт акциза и включение пошлины + акциза в базу НДС (ст. 99 НК РБ)")
    void testExciseAndImportVatTaxBase() throws CustomsCalculationException {
        CustomsDeclaration decl = new CustomsDeclaration();
        decl.setProcedureType(ProcedureType.IM40);
        decl.setContractCurrencyCode("EUR");
        decl.setTransportCostsCurrency(BigDecimal.ZERO);

        // 1000 литров масла на сумму 2000 EUR -> ТС = 7080.00 BYN
        // Пошлина 5% = 354.00 BYN; Акциз = 1000 * 0.95 = 950.00 BYN
        // База НДС = 7080 + 354 + 950 = 8384.00 BYN; НДС 20% = 1676.80 BYN
        DeclarationItem oilItem = buildItem(1, "2710198200", "920.000", "880.000", "2000.00", "1000");
        oilItem.setUnitName("Л");
        decl.setItems(List.of(oilItem));

        calculationService.performCalculation(decl, eurCurrency, eurRate, tnvedMap, feeRateMap);

        AbstractCustomsPayment excise = findPaymentByCode(decl.getPayments(), "4010");
        AbstractCustomsPayment vat = findPaymentByCode(decl.getPayments(), "5010");

        assertEquals(new BigDecimal("950.00"), excise.getAmountByn());
        assertEquals(new BigDecimal("8384.00"), vat.getTaxBase());
        assertEquals(new BigDecimal("1676.80"), vat.getAmountByn());
        // Итого = сбор 120 + пошлина 354 + акциз 950 + НДС 1676.80 = 3100.80 BYN
        assertEquals(new BigDecimal("3100.80"), decl.getTotalPaymentsByn());
    }

    @Test
    @DisplayName("ЭК 10: экспорт с вывозной пошлиной начисляет пошлину 2030 и сбор 1010, без НДС")
    void testExportWithExportDuty() throws CustomsCalculationException {
        CustomsDeclaration decl = new CustomsDeclaration();
        decl.setProcedureType(ProcedureType.EK10);
        decl.setContractCurrencyCode("EUR");
        decl.setTransportCostsCurrency(BigDecimal.ZERO);

        // Пиломатериалы на 5000 EUR -> ТС = 17700.00 BYN; вывозная пошлина 10% = 1770.00 BYN; сбор = 50.00 BYN
        DeclarationItem timberItem = buildItem(1, "4407119000", "10000.000", "9800.000", "5000.00", "20");
        decl.setItems(List.of(timberItem));

        calculationService.performCalculation(decl, eurCurrency, eurRate, tnvedMap, feeRateMap);

        assertEquals(new BigDecimal("50.00"), decl.getTotalFeeByn());
        assertEquals(new BigDecimal("1820.00"), decl.getTotalPaymentsByn());
        assertNull(findPaymentByCode(decl.getPayments(), "5010"), "При экспорте ввозной НДС начисляться не должен");
    }

    @Test
    @DisplayName("ТР 80: таможенный транзит начисляет только почасовой сбор за сопровождение (1020)")
    void testTransitEscortFeeCalculation() throws CustomsCalculationException {
        CustomsDeclaration decl = new CustomsDeclaration();
        decl.setProcedureType(ProcedureType.TR80);
        decl.setContractCurrencyCode("EUR");
        decl.setEscortFeeRateId(4); // 60 BYN/час
        decl.setEscortHours(4);     // 4 часа -> 240 BYN

        DeclarationItem item = buildItem(1, "8708309109", "500.000", "480.000", "3000.00", "100");
        decl.setItems(List.of(item));

        calculationService.performCalculation(decl, eurCurrency, eurRate, tnvedMap, feeRateMap);

        assertEquals(new BigDecimal("240.00"), decl.getTotalFeeByn());
        assertEquals(new BigDecimal("240.00"), decl.getTotalPaymentsByn());
        assertEquals(1, decl.getPayments().size());
        assertEquals("1020", decl.getPayments().getFirst().getPaymentTypeCode());
    }

    @Test
    @DisplayName("КТС инспектора: увеличение таможенной стоимости автоматически пересчитывает пошлину и НДС")
    void testKtsAdjustmentRecalculation() throws CustomsCalculationException {
        CustomsDeclaration decl = new CustomsDeclaration();
        decl.setProcedureType(ProcedureType.IM40);
        decl.setContractCurrencyCode("EUR");
        decl.setTransportCostsCurrency(BigDecimal.ZERO);

        DeclarationItem item = buildItem(1, "8708309109", "100.000", "95.000", "1000.00", "20");
        decl.setItems(List.of(item));

        calculationService.performCalculation(decl, eurCurrency, eurRate, tnvedMap, feeRateMap);
        BigDecimal initialTotal = decl.getTotalPaymentsByn(); // Сбор 120 + Пошлина 177 + НДС 743.40 = 1040.40

        // Инспектор доначисляет +2000.00 BYN по КТС -> доп. пошлина 100 BYN и доп. НДС 420 BYN (+520 BYN)
        item.setKtsAdjustmentByn(new BigDecimal("2000.00"));
        calculationService.performCalculation(decl, eurCurrency, eurRate, tnvedMap, feeRateMap);

        assertEquals(new BigDecimal("5540.00"), item.getCustomsValueByn());
        assertEquals(initialTotal.add(new BigDecimal("520.00")), decl.getTotalPaymentsByn());
    }

    @Test
    @DisplayName("Исключение CustomsCalculationException при неизвестном коде ТН ВЭД")
    void testUnknownTnvedThrowsException() {
        CustomsDeclaration decl = new CustomsDeclaration();
        decl.setProcedureType(ProcedureType.IM40);
        decl.setContractCurrencyCode("EUR");
        decl.setItems(List.of(buildItem(1, "9999999999", "10.000", "9.000", "100.00", "1")));

        assertThrows(CustomsCalculationException.class,
                () -> calculationService.performCalculation(decl, eurCurrency, eurRate, tnvedMap, feeRateMap));
    }

    private DeclarationItem buildItem(int num, String tnved, String gross, String net, String invoice, String qty) {
        DeclarationItem item = new DeclarationItem();
        item.setItemNumber(num);
        item.setTnvedCode(tnved);
        item.setDescription("Тестовый товар №" + num);
        item.setOriginCountryCode("DE");
        item.setGrossWeightKg(new BigDecimal(gross));
        item.setNetWeightKg(new BigDecimal(net));
        item.setInvoiceValueCurrency(new BigDecimal(invoice));
        item.setQuantity(new BigDecimal(qty));
        return item;
    }

    private AbstractCustomsPayment findPaymentByCode(List<AbstractCustomsPayment> payments, String code) {
        return payments.stream()
                .filter(p -> code.equals(p.getPaymentTypeCode()))
                .findFirst()
                .orElse(null);
    }
}