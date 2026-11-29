package by.bsuir.customs.common.dto;

import java.io.Serializable;
import java.util.List;

public record ValidationResultDto(boolean valid, List<String> errors) implements Serializable {
}