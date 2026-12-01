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
import ao.ucan.consumernode.dto.DispEstadoRequestDTO;
import ao.ucan.consumernode.dto.DispEstadoResponseDTO;
import java.util.List;
import java.util.Optional;
import ao.ucan.consumernode.config.AppPropertiesConfig;
import ao.ucan.consumernode.event.DispositivoAlteradoEvent;
import ao.ucan.consumernode.model.EstadoDisp;
import java.math.BigDecimal;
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
       DisProducao modelProducao = new DisProducao();
       modelProducao.setNodeId(appProp.getNodeId());
       modelProducao.setNome(dto.getNome());
       modelProducao.setCapacidade(dto.getCapacidade());
       modelProducao.setProdAtual(dto.getProdAtual());
       
       DisProducao producaoSalvo = repository.save(modelProducao);
       publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.CONSUMO));

       
       return new DisProducaoResponseDTO(producaoSalvo.getId(), producaoSalvo.getNodeId(),
               producaoSalvo.getNome(), producaoSalvo.getCapacidade(),
               producaoSalvo.getProdAtual(), producaoSalvo.getEstado());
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
        Optional<DisProducao> dispositivo = repository.findById(id);
        
        if (dispositivo.isEmpty()) return null;
        
        DisProducao dispositivoObtido = dispositivo.get();
        
        dispositivoObtido.setNome(dto.getNome());
        dispositivoObtido.setCapacidade(dto.getCapacidade());
        dispositivoObtido.setProdAtual(dto.getProdAtual());
        
        repository.save(dispositivoObtido);
        publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.PRODUCAO));

        
        return new DisProducaoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(),
                dispositivoObtido.getNome(), dispositivoObtido.getCapacidade(),
                dispositivoObtido.getProdAtual(), dispositivoObtido.getEstado());
    }
    
    public DispEstadoResponseDTO alterarEstado(String id, DispEstadoRequestDTO dto)
    {
        Optional<DisProducao> dispositivo = repository.findById(id);
        
        if (dispositivo.isEmpty()) return null;
        
        DisProducao dispositivoObtido = dispositivo.get();
        
        dispositivoObtido.setEstado(dto.getEstado());
        
        repository.save(dispositivoObtido);
        publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.PRODUCAO));

        
        return new DispEstadoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(),
                dispositivoObtido.getNome(), dispositivoObtido.getEstado());
    }
    
    public DisProducaoResponseDTO getById(String id)
    {
        Optional<DisProducao> disById = repository.findById(id);
        if (disById.isEmpty()) return null;
        
        DisProducao dispositivoObtido = disById.get();
        
        return new DisProducaoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(),
                dispositivoObtido.getNome(), dispositivoObtido.getCapacidade(),
                dispositivoObtido.getProdAtual(), dispositivoObtido.getEstado());
    }
    
    public List<DisProducaoResponseDTO> getAllDevices()
    {
        List<DisProducao> todosDevices = repository.findAll();
        
        return todosDevices.stream()
                .map(fnctn -> new DisProducaoResponseDTO(fnctn.getId(), fnctn.getNodeId(), fnctn.getNome(),
                        fnctn.getCapacidade(), fnctn.getProdAtual(), fnctn.getEstado()))
                .toList();
    }
    
    public BigDecimal getProducaoAtual()
    {
        BigDecimal prodAtual = BigDecimal.ZERO;
        
        List<DisProducao> findAlldev = repository.findAll();
                
        for (DisProducao dispositivo : findAlldev) 
        {
            if (dispositivo.getEstado() == EstadoDisp.ACTIVO) 
            {
                prodAtual = prodAtual.add(dispositivo.getProdAtual());
            }
        }
        
        return prodAtual;
    }
}