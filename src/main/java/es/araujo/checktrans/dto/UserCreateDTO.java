package es.araujo.checktrans.dto;

import es.araujo.checktrans.domain.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class UserCreateDTO {

    @NotNull(message = "{user.username.invalid}")
    @Pattern(regexp = "\\s*[A-Za-z0-9._-]{3,50}\\s*", message = "{user.username.invalid}")
    private String username;

    @NotBlank(message = "{user.fullName.required}")
    @Size(max = 100, message = "{user.fullName.max}")
    private String fullName;

    @Email(message = "{user.email.invalid}")
    @Size(max = 200, message = "{user.email.max}")
    private String email;

    @NotNull(message = "{user.role.required}")
    private UserRole role;

    @NotNull(message = "{user.password.size}")
    @Size(min = 8, max = 72, message = "{user.password.size}")
    private String password;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
