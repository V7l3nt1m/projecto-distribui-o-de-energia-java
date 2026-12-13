package ao.ucan.coordinator.service;

import ao.ucan.coordinator.model.EstadoNode;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class CoordenadorService
{
    private static final long INTERVALO_MIN_PEDIDO_ESTADO_S = 10;

    private final Map<String, EstadoNode> nodes = new ConcurrentHashMap<>();

    public void registarOuActualizar(EstadoNode estadoNode)
    {
        if (estadoNode == null || estadoNode.getNodeId() == null || estadoNode.getNodeId().isBlank())
        {
            log.warn("EstadoNode inválido recebido — ignorado");
            return;
        }
        estadoNode.setUltimoSinal(Instant.now());

        EstadoNode anterior = nodes.put(estadoNode.getNodeId(), estadoNode);
        if (anterior == null) {
            log.info("Node registado: {} | excedente={} | défice={}",
                    estadoNode.getNodeId(), estadoNode.getQtdExcedentekwh(), estadoNode.getQtdDeficitKwh());
        }
    }

    public EstadoNode getNodeByNodeId(String nodeId) { return nodes.get(nodeId); }

    public Map<String, EstadoNode> todosNodes() { return Map.copyOf(nodes); }

    public Boolean nodeExiste(String nodeId) { return nodes.containsKey(nodeId); }

    public int quantidadeNodes() { return nodes.size(); }

    // ── Somatórios (só nós vivos) ──
    public BigDecimal totalQtdExcedente()     { return somar(EstadoNode::getQtdExcedentekwh); }
    public BigDecimal totalQtdDeficit()       { return somar(EstadoNode::getQtdDeficitKwh); }
    public BigDecimal totalEnergiaDisponivel(){ return somar(EstadoNode::getEnergiaDisponivelBatKwh); }
    public BigDecimal totalEspacoDisponivel() { return somar(EstadoNode::getEspacoDisponivelBatKwh); }

    private BigDecimal somar(Function<EstadoNode, BigDecimal> campo) {
        return nodes.values().stream()
                .filter(n -> Boolean.TRUE.equals(n.getVivo()))
                .map(campo)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Marca como morto, de forma atómica, só se continuar inactivo.
     * @return true se passou de vivo a morto agora.
     */
    public boolean marcarComoMortoSeInactivo(String nodeId, Instant limite) {
        boolean[] mudou = {false};
        nodes.computeIfPresent(nodeId, (id, n) -> {
            if (Boolean.TRUE.equals(n.getVivo()) && n.getUltimoSinal() != null && n.getUltimoSinal().isBefore(limite)) {
                n.setVivo(false);
                mudou[0] = true;
                log.warn("Nó {} marcado como morto", id);
            }
            return n;
        });
        return mudou[0];
    }

    /**
     * Regista o heartbeat. Se o nó é desconhecido, ainda não enviou estado completo,
     * ou estava dado como morto, regista-o e devolve true = "pede-lhe que republique o estado".
     */
    public boolean registarHeartbeat(String nodeId, Integer porta, String nome) {
        Instant agora = Instant.now();
        boolean[] pedir = {false};

        nodes.compute(nodeId, (id, n) -> {
            if (n == null) {
                log.info("Heartbeat de nó desconhecido {} — registado, a pedir estado", id);
                n = EstadoNode.builder().nodeId(id).nome(id).build();
                pedir[0] = true;
            } else if (!Boolean.TRUE.equals(n.getVivo())) {
                log.info("Nó {} voltou a responder — estado anterior é antigo, a pedir estado", id);
                n.setEstadoCompleto(false);   // fica fora da alocação até republicar
                pedir[0] = true;
            }
            if (!Boolean.TRUE.equals(n.getEstadoCompleto())) pedir[0] = true;
            
            if (porta != null) n.setPorta(porta);
            
            if (nome!= null && !nome.isBlank()) n.setNome(nome);
            n.setVivo(true);
            n.setUltimoSinal(agora);

            if (pedir[0]) {
                Instant ult = n.getUltimoPedidoEstado();
                if (ult != null && Duration.between(ult, agora).getSeconds() < INTERVALO_MIN_PEDIDO_ESTADO_S) {
                    pedir[0] = false;
                } else {
                    n.setUltimoPedidoEstado(agora);
                }
            }
            return n;
        });
        return pedir[0];
    }
}