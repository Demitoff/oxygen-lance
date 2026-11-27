package ru.course.lance.model;

import java.time.LocalDateTime;

public record User(long id, String username, String passwordHash, String salt,
                   String rawPassword, Role role, LocalDateTime createdAt) {
    public enum Role { USER, ADMIN }
}