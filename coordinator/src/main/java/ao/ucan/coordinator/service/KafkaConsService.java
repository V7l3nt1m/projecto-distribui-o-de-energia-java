package ao.ucan.coordinator.service;

import ao.ucan.coordinator.dto.EventTransport;
import ao.ucan.coordinator.dto.TipoEvento;
import ao.ucan.coordinator.model.EstadoNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsService {

    private final CoordenadorService coordenadorService;
    private final RequisicaoService requisicaoService;
    private final Set<String> eventIdsProcessados = ConcurrentHashMap.newKeySet();
    private static final String TOPIC = "energia.events";
    private final Map<String, Long> ultimaVersaoPorNo = new ConcurrentHashMap<>();
    private final AllocationService allocationService;

    @KafkaListener(topics = TOPIC, groupId = "coordinator", concurrency = "3")
    public void onEvent(EventTransport evt) {
        // Deduplicação
        if (!eventIdsProcessados.add(evt.eventId())) {
            log.debug("Evento duplicado ignorado: {}", evt.eventId());
            return;
        }
        
                // ── Verificação de versão (ordem) ──
        Long ultimaVersao = ultimaVersaoPorNo.get(evt.sourceNodeId());
        
        if (ultimaVersao != null && evt.versao() != null && evt.versao() <= ultimaVersao) {
            log.warn("Evento antigo ignorado: nó={} | versão={} | última={}",
                    evt.sourceNodeId(), evt.versao(), ultimaVersao);
            return;
        }
        if (evt.versao() != null) {
            ultimaVersaoPorNo.put(evt.sourceNodeId(), evt.versao());
        }

        log.info("Evento recebido: {} de {}", evt.tipo(), evt.sourceNodeId());

        switch (evt.tipo()) {
            case ENERGY_NODE_ONLINE -> onNodeOnline(evt);
            case ENERGY_NODE_HEARTBEAT -> onHeartbeat(evt);
            case ENERGY_SURPLUS_DETECTED -> onSurplus(evt);
            case ENERGY_DEFICIT_DETECTED -> onDeficit(evt);
            case ENERGY_STORAGE_UPDATED -> onStorageUpdated(evt);
            case ENERGY_OFFER_CREATED -> requisicaoService.onOffer(evt);
            case ENERGY_EQUILIBRIUM -> onEquilibrio(evt);
            default -> log.debug("Tipo ignorado: {}", evt.tipo());
        }
    }

    // ─────────────────────────────────────────────────────────────
    // NODE ONLINE
    // ─────────────────────────────────────────────────────────────
    private void onNodeOnline(EventTransport evt) {
        String nodeId = evt.sourceNodeId();
        EstadoNode node = coordenadorService.getNodeByNodeId(nodeId);

        if (node == null) {
            node = EstadoNode.builder()
                .nodeId(nodeId)
                .nome((String) evt.dados().getOrDefault("nome", nodeId))
                .vivo(true)
                .ultimoSinal(Instant.now())
                .build();
        } else {
            node.setVivo(true);
            node.setUltimoSinal(Instant.now());
        }

        coordenadorService.registarOuActualizar(node);
        log.info("Nó ONLINE: {}", nodeId);
    }

    // ─────────────────────────────────────────────────────────────
    // HEARTBEAT
    // ─────────────────────────────────────────────────────────────
    private void onHeartbeat(EventTransport evt) {
        coordenadorService.registarHeartbeat(evt.sourceNodeId());
    }

    // ─────────────────────────────────────────────────────────────
    // SURPLUS
    // ─────────────────────────────────────────────────────────────
    private void onSurplus(EventTransport evt) {
        String nodeId = evt.sourceNodeId();
        EstadoNode node = obterOuCriar(nodeId);

        node.setProducaoKwh(toBigDecimal(evt.dados().get("producaoKwh")));
        node.setConsumoKwh(toBigDecimal(evt.dados().get("consumoKwh")));
        node.setQtdExcedentekwh(toBigDecimal(evt.dados().get("qtdExcedentekwh")));
        node.setQtdDeficitKwh(BigDecimal.ZERO);
        node.setDeficitPorPrioridade(new TreeMap<>());
        actualizarBaterias(node, evt.dados());
        node.setUltimoSinal(Instant.now());
        node.setVivo(true);
        node.setCargaNecessariaKwh(toBigDecimal(evt.dados().get("cargaNecessariaKwh")));
        node.setDescargaNecessariaKwh(toBigDecimal(evt.dados().get("descargaNecessariaKwh")));

        coordenadorService.registarOuActualizar(node);
        log.info("Surplus de {}: {} kWh", nodeId, node.getQtdExcedentekwh());
        allocationService.alocar();
    }

    // ─────────────────────────────────────────────────────────────
    // DEFICIT
    // ─────────────────────────────────────────────────────────────
    private void onDeficit(EventTransport evt) {
        String nodeId = evt.sourceNodeId();
        EstadoNode node = obterOuCriar(nodeId);

        node.setProducaoKwh(toBigDecimal(evt.dados().get("producaoKwh")));
        node.setConsumoKwh(toBigDecimal(evt.dados().get("consumoKwh")));
        node.setQtdDeficitKwh(toBigDecimal(evt.dados().get("qtdDeficitKwh")));
        node.setQtdExcedentekwh(BigDecimal.ZERO);

        // Decomposição por prioridade
        Object dp = evt.dados().get("deficitPorPrioridade");
        if (dp instanceof Map<?, ?> map) {
            Map<Integer, BigDecimal> novo = new TreeMap<>();
            map.forEach((k, v) ->
                novo.put(Integer.parseInt(k.toString()), toBigDecimal(v)));
            node.setDeficitPorPrioridade(novo);
        }

        actualizarBaterias(node, evt.dados());
        node.setUltimoSinal(Instant.now());
        node.setVivo(true);
        node.setCargaNecessariaKwh(toBigDecimal(evt.dados().get("cargaNecessariaKwh")));
        node.setDescargaNecessariaKwh(toBigDecimal(evt.dados().get("descargaNecessariaKwh")));

        coordenadorService.registarOuActualizar(node);
        log.info("Deficit de {}: {} kWh | por prioridade: {}",
                nodeId, node.getQtdDeficitKwh(), node.getDeficitPorPrioridade());
        allocationService.alocar();
    }

    // ─────────────────────────────────────────────────────────────
    // STORAGE UPDATED
    // ─────────────────────────────────────────────────────────────
    private void onStorageUpdated(EventTransport evt) {
        String nodeId = evt.sourceNodeId();
        EstadoNode node = obterOuCriar(nodeId);

        actualizarBaterias(node, evt.dados());
        node.setUltimoSinal(Instant.now());

        coordenadorService.registarOuActualizar(node);
        log.info("Storage de {}: {} kWh disponíveis", nodeId, node.getEnergiaDisponivelBatKwh());
        allocationService.alocar();
    }
    
    private void onEquilibrio(EventTransport evt) {
    String nodeId = evt.sourceNodeId();
    EstadoNode node = obterOuCriar(nodeId);
    node.setProducaoKwh(toBigDecimal(evt.dados().get("producaoKwh")));
    node.setConsumoKwh(toBigDecimal(evt.dados().get("consumoKwh")));
    node.setQtdExcedentekwh(BigDecimal.ZERO);
    node.setQtdDeficitKwh(BigDecimal.ZERO);
    node.setDeficitPorPrioridade(new TreeMap<>());
    actualizarBaterias(node, evt.dados());
    node.setUltimoSinal(Instant.now());
    node.setVivo(true);
    coordenadorService.registarOuActualizar(node);
    allocationService.alocar();
}

    // ─────────────────────────────────────────────────────────────
    // Helpers privados
    // ─────────────────────────────────────────────────────────────
    private void actualizarBaterias(EstadoNode node, Map<String, Object> p) {
        if (p.containsKey("energiaDisponivelBatKwh"))
            node.setEnergiaDisponivelBatKwh(toBigDecimal(p.get("energiaDisponivelBatKwh")));
        if (p.containsKey("espacoDisponivelBatKwh"))
            node.setEspacoDisponivelBatKwh(toBigDecimal(p.get("espacoDisponivelBatKwh")));
        if (p.containsKey("potenciaMaxCarga"))
            node.setPotenciaMaxCarga(toBigDecimal(p.get("potenciaMaxCarga")));
        if (p.containsKey("potenciaMaxDescarga"))
            node.setPotenciaMaxDescarga(toBigDecimal(p.get("potenciaMaxDescarga")));
    }

    private EstadoNode obterOuCriar(String nodeId) {
        EstadoNode node = coordenadorService.getNodeByNodeId(nodeId);
        if (node == null) {
            node = EstadoNode.builder().nodeId(nodeId).build();
        }
        return node;
    }

    private BigDecimal toBigDecimal(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal bd) return bd;
        return new BigDecimal(o.toString());
    }
}