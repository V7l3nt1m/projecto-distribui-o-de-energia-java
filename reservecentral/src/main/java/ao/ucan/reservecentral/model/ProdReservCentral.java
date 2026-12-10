package ao.ucan.reservecentral.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "tb_produ_rese_central")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProdReservCentral {
    @Id
    private String id;

    /** Optimistic locking: dois débitos concorrentes nunca se sobrepõem. */
    @Version
    private Long version;

    @NotNull @DecimalMin("0.01")
    private BigDecimal capProd;
    @NotNull @DecimalMin("0.01")
    private BigDecimal capStorage;
    @NotNull @DecimalMin("0.01")
    private BigDecimal prodAtual;          // kW
    @NotNull @DecimalMin("0.01")
    private BigDecimal energiaArmaz;       // kWh
    @NotNull @DecimalMin("0.01")
    private BigDecimal reservaMin;         // kWh
    @NotNull @DecimalMin("0.01")
    private BigDecimal limitFornecimento;  // kW

    // ── Janela de fornecimento ──
    private Instant janelaInicio;
    private BigDecimal fornecidoJanelaKwh = BigDecimal.ZERO;
    private BigDecimal producaoUsadaJanelaKwh = BigDecimal.ZERO;

    // ── Idempotência: últimas operações por correlationId ──
    private List<OperacaoCentral> operacoes = new ArrayList<>();

    @CreatedDate
    private Instant createdAt;
    @LastModifiedDate
    private Instant updatedAt;
}