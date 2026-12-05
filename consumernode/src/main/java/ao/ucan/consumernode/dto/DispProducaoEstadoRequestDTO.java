package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoProducao;

public record DispProducaoEstadoRequestDTO(
    EstadoProducao estado
) {}