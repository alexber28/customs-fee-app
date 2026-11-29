package by.bsuir.customs.common.dto;

import java.io.Serializable;

public record ExportDocumentDto(
        String registrationNumber,
        String xmlFileName,
        String xmlContent,
        String htmlFileName,
        String htmlContent
) implements Serializable {
}