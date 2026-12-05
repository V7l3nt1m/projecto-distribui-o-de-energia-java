package ao.ucan.consumernode.dto;

import java.math.BigDecimal;
import java.time.LocalTime;

public record DisProducaoRequestDTO(
    String nome,
    BigDecimal capacidade,
    BigDecimal prodAtual,LocalTime perfilInicio,      // ← NOVO
    LocalTime perfilFim
) {}