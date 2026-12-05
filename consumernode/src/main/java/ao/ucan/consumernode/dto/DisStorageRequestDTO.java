package ao.ucan.consumernode.dto;

import java.math.BigDecimal;

public record DisStorageRequestDTO(
    BigDecimal capMax,
    BigDecimal energArmazenada,
    BigDecimal reservMin,
    BigDecimal limCarga,
    BigDecimal limDescarga
) {}