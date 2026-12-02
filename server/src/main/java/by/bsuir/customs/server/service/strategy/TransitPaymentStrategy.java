package by.bsuir.customs.server.service.strategy;

import by.bsuir.customs.common.exception.CustomsCalculationException;
import by.bsuir.customs.common.model.CustomsDeclaration;
import by.bsuir.customs.common.model.CustomsFeeRate;
import by.bsuir.customs.common.model.TnvedCode;
import by.bsuir.customs.common.payment.AbstractCustomsPayment;
import by.bsuir.customs.common.payment.CustomsEscortFee;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Стратегия расчёта для процедуры ТР 80 (Таможенный транзит):
 * Пошлины и НДС не взимаются; при назначении сопровождения начисляется сбор за сопровождение (1020).
 */
public class TransitPaymentStrategy implements ProcedurePaymentStrategy {

    @Override
    public List<AbstractCustomsPayment> calculatePayments(
            CustomsDeclaration declaration,
            Map<String, TnvedCode> tnvedMap,
            Map<Integer, CustomsFeeRate> feeRateMap,
            BigDecimal eurUnitRateByn) throws CustomsCalculationException {

        List<AbstractCustomsPayment> result = new ArrayList<>();
        if (declaration.getEscortFeeRateId() != null && declaration.getEscortHours() > 0) {
            CustomsFeeRate escortRate = feeRateMap.get(declaration.getEscortFeeRateId());
            if (escortRate == null) {
                throw new CustomsCalculationException("Не найдена ставка сбора за таможенное сопровождение");
            }
            result.add(new CustomsEscortFee(
                    declaration.getId(),
                    escortRate.getRateByn(),
                    declaration.getEscortHours()
            ));
        } else {
            result.add(new CustomsEscortFee(declaration.getId(), BigDecimal.ZERO, 0));
        }
        return result;
    }
}