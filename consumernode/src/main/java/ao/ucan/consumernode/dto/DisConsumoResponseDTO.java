package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoConsumo;
import java.math.BigDecimal;
import java.time.LocalTime;

public record DisConsumoResponseDTO(
    String id,
    String nodeId,
    String nome,
    BigDecimal potencia,
    EstadoConsumo estado,
    Integer prioridade,
    LocalTime perfilUtilInicio,
    LocalTime perfilUtilFim
) {}