package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.SituacaoEnergetica;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public record SituacaoEnergeticaResponseDTO(
    String nodeId,
    BigDecimal producaoKwh,
    BigDecimal consumoKwh,
    BigDecimal balanco,
    SituacaoEnergetica situacaoEnergetica,
    BigDecimal qtdExcedentekwh,
    BigDecimal qtdDeficitKwh,
    Map<Integer, BigDecimal> deficitPorPrioridade,
    BigDecimal energiaDisponivelBatKwh,
    BigDecimal espacoDisponivelBatKwh,
    BigDecimal potenciaMaxCarga,
    BigDecimal potenciaMaxDescarga,
    BigDecimal cargaNecessariaKwh,
    BigDecimal descargaNecessariaKwh
) {}