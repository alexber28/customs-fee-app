package by.bsuir.customs.common.dto;

import by.bsuir.customs.common.model.User;

import java.io.Serializable;

public record UserManageRequestDto(User user, String rawPassword) implements Serializable {
}