package by.bsuir.customs.server.service;

import by.bsuir.customs.common.dto.ValidationResultDto;
import by.bsuir.customs.common.enums.ProcedureType;
import by.bsuir.customs.common.model.CustomsDeclaration;
import by.bsuir.customs.common.model.DeclarationItem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис форматно-логического контроля (ФЛК) таможенной декларации перед подачей.
 */
public class ValidationService {

    public ValidationResultDto validate(CustomsDeclaration d) {
        List<String> errors = new ArrayList<>();
        if (d == null) {
            return new ValidationResultDto(false, List.of("Объект декларации отсутствует"));
        }

        if (d.getProcedureType() == null) {
            errors.add("Графа 1: не указана таможенная процедура (ИМ 40 / ЭК 10 / ТР 80).");
        }
        if (d.getConsignorId() == null) {
            errors.add("Графа 2: не выбран отправитель товаров.");
        }
        if (d.getConsigneeId() == null) {
            errors.add("Графа 8: не выбран получатель товаров.");
        }
        if (d.getConsignorId() != null && d.getConsignorId().equals(d.getConsigneeId())) {
            errors.add("Графы 2 и 8: отправитель и получатель не могут совпадать.");
        }
        if (isInvalidCountry(d.getTradingCountryCode())) {
            errors.add("Графа 11: некорректный двухбуквенный код торгующей страны.");
        }
        if (isInvalidCountry(d.getDispatchCountryCode())) {
            errors.add("Графа 15: некорректный двухбуквенный код страны отправления.");
        }
        if (isInvalidCountry(d.getDestinationCountryCode())) {
            errors.add("Графа 17: некорректный двухбуквенный код страны назначения.");
        }
        if (d.getTotalPackages() <= 0) {
            errors.add("Графа 6: общее количество грузовых мест должно быть больше 0.");
        }
        if (d.getContractCurrencyCode() == null || d.getContractCurrencyCode().trim().length() != 3) {
            errors.add("Графа 22: не указан трёхбуквенный код валюты контракта.");
        }
        if (d.getTransportCostsCurrency() == null || d.getTransportCostsCurrency().compareTo(BigDecimal.ZERO) < 0) {
            errors.add("Транспортные расходы не могут быть отрицательными.");
        }
        if (d.getProcedureType() == ProcedureType.TR80 && d.getEscortFeeRateId() != null && d.getEscortHours() <= 0) {
            errors.add("Процедура ТР 80: при выбранном таможенном сопровождении количество часов должно быть > 0.");
        }

        List<DeclarationItem> items = d.getItems();
        if (items == null || items.isEmpty()) {
            errors.add("Графа 5 / Раздел товаров: декларация должна содержать хотя бы 1 товарную позицию.");
        } else if (items.size() > 999) {
            errors.add("Графа 5: количество товаров в одной ДТ не может превышать 999 позиций.");
        } else {
            for (int i = 0; i < items.size(); i++) {
                DeclarationItem item = items.get(i);
                String prefix = "Товар №" + (i + 1) + ": ";
                if (item.getTnvedCode() == null || !item.getTnvedCode().trim().matches("\\d{10}")) {
                    errors.add(prefix + "Графа 33 — код ТН ВЭД должен состоять ровно из 10 цифр.");
                }
                if (item.getDescription() == null || item.getDescription().isBlank()) {
                    errors.add(prefix + "Графа 31 — не заполнено наименование и описание товара.");
                }
                if (isInvalidCountry(item.getOriginCountryCode())) {
                    errors.add(prefix + "Графа 34 — некорректный код страны происхождения.");
                }
                if (item.getQuantity() == null || item.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
                    errors.add(prefix + "Графа 41 — количество товара должно быть больше 0.");
                }
                if (item.getGrossWeightKg() == null || item.getGrossWeightKg().compareTo(BigDecimal.ZERO) <= 0) {
                    errors.add(prefix + "Графа 35 — вес брутто должен быть больше 0 кг.");
                }
                if (item.getNetWeightKg() == null || item.getNetWeightKg().compareTo(BigDecimal.ZERO) <= 0) {
                    errors.add(prefix + "Графа 38 — вес нетто должен быть больше 0 кг.");
                }
                if (item.getGrossWeightKg() != null && item.getNetWeightKg() != null
                        && item.getNetWeightKg().compareTo(item.getGrossWeightKg()) > 0) {
                    errors.add(prefix + "Графы 35 и 38 — вес нетто (" + item.getNetWeightKg()
                            + " кг) не может превышать вес брутто (" + item.getGrossWeightKg() + " кг).");
                }
                if (item.getInvoiceValueCurrency() == null || item.getInvoiceValueCurrency().compareTo(BigDecimal.ZERO) <= 0) {
                    errors.add(prefix + "Графа 42 — фактурная стоимость товара должна быть больше 0.");
                }
            }
        }

        if (d.getPayments() == null || d.getPayments().isEmpty()) {
            errors.add("Графа 47: не выполнен расчёт таможенных сборов и платежей.");
        }

        return new ValidationResultDto(errors.isEmpty(), errors);
    }

    private boolean isInvalidCountry(String code) {
        return code == null || !code.trim().matches("[A-Za-z]{2}");
    }
}