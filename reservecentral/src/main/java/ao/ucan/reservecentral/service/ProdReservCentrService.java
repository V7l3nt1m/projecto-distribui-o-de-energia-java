package ao.ucan.reservecentral.service;

import ao.ucan.reservecentral.dto.EnergiaDispResponseDTO;
import ao.ucan.reservecentral.dto.ProdReservCentralRequestDTO;
import ao.ucan.reservecentral.dto.ProdReservCentralResponseDTO;
import ao.ucan.reservecentral.model.ProdReservCentral;
import ao.ucan.reservecentral.repository.ProdReservCentralRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 *
 * @author pradopc
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProdReservCentrService {

    private final ProdReservCentralRepository repository;

    
    public ProdReservCentralResponseDTO salvar(ProdReservCentralRequestDTO dto) {
        validar(dto);

        ProdReservCentral model = new ProdReservCentral();
        model.setCapProd(dto.capProd());
        model.setCapStorage(dto.capStorage());
        model.setProdAtual(dto.prodAtual());
        model.setEnergiaArmaz(dto.energiaArmaz());
        model.setReservaMin(dto.reservaMin());
        model.setLimitFornecimento(dto.limitFornecimento());

        ProdReservCentral salvo = repository.save(model);
        return toResponse(salvo);
    }
    
    public ProdReservCentralResponseDTO actualizarById(String id, ProdReservCentralRequestDTO dto) {
        Optional<ProdReservCentral> central = repository.findById(id);

        if (central.isEmpty()) return null;

        validar(dto);

        ProdReservCentral obtido = central.get();
        obtido.setCapProd(dto.capProd());
        obtido.setCapStorage(dto.capStorage());
        obtido.setProdAtual(dto.prodAtual());
        obtido.setEnergiaArmaz(dto.energiaArmaz());
        obtido.setReservaMin(dto.reservaMin());
        obtido.setLimitFornecimento(dto.limitFornecimento());

        repository.save(obtido);
        return toResponse(obtido);
    }

   
    public ProdReservCentralResponseDTO dadosCentral() 
    {
        ProdReservCentral dados = repository.findAll().getFirst();

        return toResponse(dados);
    }

    private void validar(ProdReservCentralRequestDTO dto) {
        if (dto.energiaArmaz().compareTo(dto.capStorage()) > 0) {
            throw new IllegalArgumentException(
                    "energiaArmaz (" + dto.energiaArmaz()
                    + ") não pode exceder capStorage (" + dto.capStorage()+ ")");
        }
        if (dto.energiaArmaz().compareTo(dto.reservaMin()) < 0) {
            throw new IllegalArgumentException(
                    "energiaArmaz (" + dto.energiaArmaz()
                    + ") não pode ser inferior à reservaMin (" + dto.reservaMin()+ ")");
        }
        if (dto.prodAtual().compareTo(dto.capProd()) > 0) {
            throw new IllegalArgumentException(
                    "prodAtual (" + dto.prodAtual()
                    + ") não pode exceder capProd (" + dto.capProd()+ ")");
        }
        if (dto.reservaMin().compareTo(dto.capStorage()) > 0) {
            throw new IllegalArgumentException(
                    "reservaMin (" + dto.reservaMin()
                    + ") não pode exceder capStorage (" + dto.capStorage()+ ")");
        }
    }

    public ProdReservCentralResponseDTO toResponse(ProdReservCentral e) {
        return new ProdReservCentralResponseDTO(
                e.getId(),
                e.getCapProd(),
                e.getCapStorage(),
                e.getProdAtual(),
                e.getEnergiaArmaz(),
                e.getReservaMin(),
                e.getLimitFornecimento()
        );
    }
    
    public EnergiaDispResponseDTO energiaDisponivel()
    {
        ProdReservCentral dados = repository.findAll().getFirst();
        
        BigDecimal energiaDisponivel = dados.getEnergiaArmaz().subtract(dados.getReservaMin()).max(BigDecimal.ZERO); //valor atual da bateria en cima da reserva
        energiaDisponivel = energiaDisponivel.add(dados.getProdAtual()); // SOMANdo com a producao atual
        energiaDisponivel = energiaDisponivel.min(dados.getLimitFornecimento()).max(BigDecimal.ZERO); //maximo que ela pode dar
        
        return new EnergiaDispResponseDTO(energiaDisponivel);
    }
    
    public void debitar(BigDecimal kwh) 
    {
        ProdReservCentral c = repository.findAll().getFirst();
        BigDecimal nova = c.getEnergiaArmaz().subtract(kwh).max(BigDecimal.ZERO);
        c.setEnergiaArmaz(nova);
        repository.save(c);
        log.info("Central debitou {} kWh. Energia restante: {} kWh", kwh, nova);
    }
}