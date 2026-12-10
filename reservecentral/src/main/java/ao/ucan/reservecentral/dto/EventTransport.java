package ao.ucan.reservecentral.dto;

import java.time.Instant;
import java.util.Map;

public record EventTransport(
    String eventId,
    String correlationId,
    TipoEvento tipo,
    String sourceNodeId,
    Instant timestamp,
    Map<String, Object> dados,
    Long versao,
    String incarnationId
) 
{
}