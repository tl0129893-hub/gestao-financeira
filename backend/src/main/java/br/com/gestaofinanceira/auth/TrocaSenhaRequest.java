package br.com.gestaofinanceira.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TrocaSenhaRequest(
        @NotBlank @Size(max = 72) String senhaAtual,
        @NotBlank @Size(min = 8, max = 72) String novaSenha) {

    /** Evita que as senhas aparecam em logs. */
    @Override
    public String toString() {
        return "TrocaSenhaRequest[]";
    }
}
