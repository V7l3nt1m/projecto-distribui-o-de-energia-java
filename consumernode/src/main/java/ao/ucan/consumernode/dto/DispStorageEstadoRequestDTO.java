package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoStorage;

public record DispStorageEstadoRequestDTO(
    EstadoStorage estado
) {}