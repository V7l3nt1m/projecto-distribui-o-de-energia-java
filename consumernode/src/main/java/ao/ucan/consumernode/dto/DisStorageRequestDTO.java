package ao.ucan.consumernode.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record DisStorageRequestDTO(
    String nome,
     
    @NotNull @DecimalMin(value = "0.01", message = "capMax deve ser maior que zero")
    BigDecimal capMax,

    @NotNull @DecimalMin(value = "0.00", message = "energArmazenada não pode ser negativa")
    BigDecimal energArmazenada,

    @NotNull @DecimalMin(value = "0.00", message = "reservMin não pode ser negativa")
    BigDecimal reservMin,

    @NotNull @DecimalMin(value = "0.01", message = "limCarga deve ser maior que zero")
    BigDecimal limCarga,

    @NotNull @DecimalMin(value = "0.01", message = "limDescarga deve ser maior que zero")
    BigDecimal limDescarga
) {}