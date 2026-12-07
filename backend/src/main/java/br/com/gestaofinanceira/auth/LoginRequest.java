package br.com.gestaofinanceira.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(max = 72) String senha) {

    /** Evita que a senha apareca em logs. */
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
