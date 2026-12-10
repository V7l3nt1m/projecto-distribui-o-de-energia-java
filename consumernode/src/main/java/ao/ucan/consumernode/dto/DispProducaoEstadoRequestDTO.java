package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoProducao;
import jakarta.validation.constraints.NotNull;

public record DispProducaoEstadoRequestDTO(
    @NotNull(message = "estado é obrigatório")
    EstadoProducao estado
) {}