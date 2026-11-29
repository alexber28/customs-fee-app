package by.bsuir.customs.common.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record PaymentReportSummaryDto(
        LocalDate periodFrom,
        LocalDate periodTo,
        int totalDeclarationsCount,
        int releasedDeclarationsCount,
        BigDecimal totalFeesByn,        // 1010 + 1020
        BigDecimal totalDutiesByn,      // 2010 + 2030
        BigDecimal totalExciseByn,      // 4010
        BigDecimal totalVatByn,         // 5010
        BigDecimal grandTotalByn,
        Map<String, BigDecimal> totalsByProcedure // IM40, EK10, TR80 -> BYN
) implements Serializable {

    public record ReportRequest(LocalDate dateFrom, LocalDate dateTo) implements Serializable {
    }
}