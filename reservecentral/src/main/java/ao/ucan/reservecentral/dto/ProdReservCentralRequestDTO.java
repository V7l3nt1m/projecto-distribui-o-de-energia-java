package ao.ucan.reservecentral.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProdReservCentralRequestDTO(
    @NotNull @DecimalMin(value = "0.01", message = "capProd deve ser maior que zero")
    BigDecimal capProd,

    @NotNull @DecimalMin(value = "0.01", message = "capStorage deve ser maior que zero")
    BigDecimal capStorage,

    @NotNull @DecimalMin(value = "0.01", message = "prodAtual deve ser maior que zero")
    BigDecimal prodAtual,

    @NotNull @DecimalMin(value = "0.01", message = "energiaArmaz deve ser maior que zero")
    BigDecimal energiaArmaz,

    @NotNull @DecimalMin(value = "0.01", message = "reservaMin deve ser maior que zero")
    BigDecimal reservaMin,

    @NotNull @DecimalMin(value = "0.01", message = "limitFornecimento deve ser maior que zero")
    BigDecimal limitFornecimento
) {}