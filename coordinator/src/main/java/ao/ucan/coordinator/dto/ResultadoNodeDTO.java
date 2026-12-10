package ao.ucan.coordinator.dto;

import java.math.BigDecimal;

public record ResultadoNodeDTO(
    String nodeId,
    Integer prioridade,
    BigDecimal pedidoKwh,
    BigDecimal satisfeitoKwh,
    BigDecimal naoSatisfeitoKwh,
    BigDecimal deOutrosNodesKwh,
    BigDecimal daBateriaKwh,
    BigDecimal daCentralKwh,
    Boolean pedidoCentralPendente
) {}