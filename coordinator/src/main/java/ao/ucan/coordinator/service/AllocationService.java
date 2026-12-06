package ao.ucan.coordinator.service;

import ao.ucan.coordinator.dto.ResultadoGlobalDTO;
import ao.ucan.coordinator.dto.ResultadoNodeDTO;
import ao.ucan.coordinator.service.CoordenadorService;
import ao.ucan.coordinator.service.KafkaProdService;
import ao.ucan.coordinator.service.RequisicaoService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class AllocationService {

    private final CoordenadorService coordenadorService;
    private final RequisicaoService requestService;
    private final KafkaProdService kafkaProdService;   // ← ADICIONA

    public ResultadoGlobalDTO alocar() {
    BigDecimal excedenteDisponivel = coordenadorService.totalQtdExcedente();
    Map<String, Map<Integer, BigDecimal>> deficitPorNode = coordenadorService.deficitPorNoEPrioridade();

    List<ResultadoNodeDTO> resultados = new ArrayList<>();
    BigDecimal totalSatisfeito = BigDecimal.ZERO;
    BigDecimal totalNaoSatisfeito = BigDecimal.ZERO;
    BigDecimal totalPedidoCentral = BigDecimal.ZERO;

    for (int prioridade = 1; prioridade <= 5; prioridade++) {
        for (Map.Entry<String, Map<Integer, BigDecimal>> entry : deficitPorNode.entrySet()) {
            String nodeId = entry.getKey();
            Map<Integer, BigDecimal> deficits = entry.getValue();
            BigDecimal deficit = deficits.getOrDefault(prioridade, BigDecimal.ZERO);

            if (deficit.compareTo(BigDecimal.ZERO) <= 0) continue;

            BigDecimal restante = deficit;

            // ── Excedente (global) ──
            BigDecimal energiaExcedente = excedenteDisponivel.min(restante);
            excedenteDisponivel = excedenteDisponivel.subtract(energiaExcedente);
            restante = restante.subtract(energiaExcedente);

            // ── Bateria local (do próprio nó) ──
            BigDecimal bateriaDoNo = coordenadorService.energiaDisponivelBatPorNode(nodeId);
            BigDecimal energiaBateria = bateriaDoNo.min(restante);
            if (energiaBateria.signum() > 0) {
                kafkaProdService.publicarInstrucaoDescarga(nodeId, energiaBateria);
                restante = restante.subtract(energiaBateria);
            }

            // ── Central (assíncrono) ──
            BigDecimal satisfeito = deficit.subtract(restante);
            boolean pedidoPendente = restante.compareTo(BigDecimal.ZERO) > 0;

            if (pedidoPendente) {
                requestService.pedirACentral(nodeId, restante, prioridade);
                totalPedidoCentral = totalPedidoCentral.add(restante);
            }

            // ── Resultado ──
            ResultadoNodeDTO resultado = new ResultadoNodeDTO(
                nodeId, prioridade, deficit, satisfeito, restante, pedidoPendente
            );

            resultados.add(resultado);
            totalSatisfeito = totalSatisfeito.add(satisfeito);
            totalNaoSatisfeito = totalNaoSatisfeito.add(restante);
        }
    }

    // Publicar alocação confirmada para cada nó
    for (ResultadoNodeDTO r : resultados) {
        kafkaProdService.publicarAlocacaoConfirmada(
            r.nodeId(),
            r.satisfeitoKwh(),
            r.naoSatisfeitoKwh()
        );
    }

    return new ResultadoGlobalDTO(
        resultados, totalSatisfeito, totalNaoSatisfeito, totalPedidoCentral, excedenteDisponivel
    );
}

    @Scheduled(fixedRate = 10000)
    public void executarAlocacao() {
        alocar();   // ← chama o próprio método, sem auto-injecção
    }
    
    
}