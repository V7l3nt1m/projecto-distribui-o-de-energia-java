package ao.ucan.consumernode.service;

import ao.ucan.consumernode.config.AppPropertiesConfig;
import ao.ucan.consumernode.dto.EventTransport;
import java.math.BigDecimal;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

/**
 * Ouve SÓ o tópico dedicado deste node (energia.node.{nodeId}.commands).
 * Nenhum outro Consumer Node consegue ver ou receber estas mensagens,
 * porque cada node tem o seu próprio tópico e só subscreve o seu.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RequisicaoService 
{
    private final DisStorageService disStorageService;
    private final AppPropertiesConfig appProp;
    private final Set<String> eventIdsProcessados = ConcurrentHashMap.newKeySet();

    @KafkaListener(
        topics = "energia.node.${app.node-id}.commands",
        groupId = "consumer-node-${app.node-id}-commands"
    )
    public void onComando(EventTransport evt) {

        if (!eventIdsProcessados.add(evt.eventId())) {
            log.debug("Comando duplicado ignorado: {}", evt.eventId());
            return;
        }

        log.info("Comando recebido em {}: {}", appProp.getNodeId(), evt.tipo());

        switch (evt.tipo()) {
            case ENERGY_STORAGE_CHARGE -> aplicarCarga(evt);
            case ENERGY_STORAGE_DISCHARGE -> aplicarDescarga(evt);
            case ENERGY_ALLOCATION_CONFIRMED -> registarAlocacao(evt);
            default -> log.debug("Comando ignorado: {}", evt.tipo());
        }
    }

    private void aplicarCarga(EventTransport evt) {
        BigDecimal kwh = toBigDecimal(evt.dados().get("cargaKwh"));
        if (kwh.signum() <= 0) return;

        BigDecimal carregado = disStorageService.carregar(kwh);
        log.info("Carga aplicada em {}: pedido={} kWh | efectivamente carregado={} kWh",
                appProp.getNodeId(), kwh, carregado);
    }

    private void aplicarDescarga(EventTransport evt) {
        BigDecimal kwh = toBigDecimal(evt.dados().get("descargaKwh"));
        if (kwh.signum() <= 0) return;

        BigDecimal descarregado = disStorageService.descarregar(kwh);
        log.info("Descarga aplicada em {}: pedido={} kWh | efectivamente descarregado={} kWh",
                appProp.getNodeId(), kwh, descarregado);
    }

    private void registarAlocacao(EventTransport evt) {
        log.info("Alocação confirmada em {}: recebida={} | cedida={} | naoSatisfeito={}",
                appProp.getNodeId(),
                evt.dados().get("energiaRecebidaKwh"),
                evt.dados().get("energiaCedidaKwh"),
                evt.dados().get("naoSatisfeitoKwh"));
        // Extensão futura: desligar automaticamente dispositivos de baixa
        // prioridade aqui se naoSatisfeitoKwh > 0.
    }

    private BigDecimal toBigDecimal(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal bd) return bd;
        return new BigDecimal(o.toString());
    }
}