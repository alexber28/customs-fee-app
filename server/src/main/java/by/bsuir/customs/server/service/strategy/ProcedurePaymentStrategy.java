package by.bsuir.customs.server.service.strategy;

import by.bsuir.customs.common.exception.CustomsCalculationException;
import by.bsuir.customs.common.model.CustomsDeclaration;
import by.bsuir.customs.common.model.CustomsFeeRate;
import by.bsuir.customs.common.model.TnvedCode;
import by.bsuir.customs.common.payment.AbstractCustomsPayment;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Паттерн Strategy: алгоритм исчисления таможенных сборов и платежей в зависимости от процедуры.
 */
public interface ProcedurePaymentStrategy {
    List<AbstractCustomsPayment> calculatePayments(
            CustomsDeclaration declaration,
            Map<String, TnvedCode> tnvedMap,
            Map<Integer, CustomsFeeRate> feeRateMap,
            BigDecimal eurUnitRateByn
    ) throws CustomsCalculationException;
}