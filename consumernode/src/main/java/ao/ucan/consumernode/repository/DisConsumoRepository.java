/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.repository;

import ao.ucan.consumernode.model.DisConsumo;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
/**
 *
 * @author pradopc
 */
public interface DisConsumoRepository extends MongoRepository<DisConsumo, String>
{
    List<DisConsumo> findByNodeId(String nodeId);
}
