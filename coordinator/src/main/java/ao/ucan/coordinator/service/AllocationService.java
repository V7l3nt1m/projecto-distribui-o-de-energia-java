package ao.ucan.coordinator.service;

import ao.ucan.coordinator.dto.ResultadoGlobalDTO;
import ao.ucan.coordinator.dto.ResultadoNodeDTO;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Serviço responsável por distribuir a energia disponível pelos nós com défice,
 * respeitando as prioridades configuradas (1 = mais crítica, 5 = menos crítica).
 *
 * Ordem de alocação (conforme §8 do enunciado):
 *   1. Excedentes de outros Consumer Nodes
 *   2. Energia das baterias (acima da reserva mínima)
 *   3. Production & Reserve Central
 *   4. Energia não satisfeita (unfulfilledKwh)
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AllocationService {

    private final CoordenadorService service;

    /**
     * Executa a alocação de energia.
     * @return ResultadoGlobalDTO com o detalhe por (nó, prioridade) e os totais.
     */
    public ResultadoGlobalDTO alocar() {

        // ── 1. Recolher dados do CoordenadorService ──
        BigDecimal excedenteDisponivel = service.totalQtdExcedente();   // soma dos excedentes de todos os nós vivos
        BigDecimal bateriasDisponivel  = service.totalEnergiaDisponivel(); // soma da energia das baterias acima da reserva
        Map<String, Map<Integer, BigDecimal>> deficitPorNode = service.deficitPorNoEPrioridade();

        // ── 2. Acumuladores do resultado global ──
        List<ResultadoNodeDTO> resultados = new ArrayList<>();
        BigDecimal totalSatisfeito     = BigDecimal.ZERO;
        BigDecimal totalNaoSatisfeito  = BigDecimal.ZERO;
        BigDecimal totalPedidoCentral  = BigDecimal.ZERO;

        // ── 3. Processar por prioridade (1 → 5) ──
        for (int prioridade = 1; prioridade <= 5; prioridade++) {

            for (Map.Entry<String, Map<Integer, BigDecimal>> entry : deficitPorNode.entrySet()) {
                String nodeId = entry.getKey();
                Map<Integer, BigDecimal> deficits = entry.getValue();

                // Défice deste nó nesta prioridade (0 se não tiver)
                BigDecimal deficit = deficits.getOrDefault(prioridade, BigDecimal.ZERO);

                // Se o nó não tem défice nesta prioridade, passa ao próximo
                if (deficit.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }

                BigDecimal restante = deficit;

                // ── 3.1 Tentar cobrir com excedente ──
                BigDecimal energiaExcedente = excedenteDisponivel.min(restante);
                excedenteDisponivel = excedenteDisponivel.subtract(energiaExcedente);
                restante = restante.subtract(energiaExcedente);

                // ── 3.2 Tentar cobrir com baterias (acima da reserva) ──
                BigDecimal energiaBateria = bateriasDisponivel.min(restante);
                bateriasDisponivel = bateriasDisponivel.subtract(energiaBateria);
                restante = restante.subtract(energiaBateria);

                // ── 3.3 Calcular o que foi satisfeito ──
                BigDecimal satisfeito = deficit.subtract(restante);

                // ── 3.4 Se ainda falta, fica pendente para a Central ──
                boolean pedidoPendente = restante.compareTo(BigDecimal.ZERO) > 0;

                // ── 3.5 Construir o resultado deste (nó, prioridade) ──
                ResultadoNodeDTO resultado = ResultadoNodeDTO.builder()
                        .nodeId(nodeId)
                        .prioridade(prioridade)
                        .pedidoKwh(deficit)
                        .satisfeitoKwh(satisfeito)
                        .naoSatisfeitokwh(restante)   // ← corrigido: K maiúsculo
                        .pedidoCentralPendente(pedidoPendente)
                        .build();

                resultados.add(resultado);

                // ── 3.6 Acumular totais ──
                totalSatisfeito    = totalSatisfeito.add(satisfeito);
                totalNaoSatisfeito = totalNaoSatisfeito.add(restante);

                if (pedidoPendente) {
                    totalPedidoCentral = totalPedidoCentral.add(restante);
                }

                // Log opcional para a demo
                log.info("Alocado: nó={} prio={} pedido={} satisfeito={} restante={}",
                        nodeId, prioridade, deficit, satisfeito, restante);
            }
        }

        // ── 4. Construir o resultado global ──
        return ResultadoGlobalDTO.builder()
                .resultados(resultados)
                .totalSatisfeito(totalSatisfeito)
                .totalNaoSatisfeito(totalNaoSatisfeito)
                .totalPedidoCentral(totalPedidoCentral)
                .excedenteSobrante(excedenteDisponivel)   // o que sobrou para as baterias
                .build();
    }
}