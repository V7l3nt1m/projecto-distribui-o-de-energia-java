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
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
/**
 *
 * @author pradopc
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DisStorageService 
{
    private final DisStorageRepository repository;
    private final AppPropertiesConfig appProp;
    private final ApplicationEventPublisher publisher;
    private final KafkaConsService kafkaConsService;
    
    public DisStorageResponseDTO salvar(DisStorageRequestDTO dto)
    {
        // ── Validações de negócio ──
    if (dto.energArmazenada().compareTo(dto.capMax()) > 0) {
        throw new IllegalArgumentException(
            "energArmazenada (" + dto.energArmazenada()
            + ") não pode exceder capMax (" + dto.capMax() + ")");
    }
    if (dto.reservMin().compareTo(dto.capMax()) > 0) {
        throw new IllegalArgumentException(
            "reservMin (" + dto.reservMin()
            + ") não pode exceder capMax (" + dto.capMax() + ")");
    }
    
       DisStorage modelStorage = new DisStorage();
       modelStorage.setNodeId(appProp.getNodeId());
       modelStorage.setCapMax(dto.capMax());
       modelStorage.setEnergArmazenada(dto.energArmazenada());
       modelStorage.setReservMin(dto.reservMin());
       modelStorage.setLimCarga(dto.limCarga());
       modelStorage.setLimDescarga(dto.limDescarga());
       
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
        
        // ── Validações de negócio ──
    if (dto.energArmazenada().compareTo(dto.capMax()) > 0) {
        throw new IllegalArgumentException("energArmazenada não pode exceder capMax");
    }
    if (dto.reservMin().compareTo(dto.capMax()) > 0) {
        throw new IllegalArgumentException("reservMin não pode exceder capMax");
    }
        
        DisStorage dispositivoObtido = dispositivo.get();
        
        dispositivoObtido.setCapMax(dto.capMax());
        dispositivoObtido.setEnergArmazenada(dto.energArmazenada());
        dispositivoObtido.setReservMin(dto.reservMin());
        dispositivoObtido.setLimCarga(dto.limCarga());
        dispositivoObtido.setLimDescarga(dto.limDescarga());
        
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
    
    public BigDecimal carregar(BigDecimal kwh) {
        BigDecimal intervalo = appProp.getIntervaloHoras();
        BigDecimal restante = kwh;
        BigDecimal totalCarregado = BigDecimal.ZERO;

        for (DisStorage bateria : repository.findAll()) {
            if (restante.signum() <= 0) break;

            // Espaço disponível na bateria
            BigDecimal espaco = bateria.getCapMax().subtract(bateria.getEnergArmazenada());

            // Limite de carga em energia: potência × intervalo
            BigDecimal limCargaKwh = bateria.getLimCarga().multiply(intervalo);

            // Energia que pode ser carregada nesta bateria
            BigDecimal cargaPossivel = espaco.min(restante).min(limCargaKwh);

            if (cargaPossivel.signum() > 0) {
                bateria.setEnergArmazenada(bateria.getEnergArmazenada().add(cargaPossivel));
                repository.save(bateria);   // grava no MongoDB
                restante = restante.subtract(cargaPossivel);
                totalCarregado = totalCarregado.add(cargaPossivel);

                log.info("Bateria carregada: {} kWh | nova energia: {} kWh",
                    cargaPossivel, bateria.getEnergArmazenada());
            }
        }

        if (totalCarregado.signum() > 0) {
    publicarStorageAtualizado();   // publica ENERGY_STORAGE_UPDATED
}

        return totalCarregado;
    }
    
    
        public BigDecimal descarregar(BigDecimal kwh) {
        BigDecimal intervalo = appProp.getIntervaloHoras();
        BigDecimal restante = kwh;
        BigDecimal totalDescarregado = BigDecimal.ZERO;

        for (DisStorage bateria : repository.findAll()) {
            if (restante.signum() <= 0) break;

            // Energia acima da reserva mínima
            BigDecimal disponivel = bateria.getEnergArmazenada()
                .subtract(bateria.getReservMin())
                .max(BigDecimal.ZERO);

            // Limite de descarga em energia: potência × intervalo
            BigDecimal limDescargaKwh = bateria.getLimDescarga().multiply(intervalo);

            // Energia que pode ser descarregada nesta bateria
            BigDecimal descargaPossivel = disponivel.min(restante).min(limDescargaKwh);

            if (descargaPossivel.signum() > 0) {
                bateria.setEnergArmazenada(bateria.getEnergArmazenada().subtract(descargaPossivel));
                repository.save(bateria);   // grava no MongoDB
                restante = restante.subtract(descargaPossivel);
                totalDescarregado = totalDescarregado.add(descargaPossivel);

                log.info("Bateria descarregada: {} kWh | nova energia: {} kWh",
                    descargaPossivel, bateria.getEnergArmazenada());
            }
        }

        if (totalDescarregado.signum() > 0) {
            publicarStorageAtualizado();   // publica UMA vez, no fim
        }

        return totalDescarregado;
    }
    
        private void publicarStorageAtualizado() {
    kafkaConsService.publicarStorageActualizadoPorValores(
        appProp.getNodeId(),
        calcularAllEnergyDisp(),
        calcularAllEspaceDisp(),
        calcularPotenciaMaxCarga(),
        calcularPotenciaMaxDescarga()
    );
}
    
}