package by.bsuir.customs.server.service.strategy;

import by.bsuir.customs.common.exception.CustomsCalculationException;
import by.bsuir.customs.common.model.CustomsDeclaration;
import by.bsuir.customs.common.model.CustomsFeeRate;
import by.bsuir.customs.common.model.DeclarationItem;
import by.bsuir.customs.common.model.TnvedCode;
import by.bsuir.customs.common.payment.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Стратегия расчёта платежей для процедуры ИМ 40 (Выпуск для внутреннего потребления):
 * 1) Таможенный сбор за совершение операций (1010) по наибольшей ставке группы ТН ВЭД партии;
 * 2) Ввозная таможенная пошлина (2010: адвалорная / специфическая / комбинированная);
 * 3) Акциз (4010, если ставка > 0);
 * 4) Ввозной НДС (5010) от суммы (ТС + Пошлина + Акциз).
 */
public class ImportPaymentStrategy implements ProcedurePaymentStrategy {

    @Override
    public List<AbstractCustomsPayment> calculatePayments(
            CustomsDeclaration declaration,
            Map<String, TnvedCode> tnvedMap,
            Map<Integer, CustomsFeeRate> feeRateMap,
            BigDecimal eurUnitRateByn) throws CustomsCalculationException {

        List<AbstractCustomsPayment> result = new ArrayList<>();
        BigDecimal maxOperationFeeRate = BigDecimal.ZERO;

        for (DeclarationItem item : declaration.getItems()) {
            TnvedCode tnved = tnvedMap.get(item.getTnvedCode());
            if (tnved == null) {
                throw new CustomsCalculationException("Код ТН ВЭД не найден в классификаторе: " + item.getTnvedCode());
            }

            CustomsFeeRate feeRate = feeRateMap.get(tnved.getFeeRateId());
            if (feeRate != null && feeRate.getRateByn().compareTo(maxOperationFeeRate) > 0) {
                maxOperationFeeRate = feeRate.getRateByn();
            }

            // 1. Ввозная пошлина (2010)
            ImportDutyPayment duty = new ImportDutyPayment(
                    declaration.getId(),
                    item.getItemNumber(),
                    item.getCustomsValueByn(),
                    tnved.getDutyRateType(),
                    tnved.getImportDutyPercent(),
                    tnved.getImportDutySpecificEur(),
                    item.getNetWeightKg(),
                    eurUnitRateByn
            );
            result.add(duty);

            // 2. Акциз (4010) — только для подакцизных позиций
            BigDecimal exciseAmount = BigDecimal.ZERO;
            if (tnved.getExciseRateByn() != null && tnved.getExciseRateByn().compareTo(BigDecimal.ZERO) > 0) {
                ExcisePayment excise = new ExcisePayment(
                        declaration.getId(),
                        item.getItemNumber(),
                        item.getQuantity(),
                        tnved.getExciseRateByn(),
                        item.getUnitName()
                );
                exciseAmount = excise.getAmountByn();
                result.add(excise);
            }

            // 3. Ввозной НДС (5010)
            ImportVatPayment vat = new ImportVatPayment(
                    declaration.getId(),
                    item.getItemNumber(),
                    item.getCustomsValueByn(),
                    duty.getAmountByn(),
                    exciseAmount,
                    tnved.getVatRatePercent()
            );
            result.add(vat);
        }

        if (!declaration.getItems().isEmpty()) {
            CustomsOperationFee opFee = new CustomsOperationFee(
                    declaration.getId(),
                    declaration.getTotalCustomsValueByn(),
                    maxOperationFeeRate
            );
            result.add(opFee);
        }

        Collections.sort(result);
        return result;
    }
}