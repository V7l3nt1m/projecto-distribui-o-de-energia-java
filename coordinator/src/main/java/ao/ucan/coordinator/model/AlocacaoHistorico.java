package ao.ucan.coordinator.model;

import ao.ucan.coordinator.dto.ResultadoNodeDTO;
import ao.ucan.coordinator.dto.TransferenciaDTO;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "tb_alocacao_historico")
public class AlocacaoHistorico {

    @Id
    private String id;
    private Instant timestamp;
    private BigDecimal totalSatisfeitoKwh;
    private BigDecimal totalNaoSatisfeitoKwh;
    private BigDecimal totalPedidoCentralKwh;
    private BigDecimal totalCarregadoKwh;
    private BigDecimal excedenteSobranteKwh;
    private List<ResultadoNodeDTO> resultadosPorNode;
    private List<TransferenciaDTO> transferencias;
}