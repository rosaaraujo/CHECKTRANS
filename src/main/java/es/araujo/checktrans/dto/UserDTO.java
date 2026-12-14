package es.araujo.checktrans.dto;

import es.araujo.checktrans.domain.enums.UserRole;

public record UserDTO(Long id, String username, String fullName, String email, UserRole role, boolean active) {
}
