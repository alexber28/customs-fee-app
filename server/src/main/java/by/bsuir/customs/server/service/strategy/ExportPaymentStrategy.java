package by.bsuir.customs.server.service.strategy;

import by.bsuir.customs.common.exception.CustomsCalculationException;
import by.bsuir.customs.common.model.CustomsDeclaration;
import by.bsuir.customs.common.model.CustomsFeeRate;
import by.bsuir.customs.common.model.DeclarationItem;
import by.bsuir.customs.common.model.TnvedCode;
import by.bsuir.customs.common.payment.AbstractCustomsPayment;
import by.bsuir.customs.common.payment.CustomsOperationFee;
import by.bsuir.customs.common.payment.ExportDutyPayment;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Стратегия расчёта платежей для процедуры ЭК 10 (Экспорт):
 * Применяется вывозная таможенная пошлина (2030). Если хотя бы один товар облагается вывозной пошлиной,
 * начисляется таможенный сбор за совершение таможенных операций (1010); НДС при экспорте = 0%.
 */
public class ExportPaymentStrategy implements ProcedurePaymentStrategy {

    @Override
    public List<AbstractCustomsPayment> calculatePayments(
            CustomsDeclaration declaration,
            Map<String, TnvedCode> tnvedMap,
            Map<Integer, CustomsFeeRate> feeRateMap,
            BigDecimal eurUnitRateByn) throws CustomsCalculationException {

        List<AbstractCustomsPayment> result = new ArrayList<>();
        BigDecimal maxOperationFeeRate = BigDecimal.ZERO;
        boolean hasExportDuty = false;

        for (DeclarationItem item : declaration.getItems()) {
            TnvedCode tnved = tnvedMap.get(item.getTnvedCode());
            if (tnved == null) {
                throw new CustomsCalculationException("Код ТН ВЭД не найден в классификаторе: " + item.getTnvedCode());
            }

            if (tnved.getExportDutyPercent() != null && tnved.getExportDutyPercent().compareTo(BigDecimal.ZERO) > 0) {
                hasExportDuty = true;
                CustomsFeeRate feeRate = feeRateMap.get(tnved.getFeeRateId());
                if (feeRate != null && feeRate.getRateByn().compareTo(maxOperationFeeRate) > 0) {
                    maxOperationFeeRate = feeRate.getRateByn();
                }

                ExportDutyPayment exportDuty = new ExportDutyPayment(
                        declaration.getId(),
                        item.getItemNumber(),
                        item.getCustomsValueByn(),
                        tnved.getExportDutyPercent()
                );
                result.add(exportDuty);
            }
        }

        if (!declaration.getItems().isEmpty()) {
            BigDecimal appliedFee = hasExportDuty ? maxOperationFeeRate : BigDecimal.ZERO;
            result.add(new CustomsOperationFee(
                    declaration.getId(),
                    declaration.getTotalCustomsValueByn(),
                    appliedFee
            ));
        }

        Collections.sort(result);
        return result;
    }
}