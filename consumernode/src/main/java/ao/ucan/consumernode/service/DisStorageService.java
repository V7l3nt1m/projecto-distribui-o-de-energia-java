/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.service;

import ao.ucan.consumernode.repository.DisStorageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ao.ucan.consumernode.model.DisStorage;
import ao.ucan.consumernode.dto.DisStorageRequestDTO;
import ao.ucan.consumernode.dto.DisStorageResponseDTO;
import java.util.List;
import java.util.Optional;
import ao.ucan.consumernode.config.AppPropertiesConfig;
/**
 *
 * @author pradopc
 */
@Service
@RequiredArgsConstructor
public class DisStorageService 
{
    private final DisStorageRepository repository;
    private final AppPropertiesConfig appProp;
    
    public DisStorageResponseDTO salvar(DisStorageRequestDTO dto)
    {
       DisStorage modelStorage = new DisStorage();
       modelStorage.setNodeId(appProp.getNodeId());
       modelStorage.setCapMax(dto.getCapMax());
       modelStorage.setEnergArmazenada(dto.getEnergArmazenada());
       modelStorage.setReservMin(dto.getReservMin());
       modelStorage.setLimCarga(dto.getLimCarga());
       modelStorage.setLimDescarga(dto.getLimDescarga());
       
       DisStorage storageSalvo = repository.save(modelStorage);
       
       return new DisStorageResponseDTO(storageSalvo.getId(), storageSalvo.getNodeId(),
               storageSalvo.getCapMax(), storageSalvo.getEnergArmazenada(),
               storageSalvo.getReservMin(), storageSalvo.getLimCarga(),
               storageSalvo.getLimDescarga());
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
    
    public DisStorageResponseDTO actualizarById(String id, DisStorageRequestDTO dto)
    {
        Optional<DisStorage> dispositivo = repository.findById(id);
        
        if (dispositivo.isEmpty()) return null;
        
        DisStorage dispositivoObtido = dispositivo.get();
        
        dispositivoObtido.setCapMax(dto.getCapMax());
        dispositivoObtido.setEnergArmazenada(dto.getEnergArmazenada());
        dispositivoObtido.setReservMin(dto.getReservMin());
        dispositivoObtido.setLimCarga(dto.getLimCarga());
        dispositivoObtido.setLimDescarga(dto.getLimDescarga());
        
        repository.save(dispositivoObtido);
        
        return new DisStorageResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(),
                dispositivoObtido.getCapMax(), dispositivoObtido.getEnergArmazenada(),
                dispositivoObtido.getReservMin(), dispositivoObtido.getLimCarga(),
                dispositivoObtido.getLimDescarga());
    }
    
    public DisStorageResponseDTO getById(String id)
    {
        Optional<DisStorage> disById = repository.findById(id);
        if (disById.isEmpty()) return null;
        
        DisStorage dispositivoObtido = disById.get();
        
        return new DisStorageResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(),
                dispositivoObtido.getCapMax(), dispositivoObtido.getEnergArmazenada(),
                dispositivoObtido.getReservMin(), dispositivoObtido.getLimCarga(),
                dispositivoObtido.getLimDescarga());
    }
    
    public List<DisStorageResponseDTO> getAllDevices()
    {
        List<DisStorage> todosDevices = repository.findAll();
        
        return todosDevices.stream()
                .map(fnctn -> new DisStorageResponseDTO(fnctn.getId(), fnctn.getNodeId(),
                        fnctn.getCapMax(), fnctn.getEnergArmazenada(), fnctn.getReservMin(),
                        fnctn.getLimCarga(), fnctn.getLimDescarga()))
                .toList();
    }
    
    public List<DisStorageResponseDTO> getAllDevByNodeId(String nodeId)
    {
        List<DisStorage> findByNodeId = repository.findByNodeId(nodeId);
        
        if (findByNodeId.isEmpty()) return null;
        
        return findByNodeId.stream()
                .map(fnctn -> new DisStorageResponseDTO(fnctn.getId(), fnctn.getNodeId(),
                        fnctn.getCapMax(), fnctn.getEnergArmazenada(), fnctn.getReservMin(),
                        fnctn.getLimCarga(), fnctn.getLimDescarga()))
                .toList();
    }
}