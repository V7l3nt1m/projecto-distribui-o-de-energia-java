package ao.ucan.coordinator.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ResultadoGlobalDTO(
    List<ResultadoNodeDTO> resultados,
    List<TransferenciaDTO> transferencias,
    BigDecimal totalSatisfeito,
    BigDecimal totalNaoSatisfeito,
    BigDecimal totalPedidoCentral,   // quanto dependeu da central neste cálculo
    BigDecimal totalCarregado,
    BigDecimal excedenteSobrante,
    Instant calculadoEm
) {}