package ao.ucan.coordinator.dto;

import java.math.BigDecimal;
import java.util.List;

public record ResultadoGlobalDTO(
    List<ResultadoNodeDTO> resultados,
    BigDecimal totalSatisfeito,
    BigDecimal totalNaoSatisfeito,
    BigDecimal totalPedidoCentral,
    BigDecimal excedenteSobrante
) {}