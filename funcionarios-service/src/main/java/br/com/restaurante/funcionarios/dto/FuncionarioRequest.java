package br.com.restaurante.funcionarios.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record FuncionarioRequest(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres") String nome,

        @NotBlank(message = "O CPF é obrigatório")
        @Pattern(regexp = "\\d{11}", message = "O CPF deve ter 11 dígitos, apenas números")
        String cpf,

        @NotBlank(message = "O cargo é obrigatório") String cargo,

        @NotBlank(message = "O turno é obrigatório") String turno,

        String telefone,

        @Email(message = "E-mail inválido") String email,

        @NotNull(message = "O salário é obrigatório")
        @DecimalMin(value = "0.0", inclusive = false, message = "O salário deve ser maior que zero")
        BigDecimal salario,

        @NotNull(message = "A data de admissão é obrigatória")
        @PastOrPresent(message = "A data de admissão não pode estar no futuro")
        LocalDate dataAdmissao
) {}
