package ao.ucan.consumernode.service;

import ao.ucan.consumernode.repository.DisProducaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ao.ucan.consumernode.model.DisProducao;
import ao.ucan.consumernode.dto.DisProducaoRequestDTO;
import ao.ucan.consumernode.dto.DisProducaoResponseDTO;
import ao.ucan.consumernode.dto.DispProducaoEstadoRequestDTO;
import ao.ucan.consumernode.dto.DispProducaoEstadoResponseDTO;
import java.util.List;
import ao.ucan.consumernode.config.AppPropertiesConfig;
import ao.ucan.consumernode.event.DispositivoAlteradoEvent;
import ao.ucan.consumernode.exception.RecursoNaoEncontradoException;
import ao.ucan.consumernode.model.EstadoProducao;
import java.math.BigDecimal;
import java.time.LocalTime;
import org.springframework.context.ApplicationEventPublisher;

@Service
@RequiredArgsConstructor
public class DisProducaoService
{
    private final DisProducaoRepository repository;
    private final AppPropertiesConfig appProp;
    private final ApplicationEventPublisher publisher;

    // ─────────────────────────────────────────────────────────────
    // Regra única: potência (kW) de um dispositivo
    // ─────────────────────────────────────────────────────────────
    /** Potência nominal que o dispositivo debita quando ACTIVO; caso contrário 0. */
    private BigDecimal potenciaKw(DisProducao d) {
        return d.getEstado() == EstadoProducao.ACTIVO ? d.getCapacidade() : BigDecimal.ZERO;
    }

    private void validarCapacidade(BigDecimal capacidade) {
        if (capacidade == null || capacidade.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Capacidade é obrigatória e deve ser > 0");
        }
    }

    private void notificarAlteracao() {
        publisher.publishEvent(new DispositivoAlteradoEvent(
            appProp.getNodeId(),
            DispositivoAlteradoEvent.TipoDispositivoAlterado.PRODUCAO
        ));
    }

    private DisProducaoResponseDTO toDto(DisProducao d) {
        return new DisProducaoResponseDTO(
            d.getId(), d.getNodeId(), d.getNome(), d.getCapacidade(),
            d.getProdAtual(), d.getPerfilInicio(), d.getPerfilFim(), d.getEstado()
        );
    }

    // ─────────────────────────────────────────────────────────────
    // CRUD
    // ─────────────────────────────────────────────────────────────
    public DisProducaoResponseDTO salvar(DisProducaoRequestDTO dto)
    {
        validarCapacidade(dto.capacidade());

        DisProducao modelProducao = new DisProducao();
        modelProducao.setNodeId(appProp.getNodeId());
        modelProducao.setNome(dto.nome());
        modelProducao.setCapacidade(dto.capacidade());
        modelProducao.setEstado(EstadoProducao.INACTIVO);
        modelProducao.setProdAtual(potenciaKw(modelProducao));   // INACTIVO → 0
        modelProducao.setPerfilInicio(dto.perfilInicio());
        modelProducao.setPerfilFim(dto.perfilFim());

        DisProducao salvo = repository.save(modelProducao);
        notificarAlteracao();
        return toDto(salvo);
    }

    public Boolean removerDisp(String id)
    {
        if (repository.existsById(id)) {
            repository.deleteById(id);
            notificarAlteracao();
            return true;
        }
        return false;
    }

    public DisProducaoResponseDTO actualizarById(String id, DisProducaoRequestDTO dto)
    {
        validarCapacidade(dto.capacidade());

        DisProducao d = repository.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de Producao não encontrado: " + id));

        d.setNome(dto.nome());
        d.setCapacidade(dto.capacidade());
        d.setPerfilInicio(dto.perfilInicio());
        d.setPerfilFim(dto.perfilFim());
        d.setProdAtual(potenciaKw(d));      // acompanha a nova capacidade se estiver ACTIVO

        repository.save(d);
        notificarAlteracao();
        return toDto(d);
    }

    public DispProducaoEstadoResponseDTO alterarEstado(String id, DispProducaoEstadoRequestDTO dto)
    {
        DisProducao d = repository.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de Producao não encontrado: " + id));

        d.setEstado(dto.estado());
        d.setProdAtual(potenciaKw(d));      // ACTIVO → capacidade, outro estado → 0

        repository.save(d);
        notificarAlteracao();

        return new DispProducaoEstadoResponseDTO(d.getId(), d.getNodeId(), d.getNome(), d.getEstado());
    }

    public DisProducaoResponseDTO getById(String id)
    {
        DisProducao d = repository.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de Producao não encontrado: " + id));
        return toDto(d);
    }

    public List<DisProducaoResponseDTO> getAllDevices()
    {
        return repository.findAll().stream().map(this::toDto).toList();
    }

    // ─────────────────────────────────────────────────────────────
    // Produção do node no intervalo (kWh) — usada pelo BalancoService
    // ─────────────────────────────────────────────────────────────
    public BigDecimal getProducaoAtualKwh(BigDecimal intervaloHoras)
    {
        BigDecimal producaoKwh = BigDecimal.ZERO;
        LocalTime agora = LocalTime.now();

        for (DisProducao d : repository.findAll()) {
            if (dentroDoPerfil(agora, d.getPerfilInicio(), d.getPerfilFim())) {
                // kW × h = kWh; potenciaKw já é 0 se não estiver ACTIVO
                producaoKwh = producaoKwh.add(potenciaKw(d).multiply(intervaloHoras));
            }
        }
        return producaoKwh;
    }

    private boolean dentroDoPerfil(LocalTime agora, LocalTime inicio, LocalTime fim) {
        if (inicio == null || fim == null) return true;
        if (inicio.equals(fim)) return true;
        if (inicio.isBefore(fim)) {
            return !agora.isBefore(inicio) && !agora.isAfter(fim);
        }
        return !agora.isBefore(inicio) || !agora.isAfter(fim);   // perfil que passa a meia-noite
    }
}