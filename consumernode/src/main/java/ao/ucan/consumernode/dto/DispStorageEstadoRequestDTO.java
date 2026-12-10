package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoStorage;
import jakarta.validation.constraints.NotNull;

public record DispStorageEstadoRequestDTO(
    @NotNull(message = "estado é obrigatório")
    EstadoStorage estado
) {}