package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoStorage;

public record DispStorageEstadoResponseDTO(
    String id,
    String nodeId,
    EstadoStorage estado
) {}