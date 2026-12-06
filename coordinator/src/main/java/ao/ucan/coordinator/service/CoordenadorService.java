/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.coordinator.service;

import org.springframework.stereotype.Service;
import ao.ucan.coordinator.model.EstadoNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

/**
 *
 * @author pradopc
 */
@Service
@Slf4j //para logs
public class CoordenadorService 
{
     //concurrenthashmaps para evitar race condition
    // 15 segundos de timeout de heartheat, a cada 5s
    
    private final Map<String, EstadoNode> nodes = new ConcurrentHashMap<>(); //cria chave valor, entre o Id do Node e o model
    
    public void registarOuActualizar(EstadoNode estadoNode) //ou cria um novo EstadoNode ou actualiza ao Map
    {
        if (estadoNode == null || estadoNode.getNodeId() == null || estadoNode.getNodeId().isBlank())
        {
            log.warn("EstadoNode invalido recebido, - ignorado");
            return;
        }
        
        estadoNode.setUltimoSinal(Instant.now()); 
        
        EstadoNode anterior = nodes.put(estadoNode.getNodeId(), estadoNode);
        
        if (anterior == null) // se for um novo
        {
            log.info("Node cadastado: {} | Nome={} | exdecente={} | deficit={}", estadoNode.getNome(),estadoNode.getNodeId(), 
                    estadoNode.getQtdExcedentekwh(), estadoNode.getQtdDeficitKwh());
        }
      
    }
    
    public EstadoNode getNodeByNodeId(String nodeId)
    {
        return nodes.get(nodeId);
    }
    
    public Map<String, EstadoNode> todosNodes()
    {
        return Map.copyOf(nodes); //faz uma copia ao inves de passar direto
    }
    
    public Boolean nodeExiste(String nodeId)
    {
        return nodes.containsKey(nodeId);
    }
    
    public int quantidadeNodes()
    {
        return nodes.size();
    }
    
    public BigDecimal totalQtdExcedente()
    {
        return nodes.values().stream()
                .filter(EstadoNode::getVivo) //pega so os vivos
                .map(EstadoNode::getQtdExcedentekwh) // excedentes de cada
                .filter(Objects::nonNull) //pega apenas os que nao sao null
                .reduce(BigDecimal.ZERO, BigDecimal::add); //soma todos
    
    }
    
    public BigDecimal totalQtdDeficit()
    {
        return nodes.values().stream()
                .filter(EstadoNode::getVivo) //pega so os vivos
                .map(EstadoNode::getQtdDeficitKwh) // excedentes de cada
                .filter(Objects::nonNull) //pega apenas os que nao sao null
                .reduce(BigDecimal.ZERO, BigDecimal::add); //soma todos
    
    }
    
    public BigDecimal totalEnergiaDisponivel()
    {
        return nodes.values().stream()
                .filter(EstadoNode::getVivo) //pega so os vivos
                .map(EstadoNode::getEnergiaDisponivelBatKwh) // excedentes de cada
                .filter(Objects::nonNull) //pega apenas os que nao sao null
                .reduce(BigDecimal.ZERO, BigDecimal::add); //soma todos
    
    }
    
    public BigDecimal totalEspacoDisponivel()
    {
        return nodes.values().stream()
                .filter(EstadoNode::getVivo) //pega so os vivos
                .map(EstadoNode::getEspacoDisponivelBatKwh) // excedentes de cada
                .filter(Objects::nonNull) //pega apenas os que nao sao null
                .reduce(BigDecimal.ZERO, BigDecimal::add); //soma todos
    
    }
    
    public void marcarComoMorto(String nodeId) 
    {
        EstadoNode node = nodes.get(nodeId);
        if (node != null) {
            node.setVivo(false);
            log.warn("Nó {} marcado como morto", nodeId);
        }
    }
    
    // Devolve, para cada nó, o seu mapa de défice por prioridade
    public Map<String, Map<Integer, BigDecimal>> deficitPorNoEPrioridade() {
        return nodes.values().stream()
            .filter(EstadoNode::getVivo)
            .filter(n -> !n.getDeficitPorPrioridade().isEmpty())
            .collect(Collectors.toMap(
                EstadoNode::getNodeId,
                EstadoNode::getDeficitPorPrioridade
            ));
    }
    
    public void registarHeartbeat(String nodeId) {
    EstadoNode node = nodes.get(nodeId);
    if (node != null) {
        node.setUltimoSinal(Instant.now());
        node.setVivo(true);
    }
}
    
    
    public BigDecimal energiaDisponivelBatPorNode(String nodeId) 
    {
        EstadoNode node = nodes.get(nodeId);
        return node != null ? node.getEnergiaDisponivelBatKwh() : BigDecimal.ZERO;
    }
}
