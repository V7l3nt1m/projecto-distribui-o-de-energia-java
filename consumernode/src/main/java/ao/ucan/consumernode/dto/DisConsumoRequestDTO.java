package ao.ucan.consumernode.dto;

import java.math.BigDecimal;
import java.time.LocalTime;

public record DisConsumoRequestDTO(
    String nome,
    BigDecimal potencia,
    Integer prioridade,
    LocalTime perfilUtilInicio,
    LocalTime perfilUtilFim
) {}