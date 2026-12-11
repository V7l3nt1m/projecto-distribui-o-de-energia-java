package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoStorage;
import java.math.BigDecimal;

public record DisStorageResponseDTO(
    String id,
    String nodeId,
    String nome,
    BigDecimal capMax,
    BigDecimal energArmazenada,
    BigDecimal reservMin,
    BigDecimal limCarga,
    BigDecimal limDescarga,
    EstadoStorage estado
) {}