package ao.ucan.consumernode.service;

import ao.ucan.consumernode.config.AppPropertiesConfig;
import ao.ucan.consumernode.dto.EventTransport;
import ao.ucan.consumernode.dto.TipoEvento;
import ao.ucan.consumernode.util.DeduplicadorEventos;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

/**
 * Ouve SÓ o tópico dedicado deste node (energia.node.{nodeId}.commands).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RequisicaoService
{
    private final DisStorageService disStorageService;
    private final BalancoService balancoService;
    private final AppPropertiesConfig appProp;

    private final DeduplicadorEventos eventosVistos = new DeduplicadorEventos(5_000, Duration.ofMinutes(30));
    /** Uma decisão do coordinator (allocationId + tipo de comando) só é aplicada uma vez. */
    private final DeduplicadorEventos alocacoesVistas = new DeduplicadorEventos(5_000, Duration.ofHours(2));

    @KafkaListener(
        topics = "energia.node.${app.node-id}.commands",
        groupId = "consumer-node-${app.node-id}-commands"
    )
    public void onComando(EventTransport evt) {
        if (evt == null || evt.tipo() == null) return;

        if (eventosVistos.jaVisto(evt.eventId())) {
            log.debug("Comando duplicado ignorado (eventId): {}", evt.eventId());
            return;
        }

        String allocationId = texto(evt, "allocationId");
        String chaveAlocacao = allocationId == null ? null : allocationId + ":" + evt.tipo();
        if (chaveAlocacao != null && alocacoesVistas.jaVisto(chaveAlocacao)) {
            log.info("Comando duplicado ignorado (allocationId={}, tipo={})", allocationId, evt.tipo());
            eventosVistos.marcar(evt.eventId());
            return;
        }

        log.info("Comando recebido em {}: {} (allocationId={})", appProp.getNodeId(), evt.tipo(), allocationId);
        boolean comandoBateria = evt.tipo() == TipoEvento.ENERGY_STORAGE_CHARGE
                || evt.tipo() == TipoEvento.ENERGY_STORAGE_DISCHARGE;
        if (comandoBateria && evt.timestamp() != null
                && evt.timestamp().isBefore(java.time.Instant.now().minusSeconds(30))) {
            log.warn("Comando atrasado ignorado: {} de {}", evt.tipo(), evt.timestamp());
            return;
        }
        switch (evt.tipo()) {
            case ENERGY_STORAGE_CHARGE -> aplicarCarga(evt);
            case ENERGY_STORAGE_DISCHARGE -> aplicarDescarga(evt);
            case ENERGY_ALLOCATION_PROPOSED -> log.info("Alocação PROPOSTA em {}: {}", appProp.getNodeId(), dados(evt));
            case ENERGY_ALLOCATION_CONFIRMED -> registarAlocacao(evt);
            case ENERGY_STATE_REQUEST -> republicarEstado();
            default -> log.debug("Comando ignorado: {}", evt.tipo());
        }

        // Só depois de aplicado com sucesso
        eventosVistos.marcar(evt.eventId());
        if (chaveAlocacao != null) alocacoesVistas.marcar(chaveAlocacao);
    }

    private void aplicarCarga(EventTransport evt) {
        BigDecimal kwh = toBigDecimal(dados(evt).get("cargaKwh"));
        if (kwh.signum() <= 0) return;

        BigDecimal carregado = disStorageService.carregar(kwh);
        log.info("Carga aplicada em {}: pedido={} kWh | efectivamente carregado={} kWh",
                appProp.getNodeId(), kwh, carregado);
    }

    private void aplicarDescarga(EventTransport evt) {
        BigDecimal kwh = toBigDecimal(dados(evt).get("descargaKwh"));
        if (kwh.signum() <= 0) return;

        BigDecimal descarregado = disStorageService.descarregar(kwh);
        log.info("Descarga aplicada em {}: pedido={} kWh | efectivamente descarregado={} kWh",
                appProp.getNodeId(), kwh, descarregado);
    }

    private void registarAlocacao(EventTransport evt) {
        Map<String, Object> d = dados(evt);
        log.info("Alocação CONFIRMADA em {}: recebida={} | cedida={} | carga={} | descarga={} | naoSatisfeito={}",
                appProp.getNodeId(),
                d.get("energiaRecebidaKwh"), d.get("energiaCedidaKwh"),
                d.get("cargaBateriaKwh"), d.get("descargaBateriaKwh"),
                d.get("naoSatisfeitoKwh"));
    }

    /** O coordinator não nos conhece (ou perdeu o estado): republicar tudo. */
    private void republicarEstado() {
        log.info("Coordinator pediu o estado — a republicar em {}", appProp.getNodeId());
        balancoService.publicarEstadoEnergetico();
        balancoService.publicarStorageUpdate();
    }

    private Map<String, Object> dados(EventTransport evt) {
        return evt.dados() == null ? Map.of() : evt.dados();
    }

    private String texto(EventTransport evt, String chave) {
        Object o = dados(evt).get(chave);
        return o == null ? null : o.toString();
    }

    private BigDecimal toBigDecimal(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal bd) return bd;
        return new BigDecimal(o.toString());
    }
}