package ao.ucan.consumernode.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalTime;

public record DisConsumoRequestDTO(
    @NotBlank(message = "nome é obrigatório")
    String nome,

    @NotNull(message = "potencia é obrigatória")
    @DecimalMin(value = "0.01", message = "potencia deve ser maior que zero")
    BigDecimal potencia,

    @NotNull(message = "prioridade é obrigatória")
    @Min(value = 1, message = "prioridade mínima é 1")
    @Max(value = 5, message = "prioridade máxima é 5")
    Integer prioridade,

    @NotNull(message = "perfilUtilInicio é obrigatório")
    LocalTime perfilUtilInicio,

    @NotNull(message = "perfilUtilFim é obrigatório")
    LocalTime perfilUtilFim
) {}