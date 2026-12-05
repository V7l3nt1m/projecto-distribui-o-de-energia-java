package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoProducao;

public record DispProducaoEstadoResponseDTO(
    String id,
    String nodeId,
    String nome,
    EstadoProducao estado
) {}