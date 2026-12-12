/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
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
import java.util.Optional;
import ao.ucan.consumernode.config.AppPropertiesConfig;
import ao.ucan.consumernode.event.DispositivoAlteradoEvent;
import ao.ucan.consumernode.exception.RecursoNaoEncontradoException;
import ao.ucan.consumernode.model.EstadoProducao;
import java.math.BigDecimal;
import java.time.LocalTime;
import org.springframework.context.ApplicationEventPublisher;
/**
 *
 * @author pradopc
 */
@Service
@RequiredArgsConstructor
public class DisProducaoService 
{
    private final DisProducaoRepository repository;
    private final AppPropertiesConfig appProp;
    private final ApplicationEventPublisher publisher;
    
    public DisProducaoResponseDTO salvar(DisProducaoRequestDTO dto)
    {
        if (dto.prodAtual().compareTo(dto.capacidade()) > 0) {
            throw new IllegalArgumentException("prodAtual não pode exceder a capacidade");
        }
        
       DisProducao modelProducao = new DisProducao();
       modelProducao.setNodeId(appProp.getNodeId());
       modelProducao.setNome(dto.nome());
       modelProducao.setCapacidade(dto.capacidade());
       modelProducao.setProdAtual(dto.prodAtual());
       modelProducao.setEstado(EstadoProducao.INACTIVO);
       modelProducao.setPerfilInicio(dto.perfilInicio());   // ← NOVO
        modelProducao.setPerfilFim(dto.perfilFim());
       
       DisProducao producaoSalvo = repository.save(modelProducao);
       publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.PRODUCAO));
       
       
       return new DisProducaoResponseDTO(producaoSalvo.getId(), producaoSalvo.getNodeId(),
               producaoSalvo.getNome(), producaoSalvo.getCapacidade(),
               producaoSalvo.getProdAtual(),producaoSalvo.getPerfilInicio(),producaoSalvo.getPerfilFim(), producaoSalvo.getEstado());
    }
    
    public Boolean removerDisp(String id)
    {
        Boolean dispExists = repository.existsById(id);
        
        if(dispExists)
        {
            repository.deleteById(id);
            publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.PRODUCAO));

            return true;
        }
        
        return false;   
    }
    
    public DisProducaoResponseDTO actualizarById(String id, DisProducaoRequestDTO dto)
    {
        if (dto.prodAtual().compareTo(dto.capacidade()) > 0) {
            throw new IllegalArgumentException("prodAtual não pode exceder a capacidade");
        }
        
         DisProducao dispositivoObtido = repository.findById(id)
        .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de Producao não encontrado: " + id));
        
        dispositivoObtido.setNome(dto.nome());
        dispositivoObtido.setCapacidade(dto.capacidade());
        dispositivoObtido.setProdAtual(dto.prodAtual());
        dispositivoObtido.setPerfilInicio(dto.perfilInicio());
        dispositivoObtido.setPerfilFim(dto.perfilFim());
        
        repository.save(dispositivoObtido);
        publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.PRODUCAO));

        
        return new DisProducaoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(),
                dispositivoObtido.getNome(), dispositivoObtido.getCapacidade(),
                dispositivoObtido.getProdAtual(),dispositivoObtido.getPerfilInicio(),dispositivoObtido.getPerfilFim(), dispositivoObtido.getEstado());
    }
    
    public DispProducaoEstadoResponseDTO alterarEstado(String id, DispProducaoEstadoRequestDTO dto)
    {
        DisProducao dispositivoObtido = repository.findById(id)
        .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de Producao não encontrado: " + id));
        
        dispositivoObtido.setEstado(dto.estado());
        
        repository.save(dispositivoObtido);
        publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.PRODUCAO));

        
        return new DispProducaoEstadoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(),
                dispositivoObtido.getNome(), dispositivoObtido.getEstado());
    }
    
    public DisProducaoResponseDTO getById(String id)
    {
        DisProducao dispositivoObtido = repository.findById(id)
        .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de Producao não encontrado: " + id));
        
        return new DisProducaoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(),
                dispositivoObtido.getNome(), dispositivoObtido.getCapacidade(),
                dispositivoObtido.getProdAtual(),dispositivoObtido.getPerfilInicio(),dispositivoObtido.getPerfilFim(), dispositivoObtido.getEstado());
    }
    
    public List<DisProducaoResponseDTO> getAllDevices()
    {
        List<DisProducao> todosDevices = repository.findAll();
        
        return todosDevices.stream()
                .map(fnctn -> new DisProducaoResponseDTO(fnctn.getId(), fnctn.getNodeId(), fnctn.getNome(),
                        fnctn.getCapacidade(), fnctn.getProdAtual(),fnctn.getPerfilInicio(),fnctn.getPerfilFim(), fnctn.getEstado()))
                .toList();
    }
    
    public BigDecimal getProducaoAtualKwh(BigDecimal intervaloHoras) {
    BigDecimal producaoKwh = BigDecimal.ZERO;
    LocalTime agora = LocalTime.now();

    for (DisProducao dispositivo : repository.findAll()) {
        if (dispositivo.getEstado() == EstadoProducao.ACTIVO
            && dentroDoPerfil(agora, dispositivo.getPerfilInicio(), dispositivo.getPerfilFim())) {  // ← NOVO
            BigDecimal energia = dispositivo.getProdAtual().multiply(intervaloHoras);
            producaoKwh = producaoKwh.add(energia);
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
    return !agora.isBefore(inicio) || !agora.isAfter(fim);
}
}