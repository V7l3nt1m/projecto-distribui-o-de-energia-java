/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import ao.ucan.consumernode.model.DisStorage;
import java.util.List;

/**
 *
 * @author pradopc
 */
public interface DisStorageRepository extends MongoRepository<DisStorage, String>
{
    List<DisStorage> findByNodeId(String nodeId);
}
