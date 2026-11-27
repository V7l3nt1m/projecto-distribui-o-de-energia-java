/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.reservecentral.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 *
 * @author pradopc
 */
@RestController
@RequestMapping("/api/central")
public class StatusController 
{
    
    @GetMapping("/status")
    public String status()
    {
        return "Central na porta: 8089";
    }
}
