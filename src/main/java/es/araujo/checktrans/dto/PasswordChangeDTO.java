package es.araujo.checktrans.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class PasswordChangeDTO {

    @NotNull(message = "{user.password.size}")
    @Size(min = 8, max = 72, message = "{user.password.size}")
    private String password;

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
