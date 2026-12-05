package ao.ucan.consumernode.dto;

import java.math.BigDecimal;

public record DisStorageResponseDTO(
    String id,
    String nodeId,
    BigDecimal capMax,
    BigDecimal energArmazenada,
    BigDecimal reservMin,
    BigDecimal limCarga,
    BigDecimal limDescarga
) {}