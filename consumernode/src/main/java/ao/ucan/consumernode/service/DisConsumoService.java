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
import ao.ucan.consumernode.dto.DiscConsumoEstadoRequestDTO;
import ao.ucan.consumernode.dto.DiscConsumoEstadoResponseDTO;
import java.util.Optional;

/**
 *
 * @author pradopc
 */
@Service
@RequiredArgsConstructor
public class DisConsumoService 
{
    private final DisConsumoRepository repository;
    
    public DisConsumoResponseDTO salvar(DisConsumoRequestDTO dto)
    {
       DisConsumo modelConsumo = new DisConsumo();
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
       dispositivoObtido.setEstado(dto.getEstado());
       dispositivoObtido.setPrioridade(dto.getPrioridade());
       dispositivoObtido.setPerfilUtilInicio(dto.getPerfilUtilInicio());
       dispositivoObtido.setPerfilUtilFim(dto.getPerfilUtilFim());
        
       
        
        repository.save(dispositivoObtido);
        
        return new DisConsumoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(), dispositivoObtido.getNome(),
        dispositivoObtido.getPotencia(), dispositivoObtido.getEstado(), dispositivoObtido.getPrioridade(), dispositivoObtido.getPerfilUtilInicio(),
        dispositivoObtido.getPerfilUtilFim());
    }
    
    
    
    public DiscConsumoEstadoResponseDTO alterarEstado(String id, DiscConsumoEstadoRequestDTO dto)
    {
        Optional<DisConsumo> dispositivo = repository.findById(id);
       
        
        if (dispositivo.isEmpty()) return null;
        
        DisConsumo dispositivoObtido = dispositivo.get();
        
        dispositivoObtido.setEstado(dto.getEstado());
        
        repository.save(dispositivoObtido);
        
        return new DiscConsumoEstadoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(), dispositivoObtido.getNome(), 
                dispositivoObtido.getEstado());

    }
    
    //pegar dispositivos por nodeId, pegar todos os devices
}
