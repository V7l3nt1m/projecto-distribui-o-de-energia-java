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
import ao.ucan.consumernode.event.DispositivoAlteradoEvent;
import java.math.BigDecimal;
import org.springframework.context.ApplicationEventPublisher;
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
    private final ApplicationEventPublisher publisher;
    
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
       publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.STORAGE));

       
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
       publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.STORAGE));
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
       publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.STORAGE));
        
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
    
    public BigDecimal calcularEnergyDispById(String id)
    {
        Optional<DisStorage> device = repository.findById(id);
        if (device.isEmpty()) return null;
        
        DisStorage storageDev = device.get();
        
        BigDecimal energiaDisponivel = storageDev.getEnergArmazenada();
        
        return energiaDisponivel.subtract(storageDev.getReservMin()).max(BigDecimal.ZERO);
    }
    
    public BigDecimal calcularAllEnergyDisp()
    {
        List<DisStorage> todosDevices = repository.findAll();
        
        BigDecimal energiaDisponivel = BigDecimal.ZERO;
        
        for (DisStorage device : todosDevices) 
        {
            BigDecimal energia = device.getEnergArmazenada()
                .subtract(device.getReservMin())
                .max(BigDecimal.ZERO);

                energiaDisponivel = energiaDisponivel.add(energia);
        }
        
        return energiaDisponivel;
    }
    
    public BigDecimal calcularEspaceDispById(String id)
    {
        Optional<DisStorage> device = repository.findById(id);
        if (device.isEmpty()) return null;
        
        DisStorage storageDev = device.get();
        
        BigDecimal espacoDisponivel = storageDev.getCapMax();
        
        return espacoDisponivel.subtract(storageDev.getEnergArmazenada()).max(BigDecimal.ZERO);
    }
    
    public BigDecimal calcularAllEspaceDisp()
    {
        List<DisStorage> todosDevices = repository.findAll();
        
        BigDecimal espacoDisponivel = BigDecimal.ZERO;
        
        for (DisStorage device : todosDevices) 
        {
            BigDecimal espaco = device.getCapMax()
                .subtract(device.getEnergArmazenada())
                .max(BigDecimal.ZERO);

                espacoDisponivel = espacoDisponivel.add(espaco);
        }
        
        return espacoDisponivel;
    }

    public BigDecimal calcularPotenciaMaxCarga()
    {
        List<DisStorage> todosDevices = repository.findAll();
        
        BigDecimal potenciaMaxCarga = BigDecimal.ZERO;
        
        for (DisStorage todosDevice : todosDevices) 
        {
            potenciaMaxCarga = potenciaMaxCarga.add(todosDevice.getLimCarga());
        }
        
        return potenciaMaxCarga;
    }
    
    public BigDecimal calcularPotenciaMaxDescarga()
    {
        List<DisStorage> todosDevices = repository.findAll();
        
        BigDecimal potenciaMaxDescarga = BigDecimal.ZERO;
        
        for (DisStorage todosDevice : todosDevices) 
        {
            potenciaMaxDescarga = potenciaMaxDescarga.add(todosDevice.getLimDescarga());
        }
        
        return potenciaMaxDescarga;
    }
}