/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.reservecentral.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import ao.ucan.reservecentral.model.ProdReservCentral;

/**
 *
 * @author pradopc
 */
public interface ProdReservCentralRepository extends MongoRepository<ProdReservCentral, String>
{
    
}
