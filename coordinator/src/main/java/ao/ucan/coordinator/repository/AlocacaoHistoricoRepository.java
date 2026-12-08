package ao.ucan.coordinator.repository;

import ao.ucan.coordinator.model.AlocacaoHistorico;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AlocacaoHistoricoRepository extends MongoRepository<AlocacaoHistorico, String> {
    List<AlocacaoHistorico> findTop50ByOrderByTimestampDesc();
}