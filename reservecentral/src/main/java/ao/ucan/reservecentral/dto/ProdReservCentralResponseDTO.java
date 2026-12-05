package ao.ucan.reservecentral.dto;

import java.math.BigDecimal;

public record ProdReservCentralResponseDTO(
    String id,
    BigDecimal capProd,
    BigDecimal capStorage,
    BigDecimal prodAtual,
    BigDecimal energiaArmaz,
    BigDecimal reservaMin,
    BigDecimal limitFornecimento
) {}