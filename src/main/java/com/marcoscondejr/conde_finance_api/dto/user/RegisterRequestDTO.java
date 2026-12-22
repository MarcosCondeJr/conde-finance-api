package com.marcoscondejr.conde_finance_api.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequestDTO(
        @NotBlank(message = "O Nome é obrigatório")
        @Size(max = 200, message = "O Nome deve ter no máximo 200 caracteres")
        String name,

        @NotBlank(message = "O Email é obrigatório")
        @Email(message = "Email inválido")
        @Size(max = 120, message = "O Email deve ter no máximo 120 caracteres")
        String email,

        @NotBlank(message = "O Login é obrigatório")
        @Pattern(regexp = "\\d{11}", message = "O Login deve conter 11 dígitos")
        String login,

        @NotBlank(message = "A Senha é obrigatória")
        @Size(min = 8, max = 72, message = "A Senha deve ter entre 8 e 72 caracteres")
        String password
) {
}
