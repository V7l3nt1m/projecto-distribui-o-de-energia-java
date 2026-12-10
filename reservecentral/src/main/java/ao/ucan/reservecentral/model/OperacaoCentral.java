package ao.ucan.reservecentral.model;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OperacaoCentral {
    private String correlationId;
    private String nodeId;
    private BigDecimal pedidoKwh;
    private BigDecimal fornecidoKwh;
    private BigDecimal daProducaoKwh;
    private BigDecimal daReservaKwh;
    private String motivo;       // total | parcial | sem-energia-disponivel | central-nao-configurada
    private Instant timestamp;
}