package by.bsuir.customs.common.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Map;

/**
 * Запрос инспектора на КТС: карта (itemNumber -> сумма корректировки в BYN) + обоснование.
 */
public record KtsAdjustmentDto(
        int declarationId,
        Map<Integer, BigDecimal> itemAdjustmentsByn,
        String comment
) implements Serializable {
}