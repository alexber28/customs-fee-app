package by.bsuir.customs.common.dto;

import by.bsuir.customs.common.model.User;

import java.io.Serializable;

public record LoginResponseDto(String sessionToken, User user) implements Serializable {
}