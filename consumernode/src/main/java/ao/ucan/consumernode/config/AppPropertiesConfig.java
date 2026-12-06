/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.config;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 *
 * @author pradopc
 */
@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppPropertiesConfig 
{
    private String nodeId;
    private BigDecimal intervaloHoras = BigDecimal.ONE;
    
    @PostConstruct
    void validar() {
    if (intervaloHoras == null || intervaloHoras.signum() <= 0)
        throw new IllegalStateException("app.intervalo-horas tem de ser > 0");
}
}

