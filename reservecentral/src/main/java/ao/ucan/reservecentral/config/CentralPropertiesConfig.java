package ao.ucan.reservecentral.config;

import java.math.BigDecimal;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "central")
public class CentralPropertiesConfig {
    /** Horas que um "intervalo" representa (converte kW em kWh). Igual ao dos nós. */
    private BigDecimal intervaloHoras = BigDecimal.ONE;
    /** Duração real da janela em que se aplica limitFornecimento. */
    private long janelaSegundos = 60;
}