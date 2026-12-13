package ao.ucan.consumernode.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalTime;

public record DisProducaoRequestDTO(
    @NotBlank(message = "nome é obrigatório")
    String nome,
    @NotNull(message = "capacidade é obrigatória")
    @DecimalMin(value = "0.01", message = "capacidade deve ser maior que zero")
    BigDecimal capacidade,
    LocalTime perfilInicio,
    LocalTime perfilFim
) {}