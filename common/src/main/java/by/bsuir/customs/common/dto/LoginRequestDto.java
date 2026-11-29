package by.bsuir.customs.common.dto;

import java.io.Serializable;

public record LoginRequestDto(String username, String password) implements Serializable {
}