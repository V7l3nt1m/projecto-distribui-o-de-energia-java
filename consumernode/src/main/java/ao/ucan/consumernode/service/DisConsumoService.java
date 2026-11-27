/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.service;

import ao.ucan.consumernode.repository.DisConsumoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ao.ucan.consumernode.model.DisConsumo;
import ao.ucan.consumernode.dto.DisConsumoRequestDTO;
import ao.ucan.consumernode.dto.DisConsumoResponseDTO;
import ao.ucan.consumernode.dto.DispEstadoRequestDTO;
import ao.ucan.consumernode.dto.DispEstadoResponseDTO;
import java.util.List;
import java.util.Optional;
import ao.ucan.consumernode.config.AppPropertiesConfig;

/**
 *
 * @author pradopc
 */
@Service
@RequiredArgsConstructor
public class DisConsumoService 
{
    
    private final DisConsumoRepository repository;
    private final AppPropertiesConfig appProp;
    
    
    public DisConsumoResponseDTO salvar(DisConsumoRequestDTO dto)
    {
       DisConsumo modelConsumo = new DisConsumo();
       modelConsumo.setNodeId(appProp.getNodeId());
       modelConsumo.setNome(dto.getNome());
       modelConsumo.setPotencia(dto.getPotencia());
       modelConsumo.setPrioridade(dto.getPrioridade());
       modelConsumo.setPerfilUtilInicio(dto.getPerfilUtilInicio());
       modelConsumo.setPerfilUtilFim(dto.getPerfilUtilFim());
       
       DisConsumo consumoSalvo = repository.save(modelConsumo);
       
       return new DisConsumoResponseDTO(consumoSalvo.getId(), consumoSalvo.getNodeId(),
               consumoSalvo.getNome(),consumoSalvo.getPotencia(),
               consumoSalvo.getEstado(),consumoSalvo.getPrioridade(),
               consumoSalvo.getPerfilUtilInicio(), consumoSalvo.getPerfilUtilFim());
       
    }
    
    public Boolean removerDisp(String id)
    {
        Boolean dispExists = repository.existsById(id);
        
        if(dispExists)
        {
            repository.deleteById(id);
            return true;
        }
        
        return false;   
    }
    
    public DisConsumoResponseDTO actualizarById(String id, DisConsumoRequestDTO dto)
    {
        Optional<DisConsumo> dispositivo = repository.findById(id);
       
        
        if (dispositivo.isEmpty()) return null;
        
       DisConsumo dispositivoObtido = dispositivo.get();
        
       dispositivoObtido.setNome(dto.getNome());
       dispositivoObtido.setPotencia(dto.getPotencia());
       dispositivoObtido.setPrioridade(dto.getPrioridade());
       dispositivoObtido.setPerfilUtilInicio(dto.getPerfilUtilInicio());
       dispositivoObtido.setPerfilUtilFim(dto.getPerfilUtilFim());
        
       
        
        repository.save(dispositivoObtido);
        
        return new DisConsumoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(), dispositivoObtido.getNome(),
        dispositivoObtido.getPotencia(), dispositivoObtido.getEstado(), dispositivoObtido.getPrioridade(), dispositivoObtido.getPerfilUtilInicio(),
        dispositivoObtido.getPerfilUtilFim());
    }
    
    
    
    public DispEstadoResponseDTO alterarEstado(String id, DispEstadoRequestDTO dto)
    {
        Optional<DisConsumo> dispositivo = repository.findById(id);
       
        
        if (dispositivo.isEmpty()) return null;
        
        DisConsumo dispositivoObtido = dispositivo.get();
        
        dispositivoObtido.setEstado(dto.getEstado());
        
        repository.save(dispositivoObtido);
        
        return new DispEstadoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(), dispositivoObtido.getNome(), 
                dispositivoObtido.getEstado());

    }
    
    public DisConsumoResponseDTO getById(String id)
    {
        Optional<DisConsumo> disById = repository.findById(id);
        if (disById.isEmpty()) return null;
        
        DisConsumo dispositivoObtido = disById.get();
        
        return new DisConsumoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(), dispositivoObtido.getNome(),
        dispositivoObtido.getPotencia(), dispositivoObtido.getEstado(), dispositivoObtido.getPrioridade(), dispositivoObtido.getPerfilUtilInicio(),
        dispositivoObtido.getPerfilUtilFim());
    }
    
    
    public List<DisConsumoResponseDTO> getAllDevices()
    {
        List<DisConsumo> todosDevices = repository.findAll();
        
        return todosDevices.stream()
                .map(fnctn -> new DisConsumoResponseDTO(fnctn.getId(), fnctn.getNodeId(), fnctn.getNome(),
        fnctn.getPotencia(), fnctn.getEstado(), fnctn.getPrioridade(), fnctn.getPerfilUtilInicio(),
        fnctn.getPerfilUtilFim()))
                .toList();
    }
    
    public List<DisConsumoResponseDTO> getAllDevByNodeId(String nodeId)
    {
        List<DisConsumo> findByNodeId = repository.findByNodeId(nodeId);
        
        if (findByNodeId.isEmpty()) return null;
        
        return findByNodeId.stream()
                .map(fnctn -> new DisConsumoResponseDTO(fnctn.getId(), fnctn.getNodeId(), fnctn.getNome(),
        fnctn.getPotencia(), fnctn.getEstado(), fnctn.getPrioridade(), fnctn.getPerfilUtilInicio(),
        fnctn.getPerfilUtilFim()))
                .toList();
    }
    
    
    
}
