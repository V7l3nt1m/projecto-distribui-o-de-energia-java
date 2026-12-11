package ao.ucan.coordinator.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class EstadoNode {

    private String nodeId;
    private String nome;
    private Integer porta;

    // Balanço
    @Builder.Default private BigDecimal producaoKwh = BigDecimal.ZERO;
    @Builder.Default private BigDecimal consumoKwh = BigDecimal.ZERO;
    @Builder.Default private BigDecimal qtdExcedentekwh = BigDecimal.ZERO;
    @Builder.Default private BigDecimal qtdDeficitKwh = BigDecimal.ZERO;

    // Défice por prioridade
    @Builder.Default private Map<Integer, BigDecimal> deficitPorPrioridade = new TreeMap<>();

    // Armazenamento
    @Builder.Default private BigDecimal energiaDisponivelBatKwh = BigDecimal.ZERO;
    @Builder.Default private BigDecimal espacoDisponivelBatKwh = BigDecimal.ZERO;
    @Builder.Default private BigDecimal potenciaMaxCarga = BigDecimal.ZERO;
    @Builder.Default private BigDecimal potenciaMaxDescarga = BigDecimal.ZERO;

    // Disponibilidade
    @Builder.Default private Boolean vivo = Boolean.FALSE;

    /** true só depois de recebermos SURPLUS/DEFICIT/EQUILIBRIUM. Antes disso o nó não entra na alocação. */
    @Builder.Default private Boolean estadoCompleto = Boolean.FALSE;

    @Builder.Default private BigDecimal cargaNecessariaKwh = BigDecimal.ZERO;
    @Builder.Default private BigDecimal descargaNecessariaKwh = BigDecimal.ZERO;

    private Instant ultimoSinal;
    /** Para limitar os pedidos de republicação (ENERGY_STATE_REQUEST). */
    private Instant ultimoPedidoEstado;
}