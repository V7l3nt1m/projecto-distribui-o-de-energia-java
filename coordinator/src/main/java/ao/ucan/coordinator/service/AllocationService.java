package ao.ucan.coordinator.service;

import ao.ucan.coordinator.dto.EventTransport;
import ao.ucan.coordinator.dto.ResultadoGlobalDTO;
import ao.ucan.coordinator.dto.ResultadoNodeDTO;
import ao.ucan.coordinator.dto.TipoEvento;
import ao.ucan.coordinator.dto.TransferenciaDTO;
import ao.ucan.coordinator.model.AlocacaoHistorico;
import ao.ucan.coordinator.model.EstadoNode;
import ao.ucan.coordinator.repository.AlocacaoHistoricoRepository;
import jakarta.annotation.PreDestroy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class AllocationService {

    private static final long DEBOUNCE_MS = 400;          // espera por mais eventos antes de calcular
    private static final long MAX_ESPERA_MS = 2_000;      // teto: nunca adia mais do que isto
    private static final long TIMEOUT_PEDIDO_CENTRAL_S = 15;
    private static final int PRIORIDADE_SEM_DISPOSITIVO = 5;
    private static final String CENTRAL = "CENTRAL";
    private static final String SIG_VAZIA = "0|0|0|0|0|false";

    private final CoordenadorService coordenadorService;
    private final KafkaProdService kafkaProdService;
    private final AlocacaoHistoricoRepository historicoRepository;

    @Value("${app.intervalo-horas:1}")
    private BigDecimal intervaloHoras = BigDecimal.ONE;

    // ── Debounce ──
    private final ScheduledExecutorService exec = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "alocacao");
        t.setDaemon(true);
        return t;
    });
    private final Object debounceLock = new Object();
    private ScheduledFuture<?> agendado;
    private long primeiroPedidoMs;

    // ── Estado da alocação (tudo protegido por 'estado') ──
    private final Object estado = new Object();
    private final Map<String, Episodio> episodios = new HashMap<>();
    private final Map<String, PedidoCentral> pedidosPendentes = new HashMap<>();
    private final Map<String, String> ultimaConfirmacao = new HashMap<>();
    private String ultimaAssinaturaHistorico;
    private volatile ResultadoGlobalDTO ultimoResultado;

    // ─────────────────────────────────────────────────────────────
    // Tipos internos
    // ─────────────────────────────────────────────────────────────
    private record NodeSnap(String nodeId, BigDecimal excedente, BigDecimal deficit,
                            Map<Integer, BigDecimal> deficitPrio, BigDecimal energiaBat,
                            BigDecimal espacoBat, BigDecimal potCarga, BigDecimal potDescarga,
                            String assinatura) {}

    private record Entrada(String nodeId, int prio, BigDecimal pedido) {}

    private record PedidoCentral(String correlationId, String nodeId, BigDecimal kwh,
                                 String episodioSig, Instant timestamp) {}

    private record PedidoNovo(String nodeId, BigDecimal kwh, int prio) {}

    private record Chave(String origem, String destino, String tipo) {}

    /** Período em que o balanço do nó não mudou. Guarda o que já foi comandado. */
    private static class Episodio {
        final String sig;
        BigDecimal descargaComandada = BigDecimal.ZERO;
        BigDecimal cargaComandada = BigDecimal.ZERO;
        BigDecimal pedidoCentralAcumulado = BigDecimal.ZERO;  // inclui o pendente
        BigDecimal concedidoCentral = BigDecimal.ZERO;
        String pendenteCorrelationId;
        BigDecimal pendenteKwh = BigDecimal.ZERO;
        Episodio(String sig) { this.sig = sig; }
    }

    private static class EntradaRes {
        final Entrada e;
        BigDecimal deNodes = BigDecimal.ZERO;
        BigDecimal daBateria = BigDecimal.ZERO;
        BigDecimal restoCentral = BigDecimal.ZERO;
        BigDecimal daCentral = BigDecimal.ZERO;
        EntradaRes(Entrada e) { this.e = e; }
    }

    // ─────────────────────────────────────────────────────────────
    // Debounce: executa DEPOIS, nunca descarta
    // ─────────────────────────────────────────────────────────────
    public void solicitarAlocacao() {
        synchronized (debounceLock) {
            long agora = System.currentTimeMillis();
            if (agendado == null) {
                primeiroPedidoMs = agora;
            } else {
                if (agora - primeiroPedidoMs >= MAX_ESPERA_MS) return; // já vai disparar, não adiar mais
                agendado.cancel(false);
            }
            long atraso = Math.min(DEBOUNCE_MS, Math.max(0, primeiroPedidoMs + MAX_ESPERA_MS - agora));
            agendado = exec.schedule(this::executar, atraso, TimeUnit.MILLISECONDS);
        }
    }

    private void executar() {
        synchronized (debounceLock) {
            agendado = null;   // pedidos que cheguem durante o cálculo agendam uma nova execução
        }
        try {
            calcularEAplicar();
        } catch (Exception e) {
            log.error("Erro na alocação", e);
        }
    }

    @PreDestroy
    void parar() { exec.shutdownNow(); }

    @Scheduled(fixedRate = 10000)
    public void reavaliacaoPeriodica() { solicitarAlocacao(); }

    /** Só leitura: devolve o último resultado calculado. */
    public ResultadoGlobalDTO ultimoResultado() {
        ResultadoGlobalDTO r = ultimoResultado;
        if (r != null) return r;
        BigDecimal z = BigDecimal.ZERO;
        return new ResultadoGlobalDTO(List.of(), List.of(), z, z, z, z, z, Instant.now());
    }

    public List<AlocacaoHistorico> historicoAll() {
        return historicoRepository.findTop50ByOrderByTimestampDesc();
    }

    // ─────────────────────────────────────────────────────────────
    // Resposta da central
    // ─────────────────────────────────────────────────────────────
    public void onOffer(EventTransport evt) {
        String corr = evt.correlationId();
        Object off = evt.dados() == null ? null : evt.dados().get("offeredKwh");
        if (corr == null || off == null) {
            log.warn("OFFER inválida ignorada: {}", evt.eventId());
            return;
        }
        BigDecimal oferecido = new BigDecimal(off.toString());

        synchronized (estado) {
            PedidoCentral p = pedidosPendentes.remove(corr);
            if (p == null) {
                log.warn("Oferta com correlationId desconhecido/expirado: {}", corr);
                return;
            }
            Episodio ep = episodios.get(p.nodeId());
            if (ep == null || !p.episodioSig().equals(ep.sig)) {
                log.warn("Oferta {} pertence a um episódio antigo de {} — ignorada", corr, p.nodeId());
                return;
            }
            if (corr.equals(ep.pendenteCorrelationId)) {
                ep.pendenteCorrelationId = null;
                ep.pendenteKwh = BigDecimal.ZERO;
            }
            ep.concedidoCentral = ep.concedidoCentral.add(oferecido);
            if (oferecido.compareTo(p.kwh()) < 0) {
                log.warn("Central ofereceu {} kWh < pedido {} kWh para {} — alocação reduzida",
                        oferecido, p.kwh(), p.nodeId());
            } else {
                log.info("Central confirmou {} kWh para {}", oferecido, p.nodeId());
            }
        }
        solicitarAlocacao();
    }

    /** Pedido sem resposta: liberta o acumulado para permitir novo pedido. */
    @Scheduled(fixedRate = 5000)
    public void expirarPedidos() {
        boolean expirou = false;
        synchronized (estado) {
            Instant limite = Instant.now().minusSeconds(TIMEOUT_PEDIDO_CENTRAL_S);
            var it = pedidosPendentes.values().iterator();
            while (it.hasNext()) {
                PedidoCentral p = it.next();
                if (!p.timestamp().isBefore(limite)) continue;
                it.remove();
                expirou = true;
                Episodio ep = episodios.get(p.nodeId());
                if (ep != null && p.correlationId().equals(ep.pendenteCorrelationId)) {
                    ep.pedidoCentralAcumulado = ep.pedidoCentralAcumulado.subtract(p.kwh()).max(BigDecimal.ZERO);
                    ep.pendenteCorrelationId = null;
                    ep.pendenteKwh = BigDecimal.ZERO;
                }
                log.warn("Pedido à central expirado: {} ({} kWh de {})", p.correlationId(), p.kwh(), p.nodeId());
            }
        }
        if (expirou) solicitarAlocacao();
    }

    // ─────────────────────────────────────────────────────────────
    // Cálculo + efeitos
    // ─────────────────────────────────────────────────────────────
    private void calcularEAplicar() {
        AlocacaoHistorico historico = null;

        synchronized (estado) {
            // 0) Snapshot dos nós vivos com estado completo, ordem determinística por nodeId
            List<NodeSnap> nos = coordenadorService.todosNodes().values().stream()
                .filter(n -> Boolean.TRUE.equals(n.getVivo()) && Boolean.TRUE.equals(n.getEstadoCompleto()))
                .map(this::snap)
                .sorted(Comparator.comparing(NodeSnap::nodeId))
                .toList();
            Set<String> vivos = nos.stream().map(NodeSnap::nodeId).collect(Collectors.toSet());
            ultimaConfirmacao.keySet().retainAll(vivos);   // nó que volta recebe confirmação de novo

            // 1) Episódios
            Map<String, Episodio> eps = new HashMap<>();
            for (NodeSnap n : nos) eps.put(n.nodeId(), episodioDe(n));

            // 2) Fontes
            Map<String, BigDecimal> pool = new TreeMap<>();            // excedente livre por nó (ordem por nodeId)
            Map<String, BigDecimal> bateriaJaDescarregada = new HashMap<>();
            Map<String, BigDecimal> bateriaNova = new HashMap<>();
            for (NodeSnap n : nos) {
                Episodio ep = eps.get(n.nodeId());
                if (n.excedente().signum() > 0) {
                    pool.put(n.nodeId(), n.excedente().subtract(ep.cargaComandada).max(BigDecimal.ZERO));
                }
                if (!n.deficitPrio().isEmpty()) {
                    bateriaJaDescarregada.put(n.nodeId(), ep.descargaComandada);
                    BigDecimal limite = n.potDescarga().multiply(intervaloHoras)
                            .subtract(ep.descargaComandada).max(BigDecimal.ZERO);
                    bateriaNova.put(n.nodeId(), n.energiaBat().min(limite).max(BigDecimal.ZERO));
                }
            }

            // 3) Défices ordenados por (prioridade, nodeId)
            List<Entrada> entradas = new ArrayList<>();
            for (NodeSnap n : nos) {
                n.deficitPrio().forEach((p, v) -> entradas.add(new Entrada(n.nodeId(), p, v)));
            }
            entradas.sort(Comparator.comparingInt(Entrada::prio).thenComparing(Entrada::nodeId));

            Map<Chave, BigDecimal> transf = new LinkedHashMap<>();
            Map<String, BigDecimal> descargaNova = new HashMap<>();
            Map<String, BigDecimal> centralNeed = new HashMap<>();
            Map<String, Integer> minPrio = new HashMap<>();
            List<EntradaRes> res = new ArrayList<>();

            for (Entrada e : entradas) {
                EntradaRes r = new EntradaRes(e);
                String n = e.nodeId();
                BigDecimal falta = e.pedido();

                // a) bateria já descarregada neste episódio
                BigDecimal x = falta.min(bateriaJaDescarregada.getOrDefault(n, BigDecimal.ZERO));
                if (x.signum() > 0) {
                    bateriaJaDescarregada.merge(n, x.negate(), BigDecimal::add);
                    falta = falta.subtract(x);
                    r.daBateria = r.daBateria.add(x);
                }
                // b) excedentes de outros nós
                for (Map.Entry<String, BigDecimal> o : pool.entrySet()) {
                    if (falta.signum() <= 0) break;
                    if (o.getKey().equals(n)) continue;
                    x = falta.min(o.getValue());
                    if (x.signum() <= 0) continue;
                    o.setValue(o.getValue().subtract(x));
                    falta = falta.subtract(x);
                    r.deNodes = r.deNodes.add(x);
                    somar(transf, o.getKey(), n, "NODE_PARA_NODE", x);
                }
                // c) bateria nova (limitada pela energia e pela potência no intervalo)
                x = falta.min(bateriaNova.getOrDefault(n, BigDecimal.ZERO));
                if (x.signum() > 0) {
                    bateriaNova.merge(n, x.negate(), BigDecimal::add);
                    descargaNova.merge(n, x, BigDecimal::add);
                    falta = falta.subtract(x);
                    r.daBateria = r.daBateria.add(x);
                }
                // d) o resto depende da central
                r.restoCentral = falta;
                if (falta.signum() > 0) {
                    centralNeed.merge(n, falta, BigDecimal::add);
                    minPrio.merge(n, e.prio(), Math::min);
                }
                res.add(r);
            }

            // 4) Comandos de descarga (só o que é novo neste episódio)
            for (NodeSnap n : nos) {
                BigDecimal nova = descargaNova.get(n.nodeId());
                if (nova != null && nova.signum() > 0) {
                    Episodio ep = eps.get(n.nodeId());
                    ep.descargaComandada = ep.descargaComandada.add(nova);
                    kafkaProdService.publicarInstrucaoDescarga(n.nodeId(), nova, UUID.randomUUID().toString());
                }
            }

            // 5) Um único pedido à central por défice (só o delta), por ordem de prioridade
            List<PedidoNovo> novos = new ArrayList<>();
            for (Map.Entry<String, BigDecimal> en : centralNeed.entrySet()) {
                Episodio ep = eps.get(en.getKey());
                if (en.getValue().compareTo(ep.pedidoCentralAcumulado) > 0 && ep.pendenteCorrelationId == null) {
                    novos.add(new PedidoNovo(en.getKey(),
                            en.getValue().subtract(ep.pedidoCentralAcumulado), minPrio.get(en.getKey())));
                }
            }
            novos.sort(Comparator.comparingInt(PedidoNovo::prio).thenComparing(PedidoNovo::nodeId));
            for (PedidoNovo p : novos) {
                Episodio ep = eps.get(p.nodeId());
                String corr = UUID.randomUUID().toString();
                ep.pedidoCentralAcumulado = ep.pedidoCentralAcumulado.add(p.kwh());
                ep.pendenteCorrelationId = corr;
                ep.pendenteKwh = p.kwh();
                pedidosPendentes.put(corr, new PedidoCentral(corr, p.nodeId(), p.kwh(), ep.sig, Instant.now()));
                kafkaProdService.publicarPedidoCentral(corr, p.kwh(), p.nodeId(), p.prio());
            }

            // 6) Distribuir o que a central já concedeu, por prioridade
            Map<String, BigDecimal> grantRestante = new HashMap<>();
            for (EntradaRes r : res) {
                if (r.restoCentral.signum() <= 0) continue;
                String n = r.e.nodeId();
                BigDecimal g = grantRestante.computeIfAbsent(n, k -> eps.get(k).concedidoCentral);
                BigDecimal c = r.restoCentral.min(g);
                r.daCentral = c;
                grantRestante.put(n, g.subtract(c));
            }

            // 7) Resultados por entrada + transferências da bateria e da central
            List<ResultadoNodeDTO> resultados = new ArrayList<>();
            Map<String, BigDecimal> recebida = new HashMap<>();
            Map<String, BigDecimal> descarga = new HashMap<>();
            Map<String, BigDecimal> naoSat = new HashMap<>();
            Map<String, Boolean> pendente = new HashMap<>();
            BigDecimal totalSat = BigDecimal.ZERO, totalNao = BigDecimal.ZERO;

            for (EntradaRes r : res) {
                String n = r.e.nodeId();
                Episodio ep = eps.get(n);
                BigDecimal nao = r.restoCentral.subtract(r.daCentral);
                BigDecimal sat = r.e.pedido().subtract(nao);
                boolean pend = nao.signum() > 0 && ep.pendenteCorrelationId != null;

                resultados.add(new ResultadoNodeDTO(n, r.e.prio(), r.e.pedido(), sat, nao,
                        r.deNodes, r.daBateria, r.daCentral, pend));
                totalSat = totalSat.add(sat);
                totalNao = totalNao.add(nao);

                if (r.daBateria.signum() > 0) somar(transf, n, n, "BATERIA_PARA_NODE", r.daBateria);
                if (r.daCentral.signum() > 0) somar(transf, CENTRAL, n, "CENTRAL_PARA_NODE", r.daCentral);

                recebida.merge(n, r.deNodes.add(r.daCentral), BigDecimal::add);
                descarga.merge(n, r.daBateria, BigDecimal::add);
                naoSat.merge(n, nao, BigDecimal::add);
                pendente.merge(n, pend, (a, b) -> a || b);
            }

            // 8) Carga das baterias com o que sobrou (excedente do próprio nó)
            BigDecimal totalCarregado = BigDecimal.ZERO;
            Map<String, BigDecimal> cargaNo = new HashMap<>();
            for (NodeSnap n : nos) {
                if (n.excedente().signum() <= 0) continue;
                Episodio ep = eps.get(n.nodeId());
                BigDecimal livre = pool.getOrDefault(n.nodeId(), BigDecimal.ZERO);
                BigDecimal limite = n.potCarga().multiply(intervaloHoras).subtract(ep.cargaComandada).max(BigDecimal.ZERO);
                BigDecimal cap = n.espacoBat().min(limite).max(BigDecimal.ZERO);
                BigDecimal carga = livre.min(cap);
                if (carga.signum() > 0) {
                    pool.put(n.nodeId(), livre.subtract(carga));
                    ep.cargaComandada = ep.cargaComandada.add(carga);
                    kafkaProdService.publicarInstrucaoCarga(n.nodeId(), carga, UUID.randomUUID().toString());
                }
                if (ep.cargaComandada.signum() > 0) {
                    somar(transf, n.nodeId(), n.nodeId(), "NODE_PARA_BATERIA", ep.cargaComandada);
                    cargaNo.put(n.nodeId(), ep.cargaComandada);
                    totalCarregado = totalCarregado.add(ep.cargaComandada);
                }
            }

            // 9) Confirmações aos nós (só quando algo mudou para esse nó)
            for (NodeSnap n : nos) {
                String id = n.nodeId();
                BigDecimal cedida = BigDecimal.ZERO;
                for (Map.Entry<Chave, BigDecimal> t : transf.entrySet()) {
                    if (t.getKey().origem().equals(id) && "NODE_PARA_NODE".equals(t.getKey().tipo())) {
                        cedida = cedida.add(t.getValue());
                    }
                }
                BigDecimal rec = recebida.getOrDefault(id, BigDecimal.ZERO);
                BigDecimal car = cargaNo.getOrDefault(id, BigDecimal.ZERO);
                BigDecimal des = descarga.getOrDefault(id, BigDecimal.ZERO);
                BigDecimal nao = naoSat.getOrDefault(id, BigDecimal.ZERO);
                boolean pend = pendente.getOrDefault(id, false);

                String sig = String.join("|", norm(rec), norm(cedida), norm(car), norm(des), norm(nao), String.valueOf(pend));
                if (sig.equals(ultimaConfirmacao.getOrDefault(id, SIG_VAZIA))) continue;
                ultimaConfirmacao.put(id, sig);

                Map<String, Object> dados = new HashMap<>();
                dados.put("energiaRecebidaKwh", rec);
                dados.put("energiaCedidaKwh", cedida);
                dados.put("cargaBateriaKwh", car);
                dados.put("descargaBateriaKwh", des);
                dados.put("naoSatisfeitoKwh", nao);
                dados.put("pedidoCentralPendente", pend);
                kafkaProdService.publicarAlocacao(id,
                        pend ? TipoEvento.ENERGY_ALLOCATION_PROPOSED : TipoEvento.ENERGY_ALLOCATION_CONFIRMED,
                        UUID.randomUUID().toString(), dados);
            }

            // 10) Resultado final (guardado para o GET /alocacao)
            List<TransferenciaDTO> transferencias = transf.entrySet().stream()
                .filter(t -> t.getValue().signum() > 0)
                .map(t -> new TransferenciaDTO(t.getKey().origem(), t.getKey().destino(), t.getKey().tipo(),
                        t.getValue(), t.getValue().divide(intervaloHoras, 4, RoundingMode.HALF_UP)))
                .toList();
            BigDecimal totalPedidoCentral = centralNeed.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal sobrante = pool.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);

            ultimoResultado = new ResultadoGlobalDTO(resultados, transferencias, totalSat, totalNao,
                    totalPedidoCentral, totalCarregado, sobrante, Instant.now());

            // 11) Histórico: só quando o resultado muda
            boolean actividade = totalSat.signum() > 0 || totalNao.signum() > 0
                    || totalPedidoCentral.signum() > 0 || totalCarregado.signum() > 0;
            if (actividade) {
                String sigH = String.join("|", norm(totalSat), norm(totalNao), norm(totalPedidoCentral),
                        norm(totalCarregado), norm(sobrante), transferencias.toString());
                if (!sigH.equals(ultimaAssinaturaHistorico)) {
                    ultimaAssinaturaHistorico = sigH;
                    historico = AlocacaoHistorico.builder()
                        .timestamp(Instant.now())
                        .totalSatisfeitoKwh(totalSat)
                        .totalNaoSatisfeitoKwh(totalNao)
                        .totalPedidoCentralKwh(totalPedidoCentral)
                        .totalCarregadoKwh(totalCarregado)
                        .excedenteSobranteKwh(sobrante)
                        .resultadosPorNode(resultados)
                        .transferencias(transferencias)
                        .build();
                }
            } else {
                ultimaAssinaturaHistorico = null;
            }
        }

        if (historico != null) {          // fora do lock: não bloqueia a alocação com I/O
            try {
                historicoRepository.save(historico);
                log.info("Histórico registado: satisfeito={} | naoSatisfeito={} | central={} | carregado={}",
                        historico.getTotalSatisfeitoKwh(), historico.getTotalNaoSatisfeitoKwh(),
                        historico.getTotalPedidoCentralKwh(), historico.getTotalCarregadoKwh());
            } catch (Exception e) {
                log.error("Falha ao registar histórico de alocação", e);
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────
    private Episodio episodioDe(NodeSnap n) {
        Episodio ep = episodios.get(n.nodeId());
        if (ep == null || !ep.sig.equals(n.assinatura())) {
            if (ep != null && ep.pendenteCorrelationId != null) {
                pedidosPendentes.remove(ep.pendenteCorrelationId);   // oferta tardia será ignorada
            }
            ep = new Episodio(n.assinatura());
            episodios.put(n.nodeId(), ep);
            log.info("Novo episódio de balanço para {}", n.nodeId());
        }
        return ep;
    }

    private NodeSnap snap(EstadoNode n) {
        Map<Integer, BigDecimal> prio = new TreeMap<>();
        if (n.getDeficitPorPrioridade() != null) {
            n.getDeficitPorPrioridade().forEach((k, v) -> {
                if (v != null && v.signum() > 0) prio.merge(k, v, BigDecimal::add);
            });
        }
        BigDecimal deficit = nz(n.getQtdDeficitKwh());
        BigDecimal soma = prio.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (deficit.compareTo(soma) > 0) {   // défice sem dispositivo associado: menor prioridade
            prio.merge(PRIORIDADE_SEM_DISPOSITIVO, deficit.subtract(soma), BigDecimal::add);
        }

        String prioSig = prio.entrySet().stream()
                .map(e -> e.getKey() + "=" + norm(e.getValue()))
                .collect(Collectors.joining(","));
        String sig = String.join("|", norm(n.getProducaoKwh()), norm(n.getConsumoKwh()),
            norm(n.getQtdExcedentekwh()), norm(deficit), prioSig,
            norm(n.getPotenciaMaxCarga()), norm(n.getPotenciaMaxDescarga()),
            norm(n.getEspacoDisponivelBatKwh()),      // ← NOVO
            norm(n.getEnergiaDisponivelBatKwh()));    // ← NOVO

        return new NodeSnap(n.getNodeId(), nz(n.getQtdExcedentekwh()), deficit, prio,
                nz(n.getEnergiaDisponivelBatKwh()), nz(n.getEspacoDisponivelBatKwh()),
                nz(n.getPotenciaMaxCarga()), nz(n.getPotenciaMaxDescarga()), sig);
    }

    private void somar(Map<Chave, BigDecimal> m, String origem, String destino, String tipo, BigDecimal kwh) {
        if (kwh.signum() <= 0) return;
        m.merge(new Chave(origem, destino, tipo), kwh, BigDecimal::add);
    }

    private BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }

    private String norm(BigDecimal v) {
        return v == null ? "0" : v.stripTrailingZeros().toPlainString();
    }
}