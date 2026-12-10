/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.reservecentral.util;

import java.time.Duration;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** Cache de ids já processados, limitada por nº de entradas e por idade. */
public class DeduplicadorEventos {

    private final int maxEntradas;
    private final long ttlMs;
    private final LinkedHashMap<String, Long> vistos = new LinkedHashMap<>(); // ordem de inserção

    public DeduplicadorEventos(int maxEntradas, Duration ttl) {
        this.maxEntradas = maxEntradas;
        this.ttlMs = ttl.toMillis();
    }

    public synchronized boolean jaVisto(String id) {
        if (id == null) return false;
        expurgar();
        return vistos.containsKey(id);
    }

    public synchronized void marcar(String id) {
        if (id == null) return;
        expurgar();
        vistos.putIfAbsent(id, System.currentTimeMillis());
    }

    /** true na primeira vez que vê o id (marca e devolve). */
    public synchronized boolean primeiraVez(String id) {
        if (jaVisto(id)) return false;
        marcar(id);
        return true;
    }

    public synchronized int tamanho() { return vistos.size(); }

    private void expurgar() {
        long agora = System.currentTimeMillis();
        Iterator<Map.Entry<String, Long>> it = vistos.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Long> e = it.next();
            if (vistos.size() > maxEntradas || agora - e.getValue() > ttlMs) it.remove();
            else break; // o mais antigo ainda é válido, os seguintes também
        }
    }
}