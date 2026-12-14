package es.araujo.checktrans.dto;

import es.araujo.checktrans.domain.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UserEditDTO {

    @NotBlank(message = "{user.fullName.required}")
    @Size(max = 100, message = "{user.fullName.max}")
    private String fullName;

    @Email(message = "{user.email.invalid}")
    @Size(max = 200, message = "{user.email.max}")
    private String email;

    @NotNull(message = "{user.role.required}")
    private UserRole role;

    private boolean active;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
