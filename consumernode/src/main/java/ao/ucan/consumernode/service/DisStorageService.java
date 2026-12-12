package ao.ucan.consumernode.service;

import ao.ucan.consumernode.repository.DisStorageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ao.ucan.consumernode.model.DisStorage;
import ao.ucan.consumernode.model.EstadoStorage;
import ao.ucan.consumernode.dto.DisStorageRequestDTO;
import ao.ucan.consumernode.dto.DisStorageResponseDTO;
import ao.ucan.consumernode.dto.DispStorageEstadoRequestDTO;
import ao.ucan.consumernode.dto.DispStorageEstadoResponseDTO;
import java.util.List;
import java.util.Optional;
import ao.ucan.consumernode.config.AppPropertiesConfig;
import ao.ucan.consumernode.event.DispositivoAlteradoEvent;
import ao.ucan.consumernode.exception.RecursoNaoEncontradoException;
import java.math.BigDecimal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;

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
       modelStorage.setNome(dto.nome());
       modelStorage.setCapMax(dto.capMax());
       modelStorage.setEnergArmazenada(dto.energArmazenada());
       modelStorage.setReservMin(dto.reservMin());
       modelStorage.setLimCarga(dto.limCarga());
       modelStorage.setLimDescarga(dto.limDescarga());
       modelStorage.setEstado(EstadoStorage.ACTIVO);
       
       DisStorage storageSalvo = repository.save(modelStorage);
       publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.STORAGE));

       return toResponse(storageSalvo);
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
        DisStorage dispositivoObtido = repository.findById(id)
        .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de Storage não encontrado: " + id));
        
        if (dto.energArmazenada().compareTo(dto.capMax()) > 0) {
            throw new IllegalArgumentException("energArmazenada não pode exceder capMax");
        }
        if (dto.reservMin().compareTo(dto.capMax()) > 0) {
            throw new IllegalArgumentException("reservMin não pode exceder capMax");
        }
                
        dispositivoObtido.setNome(dto.nome());
        dispositivoObtido.setCapMax(dto.capMax());
        dispositivoObtido.setEnergArmazenada(dto.energArmazenada());
        dispositivoObtido.setReservMin(dto.reservMin());
        dispositivoObtido.setLimCarga(dto.limCarga());
        dispositivoObtido.setLimDescarga(dto.limDescarga());
        
        repository.save(dispositivoObtido);
        publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.STORAGE));
        
        return toResponse(dispositivoObtido);
    }
    
    public DispStorageEstadoResponseDTO alterarEstado(String id, DispStorageEstadoRequestDTO dto)
    {
        DisStorage dispositivoObtido = repository.findById(id)
        .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de Storage não encontrado: " + id));
        
        dispositivoObtido.setEstado(dto.estado());
        
        repository.save(dispositivoObtido);
        publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.STORAGE));
        
        return new DispStorageEstadoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(), dispositivoObtido.getEstado());
    }
    
    public DisStorageResponseDTO getById(String id)
    {
        DisStorage disById = repository.findById(id)
        .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de Storage não encontrado: " + id));
        
        return toResponse(disById);
    }
    
    public List<DisStorageResponseDTO> getAllDevices()
    {
        return repository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }
    
    private DisStorageResponseDTO toResponse(DisStorage d) {
        return new DisStorageResponseDTO(d.getId(), d.getNodeId(),d.getNome(), d.getCapMax(),
                d.getEnergArmazenada(), d.getReservMin(), d.getLimCarga(), d.getLimDescarga(), d.getEstado());
    }
    
    private List<DisStorage> baterasAtivas() {
        return repository.findAll().stream()
                .filter(d -> d.getEstado() == EstadoStorage.ACTIVO)
                .toList();
    }
    
    public BigDecimal calcularEnergyDispById(String id)
    {
         DisStorage storageDev = repository.findById(id)
        .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de Storage não encontrado: " + id));
        

        if (storageDev.getEstado() != EstadoStorage.ACTIVO) return BigDecimal.ZERO;
        
        return storageDev.getEnergArmazenada().subtract(storageDev.getReservMin()).max(BigDecimal.ZERO);
    }
    
    public BigDecimal calcularAllEnergyDisp()
    {
        BigDecimal energiaDisponivel = BigDecimal.ZERO;
        
        for (DisStorage device : baterasAtivas()) 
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
        DisStorage storageDev = repository.findById(id)
        .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de Storage não encontrado: " + id));
        
        
        if (storageDev.getEstado() != EstadoStorage.ACTIVO) return BigDecimal.ZERO;
        
        return storageDev.getCapMax().subtract(storageDev.getEnergArmazenada()).max(BigDecimal.ZERO);
    }
    
    public BigDecimal calcularAllEspaceDisp()
    {
        BigDecimal espacoDisponivel = BigDecimal.ZERO;
        
        for (DisStorage device : baterasAtivas()) 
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
        BigDecimal potenciaMaxCarga = BigDecimal.ZERO;
        for (DisStorage d : baterasAtivas()) potenciaMaxCarga = potenciaMaxCarga.add(d.getLimCarga());
        return potenciaMaxCarga;
    }
    
    public BigDecimal calcularPotenciaMaxDescarga()
    {
        BigDecimal potenciaMaxDescarga = BigDecimal.ZERO;
        for (DisStorage d : baterasAtivas()) potenciaMaxDescarga = potenciaMaxDescarga.add(d.getLimDescarga());
        return potenciaMaxDescarga;
    }
    
    public synchronized BigDecimal carregar(BigDecimal kwh) {
        BigDecimal intervalo = appProp.getIntervaloHoras();
        BigDecimal restante = kwh;
        BigDecimal totalCarregado = BigDecimal.ZERO;

        for (DisStorage bateria : baterasAtivas()) {
            if (restante.signum() <= 0) break;

            BigDecimal espaco = bateria.getCapMax().subtract(bateria.getEnergArmazenada());
            BigDecimal limCargaKwh = bateria.getLimCarga().multiply(intervalo);
            BigDecimal cargaPossivel = espaco.min(restante).min(limCargaKwh);

            if (cargaPossivel.signum() > 0) {
                bateria.setEnergArmazenada(bateria.getEnergArmazenada().add(cargaPossivel));
                repository.save(bateria);
                restante = restante.subtract(cargaPossivel);
                totalCarregado = totalCarregado.add(cargaPossivel);

                log.info("Bateria carregada: {} kWh | nova energia: {} kWh", cargaPossivel, bateria.getEnergArmazenada());
            }
        }

        if (totalCarregado.signum() > 0) publicarStorageAtualizado();
        return totalCarregado;
    }
    
    public synchronized BigDecimal descarregar(BigDecimal kwh) {
        BigDecimal intervalo = appProp.getIntervaloHoras();
        BigDecimal restante = kwh;
        BigDecimal totalDescarregado = BigDecimal.ZERO;

        for (DisStorage bateria : baterasAtivas()) {
            if (restante.signum() <= 0) break;

            BigDecimal disponivel = bateria.getEnergArmazenada().subtract(bateria.getReservMin()).max(BigDecimal.ZERO);
            BigDecimal limDescargaKwh = bateria.getLimDescarga().multiply(intervalo);
            BigDecimal descargaPossivel = disponivel.min(restante).min(limDescargaKwh);

            if (descargaPossivel.signum() > 0) {
                bateria.setEnergArmazenada(bateria.getEnergArmazenada().subtract(descargaPossivel));
                repository.save(bateria);
                restante = restante.subtract(descargaPossivel);
                totalDescarregado = totalDescarregado.add(descargaPossivel);

                log.info("Bateria descarregada: {} kWh | nova energia: {} kWh", descargaPossivel, bateria.getEnergArmazenada());
            }
        }

        if (totalDescarregado.signum() > 0) publicarStorageAtualizado();
        return totalDescarregado;
    }
    
    private void publicarStorageAtualizado() {
        // Estado completo: BalancoService publica STORAGE_UPDATED + SURPLUS/DEFICIT/EQUILIBRIUM
        publisher.publishEvent(new DispositivoAlteradoEvent(
            appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.STORAGE));
    }
}