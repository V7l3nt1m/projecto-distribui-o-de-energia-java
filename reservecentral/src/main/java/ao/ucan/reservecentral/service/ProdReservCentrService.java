package ao.ucan.reservecentral.service;

import ao.ucan.reservecentral.config.CentralPropertiesConfig;
import ao.ucan.reservecentral.dto.EnergiaDispResponseDTO;
import ao.ucan.reservecentral.dto.ProdReservCentralRequestDTO;
import ao.ucan.reservecentral.dto.ProdReservCentralResponseDTO;
import ao.ucan.reservecentral.exception.CentralJaConfiguradaException;
import ao.ucan.reservecentral.exception.RecursoNaoEncontradoException;
import ao.ucan.reservecentral.model.OperacaoCentral;
import ao.ucan.reservecentral.model.ProdReservCentral;
import ao.ucan.reservecentral.repository.ProdReservCentralRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProdReservCentrService {

    private static final int MAX_OPERACOES = 200;
    private static final int MAX_TENTATIVAS = 5;

    private final ProdReservCentralRepository repository;
    private final CentralPropertiesConfig props;

    // ─────────────────────────────────────────────────────────────
    // CRUD
    // ─────────────────────────────────────────────────────────────
    public ProdReservCentralResponseDTO salvar(ProdReservCentralRequestDTO dto) {
        validar(dto);
        if (repository.count() > 0) 
        {
            throw new CentralJaConfiguradaException("A central já está configurada; use PUT /api/central/{id}");
        }

        ProdReservCentral model = new ProdReservCentral();
        model.setCapProd(dto.capProd());
        model.setCapStorage(dto.capStorage());
        model.setProdAtual(dto.prodAtual());
        model.setEnergiaArmaz(dto.energiaArmaz());
        model.setReservaMin(dto.reservaMin());
        model.setLimitFornecimento(dto.limitFornecimento());

        return toResponse(repository.save(model));
    }

    public ProdReservCentralResponseDTO actualizarById(String id, ProdReservCentralRequestDTO dto) {
        validar(dto);
        
        ProdReservCentral obtido = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de consumo não encontrado: " + id));
        
        
        obtido.setCapProd(dto.capProd());
        obtido.setCapStorage(dto.capStorage());
        obtido.setProdAtual(dto.prodAtual());
        obtido.setEnergiaArmaz(dto.energiaArmaz());
        obtido.setReservaMin(dto.reservaMin());
        obtido.setLimitFornecimento(dto.limitFornecimento());

        repository.save(obtido);
        return toResponse(obtido);
    }

    /** null se a central ainda não foi configurada. */
    public ProdReservCentralResponseDTO dadosCentral() {
        return primeira().map(this::toResponse).orElse(null);
    }

    // ─────────────────────────────────────────────────────────────
    // Disponibilidade (só leitura)
    // ─────────────────────────────────────────────────────────────
    public EnergiaDispResponseDTO energiaDisponivel() {
        return primeira()
            .map(c -> {
                if (janelaExpirada(c, Instant.now())) {      // não grava, só simula a janela nova
                    c.setFornecidoJanelaKwh(BigDecimal.ZERO);
                    c.setProducaoUsadaJanelaKwh(BigDecimal.ZERO);
                }
                return new EnergiaDispResponseDTO(calcular(c).total());
            })
            .orElse(new EnergiaDispResponseDTO(BigDecimal.ZERO));
    }

    // ─────────────────────────────────────────────────────────────
    // Fornecimento: idempotente + atómico + produção antes da reserva
    // ─────────────────────────────────────────────────────────────
    public OperacaoCentral fornecer(String correlationId, String nodeId, BigDecimal pedido) {
        if (pedido == null || pedido.signum() <= 0) {
            return operacao(correlationId, nodeId, BigDecimal.ZERO, BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO, "pedido-invalido");
        }

        for (int tentativa = 1; tentativa <= MAX_TENTATIVAS; tentativa++) {
            Optional<ProdReservCentral> opt = primeira();
            if (opt.isEmpty()) {
                log.warn("Pedido {} recusado: central não configurada", correlationId);
                return operacao(correlationId, nodeId, pedido, BigDecimal.ZERO,
                        BigDecimal.ZERO, BigDecimal.ZERO, "central-nao-configurada");
            }
            ProdReservCentral c = opt.get();
            if (c.getOperacoes() == null) c.setOperacoes(new ArrayList<>());

            // 1) Idempotência: mesmo correlationId => devolve a mesma resposta, sem debitar de novo
            if (correlationId != null) {
                Optional<OperacaoCentral> existente = c.getOperacoes().stream()
                        .filter(o -> correlationId.equals(o.getCorrelationId()))
                        .findFirst();
                if (existente.isPresent()) {
                    log.info("Pedido duplicado {} — a reenviar a mesma oferta", correlationId);
                    return existente.get();
                }
            }

            // 2) Calcular: reserva primeiro, depois produção, limitado por limitFornecimento/janela
            rolarJanela(c, Instant.now());
            Disponivel d = calcular(c);

            BigDecimal fornecer = pedido.min(d.total());
            BigDecimal daProducao = fornecer.min(d.producao());   // produção primeiro
            BigDecimal daReserva = fornecer.subtract(daProducao);  // reserva só para o que faltar

            c.setEnergiaArmaz(c.getEnergiaArmaz().subtract(daReserva));
            c.setProducaoUsadaJanelaKwh(c.getProducaoUsadaJanelaKwh().add(daProducao));
            c.setFornecidoJanelaKwh(c.getFornecidoJanelaKwh().add(fornecer));

            String motivo = fornecer.signum() == 0 ? "sem-energia-disponivel"
                          : fornecer.compareTo(pedido) < 0 ? "parcial" : "total";
            OperacaoCentral op = operacao(correlationId, nodeId, pedido, fornecer, daProducao, daReserva, motivo);

            if (correlationId != null) {
                c.getOperacoes().add(op);
                while (c.getOperacoes().size() > MAX_OPERACOES) c.getOperacoes().remove(0);
            }

            // 3) Gravação atómica (débito + registo da operação no mesmo documento, com @Version)
            try {
                repository.save(c);
                log.info("Central forneceu {} kWh (produção={}, reserva={}) a {} | pedido={} | corr={}",
                        fornecer, daProducao, daReserva, nodeId, pedido, correlationId);
                return op;
            } catch (OptimisticLockingFailureException e) {
                log.warn("Conflito de concorrência na central (tentativa {}/{})", tentativa, MAX_TENTATIVAS);
            }
        }
        throw new IllegalStateException("Não foi possível debitar a central após " + MAX_TENTATIVAS + " tentativas");
    }

    // ─────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────
    private record Disponivel(BigDecimal producao, BigDecimal reserva, BigDecimal total) {}

    private Disponivel calcular(ProdReservCentral c) {
        BigDecimal horas = props.getIntervaloHoras();
        BigDecimal producao = c.getProdAtual().multiply(horas)
                .subtract(c.getProducaoUsadaJanelaKwh()).max(BigDecimal.ZERO);
        BigDecimal reserva = c.getEnergiaArmaz().subtract(c.getReservaMin()).max(BigDecimal.ZERO);
        BigDecimal limite = c.getLimitFornecimento().multiply(horas)
                .subtract(c.getFornecidoJanelaKwh()).max(BigDecimal.ZERO);
        return new Disponivel(producao, reserva, producao.add(reserva).min(limite));
    }

    private boolean janelaExpirada(ProdReservCentral c, Instant agora) {
        return c.getJanelaInicio() == null
            || Duration.between(c.getJanelaInicio(), agora).getSeconds() >= props.getJanelaSegundos();
    }

    private void rolarJanela(ProdReservCentral c, Instant agora) {
        if (janelaExpirada(c, agora)) {
            c.setJanelaInicio(agora);
            c.setFornecidoJanelaKwh(BigDecimal.ZERO);
            c.setProducaoUsadaJanelaKwh(BigDecimal.ZERO);
        }
    }

    private OperacaoCentral operacao(String corr, String nodeId, BigDecimal pedido, BigDecimal fornecido,
                                     BigDecimal daProducao, BigDecimal daReserva, String motivo) {
        return new OperacaoCentral(corr, nodeId, pedido, fornecido, daProducao, daReserva, motivo, Instant.now());
    }

    private Optional<ProdReservCentral> primeira() {
        return repository.findAll().stream().findFirst();
    }

    private void validar(ProdReservCentralRequestDTO dto) {
        if (dto.energiaArmaz().compareTo(dto.capStorage()) > 0)
            throw new IllegalArgumentException("energiaArmaz (" + dto.energiaArmaz()
                    + ") não pode exceder capStorage (" + dto.capStorage() + ")");
        if (dto.energiaArmaz().compareTo(dto.reservaMin()) < 0)
            throw new IllegalArgumentException("energiaArmaz (" + dto.energiaArmaz()
                    + ") não pode ser inferior à reservaMin (" + dto.reservaMin() + ")");
        if (dto.prodAtual().compareTo(dto.capProd()) > 0)
            throw new IllegalArgumentException("prodAtual (" + dto.prodAtual()
                    + ") não pode exceder capProd (" + dto.capProd() + ")");
        if (dto.reservaMin().compareTo(dto.capStorage()) > 0)
            throw new IllegalArgumentException("reservaMin (" + dto.reservaMin()
                    + ") não pode exceder capStorage (" + dto.capStorage() + ")");
    }

    public ProdReservCentralResponseDTO toResponse(ProdReservCentral e) {
        return new ProdReservCentralResponseDTO(e.getId(), e.getCapProd(), e.getCapStorage(),
                e.getProdAtual(), e.getEnergiaArmaz(), e.getReservaMin(), e.getLimitFornecimento());
    }
}