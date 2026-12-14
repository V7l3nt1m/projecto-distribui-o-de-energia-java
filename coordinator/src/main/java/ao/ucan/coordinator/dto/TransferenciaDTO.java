package ao.ucan.coordinator.dto;

import java.math.BigDecimal;

/** origem -> destino -> kW (e kWh no intervalo). tipo: NODE_PARA_NODE | NODE_PARA_BATERIA | BATERIA_PARA_NODE | CENTRAL_PARA_NODE */
public record TransferenciaDTO(
    String origem,
    String destino,
    String tipo,
    BigDecimal kwh,
    BigDecimal kw,
    String nomeNodeOrigem,    // ← NOVO
    String nomeNodeDestino    // ← NOVO
) {}