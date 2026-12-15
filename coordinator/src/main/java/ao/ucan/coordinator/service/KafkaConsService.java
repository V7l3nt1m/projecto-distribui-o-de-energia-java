package ao.ucan.coordinator.service;

import ao.ucan.coordinator.dto.EventTransport;
import ao.ucan.coordinator.model.EstadoNode;
import ao.ucan.coordinator.util.DeduplicadorEventos;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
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

    private static final String TOPIC = "energia.events";

    private final CoordenadorService coordenadorService;
    private final AllocationService allocationService;
    private final KafkaProdService kafkaProdService;

    private final DeduplicadorEventos eventosVistos = new DeduplicadorEventos(20_000, Duration.ofMinutes(30)); //limite, ttl de 30

    private record Marca(String incarnationId, long versao) {}
    private enum Veredito { ACEITE, NOVA_INCARNATION, ANTIGO }
    private final Map<String, Marca> marcas = new ConcurrentHashMap<>();

    @KafkaListener(topics = TOPIC, groupId = "coordinator", concurrency = "3")
    public void onEvent(EventTransport evt) {
        if (evt == null || evt.tipo() == null || evt.sourceNodeId() == null) return;

        // 1) duplicado
        if (eventosVistos.jaVisto(evt.eventId())) {
            log.debug("Evento duplicado ignorado: {}", evt.eventId());
            return;
        }

        // 2) ordem: incarnation + sequência
        Veredito v = avaliarVersao(evt);
        if (v == Veredito.ANTIGO) {
            log.warn("Evento antigo/fora de ordem ignorado: nó={} inc={} v={}",
                    evt.sourceNodeId(), evt.incarnationId(), evt.versao());
            eventosVistos.marcar(evt.eventId());
            return;
        }
        if (v == Veredito.NOVA_INCARNATION) {
            log.info("Nó {} reiniciou (nova incarnation {}): contador de sequência reiniciado",
                    evt.sourceNodeId(), evt.incarnationId());
        }

        log.info("Evento recebido: {} de {}", evt.tipo(), evt.sourceNodeId());

        switch (evt.tipo()) {
            case ENERGY_NODE_ONLINE -> onNodeOnline(evt);
            case ENERGY_NODE_HEARTBEAT -> onHeartbeat(evt);
            case ENERGY_SURPLUS_DETECTED, ENERGY_DEFICIT_DETECTED, ENERGY_EQUILIBRIUM -> onBalanco(evt);
            case ENERGY_STORAGE_UPDATED -> onStorageUpdated(evt);
            case ENERGY_OFFER_CREATED -> allocationService.onOffer(evt);
            default -> log.debug("Tipo ignorado: {}", evt.tipo());
        }

        // 3) só depois de processado com sucesso
        registarVersao(evt);
        eventosVistos.marcar(evt.eventId());
    }

    // ─────────────────────────────────────────────────────────────
    // Incarnation + sequência
    // ─────────────────────────────────────────────────────────────
    private Veredito avaliarVersao(EventTransport evt) {
        if (evt.versao() == null || evt.incarnationId() == null) return Veredito.ACEITE; // central/coordinator
        Marca m = marcas.get(evt.sourceNodeId());
        if (m == null) return Veredito.ACEITE;               // primeira vez (ou coordinator reiniciou)

        int cmp = compararIncarnation(evt.incarnationId(), m.incarnationId());
        if (cmp > 0) return Veredito.NOVA_INCARNATION;       // nó reiniciou: sequência recomeça
        if (cmp < 0) return Veredito.ANTIGO;                 // evento de um arranque anterior
        return evt.versao() > m.versao() ? Veredito.ACEITE : Veredito.ANTIGO;
    }

    private void registarVersao(EventTransport evt) {
        if (evt.versao() == null || evt.incarnationId() == null) return;
        marcas.put(evt.sourceNodeId(), new Marca(evt.incarnationId(), evt.versao()));
    }

    /** incarnationId = "<epochMillis>-<uuid8>": o prefixo diz qual arranque é mais recente. */
    private int compararIncarnation(String a, String b) {
        if (a.equals(b)) return 0;
        try {
            long ta = Long.parseLong(a.substring(0, a.indexOf('-')));
            long tb = Long.parseLong(b.substring(0, b.indexOf('-')));
            int c = Long.compare(ta, tb);
            if (c != 0) return c;
        } catch (RuntimeException ignorado) { /* formato inesperado: compara como texto */ }
        return a.compareTo(b);
    }

    // ─────────────────────────────────────────────────────────────
    // Handlers
    // ─────────────────────────────────────────────────────────────
    private void onNodeOnline(EventTransport evt) {
        String nodeId = evt.sourceNodeId();
        EstadoNode node = copiaDe(nodeId);
        Object nome = dados(evt).get("nome");
        if (nome != null) node.setNome(nome.toString());
        Integer porta = inteiro(dados(evt).get("porta"));                 
        if (porta != null) node.setPorta(porta);
        node.setVivo(true);
        node.setUltimoSinal(Instant.now());
        coordenadorService.registarOuActualizar(node);
        log.info("Nó ONLINE: {}", nodeId);
    }

    private void onHeartbeat(EventTransport evt) {
        String nodeId = evt.sourceNodeId();
        Integer porta = inteiro(dados(evt).get("porta"));                  // NOVO
        Object nome = dados(evt).get("nome");
        if (coordenadorService.registarHeartbeat(nodeId, porta, nome == null ? null : nome.toString())) {         // NOVO argumento
            kafkaProdService.publicarPedidoEstado(nodeId);
        }
    }
    private static Integer inteiro(Object o) {                             // NOVO (junto aos helpers)
        return o instanceof Number n ? n.intValue() : null;
    }
    

    /** SURPLUS, DEFICIT e EQUILIBRIUM: o nó republica o balanço completo. */
    private void onBalanco(EventTransport evt) {
        Map<String, Object> d = dados(evt);
        boolean excedente = evt.tipo() == ao.ucan.coordinator.dto.TipoEvento.ENERGY_SURPLUS_DETECTED;
        boolean deficit = evt.tipo() == ao.ucan.coordinator.dto.TipoEvento.ENERGY_DEFICIT_DETECTED;

        EstadoNode node = copiaDe(evt.sourceNodeId());   // cópia: o cálculo nunca vê um objecto a meio de alteração
        node.setProducaoKwh(bd(d.get("producaoKwh")));
        node.setConsumoKwh(bd(d.get("consumoKwh")));
        node.setQtdExcedentekwh(excedente ? bd(d.get("qtdExcedentekwh")) : BigDecimal.ZERO);
        node.setQtdDeficitKwh(deficit ? bd(d.get("qtdDeficitKwh")) : BigDecimal.ZERO);
        node.setDeficitPorPrioridade(deficit ? prioridades(d.get("deficitPorPrioridade")) : new TreeMap<>());
        actualizarBaterias(node, d);
        node.setCargaNecessariaKwh(bd(d.get("cargaNecessariaKwh")));
        node.setDescargaNecessariaKwh(bd(d.get("descargaNecessariaKwh")));
        node.setEstadoCompleto(true);
        node.setVivo(true);
        node.setUltimoSinal(Instant.now());

        coordenadorService.registarOuActualizar(node);
        log.info("{} de {}: excedente={} défice={}", evt.tipo(), node.getNodeId(),
                node.getQtdExcedentekwh(), node.getQtdDeficitKwh());
        allocationService.solicitarAlocacao();
    }

    private void onStorageUpdated(EventTransport evt) {
        EstadoNode node = copiaDe(evt.sourceNodeId());
        actualizarBaterias(node, dados(evt));
        node.setUltimoSinal(Instant.now());
        coordenadorService.registarOuActualizar(node);
        log.info("Storage de {}: {} kWh disponíveis", node.getNodeId(), node.getEnergiaDisponivelBatKwh());
        allocationService.solicitarAlocacao();
    }

    // ─────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────
    private void actualizarBaterias(EstadoNode node, Map<String, Object> p) {
        if (p.containsKey("energiaDisponivelBatKwh")) node.setEnergiaDisponivelBatKwh(bd(p.get("energiaDisponivelBatKwh")));
        if (p.containsKey("espacoDisponivelBatKwh"))  node.setEspacoDisponivelBatKwh(bd(p.get("espacoDisponivelBatKwh")));
        if (p.containsKey("potenciaMaxCarga"))        node.setPotenciaMaxCarga(bd(p.get("potenciaMaxCarga")));
        if (p.containsKey("potenciaMaxDescarga"))     node.setPotenciaMaxDescarga(bd(p.get("potenciaMaxDescarga")));
    }

    private Map<Integer, BigDecimal> prioridades(Object o) {
        Map<Integer, BigDecimal> m = new TreeMap<>();
        if (o instanceof Map<?, ?> map) {
            map.forEach((k, v) -> m.put(Integer.parseInt(k.toString()), bd(v)));
        }
        return m;
    }

    private EstadoNode copiaDe(String nodeId) {
        EstadoNode existente = coordenadorService.getNodeByNodeId(nodeId);
        return existente != null
                ? existente.toBuilder().build()
                : EstadoNode.builder().nodeId(nodeId).nome(nodeId).build();
    }

    private Map<String, Object> dados(EventTransport evt) {
        return evt.dados() == null ? Map.of() : evt.dados();
    }

    private BigDecimal bd(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal b) return b;
        return new BigDecimal(o.toString());
    }
}