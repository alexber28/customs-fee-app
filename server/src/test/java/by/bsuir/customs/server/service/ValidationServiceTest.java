package by.bsuir.customs.server.service;

import by.bsuir.customs.common.dto.ValidationResultDto;
import by.bsuir.customs.common.enums.ProcedureType;
import by.bsuir.customs.common.model.CustomsDeclaration;
import by.bsuir.customs.common.model.DeclarationItem;
import by.bsuir.customs.common.payment.CustomsOperationFee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тестирование форматно-логического контроля ДТ (ValidationService)")
class ValidationServiceTest {

    private ValidationService validationService;

    @BeforeEach
    void setUp() {
        validationService = new ValidationService();
    }

    @Test
    @DisplayName("ФЛК: корректно заполненная декларация проходит проверку без замечаний")
    void testValidDeclarationPassesFlk() {
        CustomsDeclaration decl = createValidSampleDeclaration();
        ValidationResultDto result = validationService.validate(decl);

        assertTrue(result.valid(), "Ожидалось успешное прохождение ФЛК");
        assertTrue(result.errors().isEmpty());
    }

    @Test
    @DisplayName("ФЛК: ошибка, если вес нетто (гр. 38) превышает вес брутто (гр. 35)")
    void testNetWeightGreaterThanGrossWeightFails() {
        CustomsDeclaration decl = createValidSampleDeclaration();
        decl.getItems().getFirst().setGrossWeightKg(new BigDecimal("100.000"));
        decl.getItems().getFirst().setNetWeightKg(new BigDecimal("125.500"));

        ValidationResultDto result = validationService.validate(decl);

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.contains("Графы 35 и 38")));
    }

    @Test
    @DisplayName("ФЛК: ошибка при совпадении отправителя с получателем и неверной длине кода ТН ВЭД")
    void testSamePartiesAndInvalidTnvedCodeFails() {
        CustomsDeclaration decl = createValidSampleDeclaration();
        decl.setConsignorId(5);
        decl.setConsigneeId(5);
        decl.getItems().getFirst().setTnvedCode("870830"); // 6 цифр вместо 10

        ValidationResultDto result = validationService.validate(decl);

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.contains("Графы 2 и 8")));
        assertTrue(result.errors().stream().anyMatch(e -> e.contains("Графа 33")));
    }

    @Test
    @DisplayName("ФЛК: ошибка при отсутствии товарных позиций в декларации (Графа 5)")
    void testEmptyItemsListFails() {
        CustomsDeclaration decl = createValidSampleDeclaration();
        decl.setItems(List.of());

        ValidationResultDto result = validationService.validate(decl);

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.contains("Графа 5")));
    }

    @Test
    @DisplayName("ФЛК: ошибка для процедуры ТР 80 при выбранном сопровождении с 0 часов")
    void testTransitEscortZeroHoursFails() {
        CustomsDeclaration decl = createValidSampleDeclaration();
        decl.setProcedureType(ProcedureType.TR80);
        decl.setEscortFeeRateId(4);
        decl.setEscortHours(0);

        ValidationResultDto result = validationService.validate(decl);

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.contains("ТР 80")));
    }

    private CustomsDeclaration createValidSampleDeclaration() {
        CustomsDeclaration d = new CustomsDeclaration();
        d.setId(1);
        d.setProcedureType(ProcedureType.IM40);
        d.setConsignorId(3);
        d.setConsigneeId(1);
        d.setTradingCountryCode("DE");
        d.setDispatchCountryCode("DE");
        d.setDestinationCountryCode("BY");
        d.setTotalPackages(10);
        d.setContractCurrencyCode("EUR");
        d.setTransportCostsCurrency(new BigDecimal("250.00"));

        DeclarationItem item = new DeclarationItem();
        item.setItemNumber(1);
        item.setTnvedCode("8708309109");
        item.setDescription("Тормозные диски");
        item.setOriginCountryCode("DE");
        item.setQuantity(new BigDecimal("50"));
        item.setGrossWeightKg(new BigDecimal("420.000"));
        item.setNetWeightKg(new BigDecimal("400.000"));
        item.setInvoiceValueCurrency(new BigDecimal("2250.00"));

        d.setItems(List.of(item));
        d.setPayments(List.of(new CustomsOperationFee(1, new BigDecimal("8850.00"), new BigDecimal("120.00"))));
        return d;
    }
}