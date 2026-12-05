package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoProducao;
import java.math.BigDecimal;
import java.time.LocalTime;

public record DisProducaoResponseDTO(
    String id,
    String nodeId,
    String nome,
    BigDecimal capacidade,
    BigDecimal prodAtual,
    LocalTime perfilInicio,      // ← NOVO
    LocalTime perfilFim,
        EstadoProducao estado
) {}