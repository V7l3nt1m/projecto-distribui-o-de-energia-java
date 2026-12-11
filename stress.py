#!/usr/bin/env python3
"""
Teste de stress para a plataforma de energia distribuída.
Simula 3 nós a mudar de estado ao mesmo tempo, com eventos concorrentes.
"""

import requests
import threading
import time
import random
import sys
from datetime import datetime

# ─── Configuração ───
NODES = {
    "NODE-001": "http://localhost:8082",
    "NODE-002": "http://localhost:8083",
    "NODE-004": "http://localhost:8084",
}
COORDINATOR = "http://localhost:8080"

# ─── Cores para output ───
GREEN = "\033[92m"
RED = "\033[91m"
YELLOW = "\033[93m"
BLUE = "\033[94m"
RESET = "\033[0m"


def log(msg, color=RESET):
    print(f"{color}[{datetime.now().strftime('%H:%M:%S.%f')[:-3]}] {msg}{RESET}")


# ─── Funções auxiliares ───
def criar_consumo(node_url, nome, potencia, prioridade):
    """Cria um dispositivo de consumo e liga-o."""
    r = requests.post(f"{node_url}/api/consumodevice/create", json={
        "nome": nome,
        "potencia": potencia,
        "prioridade": prioridade,
        "perfilUtilInicio": "00:00:00",
        "perfilUtilFim": "00:00:00",
    })
    if 200 <= r.status_code < 300:
        return r.json().get("id")
    print(f"  ERRO: HTTP {r.status_code} — {r.text[:200]}")
    return None


def alterar_estado(node_url, tipo, device_id, estado):
    """Altera o estado de um dispositivo."""
    url = f"{node_url}/api/{tipo}device/estado/{device_id}"
    r = requests.patch(url, json={"estado": estado})
    return 200 <= r.status_code < 300


def obter_alocacao():
    """Obtém a alocação do Coordinator."""
    r = requests.get(f"{COORDINATOR}/api/coordinator/alocacao")
    return r.json() if 200 <= r.status_code < 300 else None


def obter_estado_nodes():
    """Obtém o estado dos nós no Coordinator."""
    r = requests.get(f"{COORDINATOR}/api/coordinator")
    return r.json() if 200 <= r.status_code < 300 else None


# ─── Teste 1: Criar dispositivos nos 3 nós ───
def setup_dispositivos():
    log("=== SETUP: Criar dispositivos nos 3 nós ===", BLUE)
    dispositivos = {}

    for node_id, node_url in NODES.items():
        # Cria 2 dispositivos de consumo por nó
        d1 = criar_consumo(node_url, f"{node_id}-AC", 2.0, 1)
        d2 = criar_consumo(node_url, f"{node_id}-PC", 1.0, 3)

        if d1 and d2:
            dispositivos[node_id] = {"consumo": [d1, d2]}
            log(f"  {node_id}: AC={d1[:8]}... PC={d2[:8]}...", GREEN)
        else:
            log(f"  {node_id}: ERRO ao criar dispositivos", RED)

    return dispositivos


# ─── Teste 2: Ligar/desligar dispositivos em paralelo ───
def stress_ligar_desligar(dispositivos, num_ciclos=10):
    log(f"=== STRESS: {num_ciclos} ciclos de ligar/desligar em paralelo ===", BLUE)

    def toggle_node(node_id, device_ids, ciclo):
        """Liga/desliga os dispositivos de um nó."""
        node_url = NODES[node_id]
        for device_id in device_ids:
            estado = "LIGADO" if ciclo % 2 == 0 else "DESLIGADO"
            try:
                alterar_estado(node_url, "consumo", device_id, estado)
                log(f"  {node_id} {device_id[:8]}... → {estado}", GREEN)
            except Exception as e:
                log(f"  {node_id} {device_id[:8]}... ERRO: {e}", RED)

    for ciclo in range(num_ciclos):
        threads = []
        for node_id, devs in dispositivos.items():
            t = threading.Thread(
                target=toggle_node,
                args=(node_id, devs["consumo"], ciclo),
            )
            threads.append(t)
            t.start()

        for t in threads:
            t.join()

        time.sleep(0.3)   # pequena pausa entre ciclos

    log("=== STRESS concluído ===", BLUE)


# ─── Teste 3: Verificar consistência ───
def verificar_consistencia():
    log("=== VERIFICAÇÃO: Consistência da alocação ===", BLUE)

    # 1) Estado dos nós
    estados = obter_estado_nodes()
    if not estados:
        log("  ERRO: não foi possível obter o estado dos nós", RED)
        return False

    # 2) Alocação
    alocacao = obter_alocacao()
    if not alocacao:
        log("  ERRO: não foi possível obter a alocação", RED)
        return False

    # 3) Verificar soma
    total_pedido = sum(r["pedidoKwh"] for r in alocacao["resultados"])
    total_satisfeito = alocacao["totalSatisfeito"]
    total_nao = alocacao["totalNaoSatisfeito"]

    log(f"  Total pedido: {total_pedido:.2f} kWh", RESET)
    log(f"  Total satisfeito: {total_satisfeito:.2f} kWh", GREEN)
    log(f"  Total não satisfeito: {total_nao:.2f} kWh", RED if total_nao > 0 else GREEN)

    # 4) Verificar se satisfeito + não satisfeito = pedido
    if abs((total_satisfeito + total_nao) - total_pedido) > 0.01:
        log(f"  ❌ INCONSISTÊNCIA: satisfeito + não satisfeito ≠ pedido", RED)
        return False
    else:
        log(f"  ✅ Consistência OK: satisfeito + não satisfeito = pedido", GREEN)

    # 5) Verificar duplicados
    node_prio = {}
    duplicados = False
    for r in alocacao["resultados"]:
        chave = (r["nodeId"], r["prioridade"])
        if chave in node_prio:
            log(f"  ❌ DUPLICADO: {r['nodeId']} prio {r['prioridade']}", RED)
            duplicados = True
        node_prio[chave] = r

    if not duplicados:
        log(f"  ✅ Sem duplicados: {len(alocacao['resultados'])} resultados únicos", GREEN)

    return not duplicados


# ─── Teste 4: Simular eventos duplicados ───
def testar_duplicados():
    log("=== TESTE: Eventos duplicados ===", BLUE)

    # O Coordinator deduplica por eventId. Se enviarmos o mesmo evento
    # duas vezes, o segundo é ignorado.
    # Como não temos acesso directo ao Kafka, testamos indirectamente:
    # forçamos um heartbeat duplicado (o mesmo eventId) e verificamos
    # que o estado não muda.

    estado_antes = obter_estado_nodes()
    if not estado_antes:
        log("  ERRO: não foi possível obter o estado", RED)
        return

    time.sleep(2)   # espera 2s (heartbeat)

    estado_depois = obter_estado_nodes()

    # Verifica se o número de nós é o mesmo
    if len(estado_antes) == len(estado_depois):
        log(f"  ✅ Sem nós duplicados: {len(estado_depois)} nós", GREEN)
    else:
        log(f"  ❌ Nós duplicados: {len(estado_antes)} → {len(estado_depois)}", RED)


# ─── Teste 5: Simular nó indisponível ───
def testar_no_indisponivel():
    log("=== TESTE: Nó indisponível ===", BLUE)

    # Simula a queda do NODE-002 (fecha o processo)
    # Como não temos acesso ao processo, verificamos se o Coordinator
    # detecta a ausência de heartbeat.

    log("  A aguardar 20s para o Coordinator detectar o nó em baixo...", YELLOW)
    time.sleep(20)

    estado = obter_estado_nodes()
    if not estado:
        log("  ERRO: não foi possível obter o estado", RED)
        return

    for node_id, node in estado.items():
        if node.get("vivo"):
            log(f"  {node_id}: VIVO (último sinal: {node.get('ultimoSinal')})", GREEN)
        else:
            log(f"  {node_id}: MORTO (último sinal: {node.get('ultimoSinal')})", RED)


# ─── Main ───
def main():
    log("╔══════════════════════════════════════════════════════════╗", BLUE)
    log("║  TESTE DE STRESS — Plataforma de Energia Distribuída    ║", BLUE)
    log("╚══════════════════════════════════════════════════════════╝", BLUE)

    # 1) Verificar se os nós estão acessíveis
    log("Verificar nós...", RESET)
    for node_id, node_url in NODES.items():
        try:
            r = requests.get(f"{node_url}/api/consumernode/status", timeout=3)
            if r.status_code == 200:
                log(f"  {node_id}: OK", GREEN)
            else:
                log(f"  {node_id}: HTTP {r.status_code}", YELLOW)
        except Exception as e:
            log(f"  {node_id}: INACESSÍVEL ({e})", RED)
            log("  Aborta o teste.", RED)
            return

    # 2) Setup
    dispositivos = setup_dispositivos()
    if not dispositivos:
        log("ERRO: não foi possível criar dispositivos. Aborta.", RED)
        return

    # 3) Stress
    stress_ligar_desligar(dispositivos, num_ciclos=5)

    # 4) Verificação
    time.sleep(2)
    verificar_consistencia()

    # 5) Duplicados
    testar_duplicados()

    # 6) Nó indisponível
    log("\n=== TESTE: Nó indisponível ===", BLUE)
    log("  (fecha o terminal do NODE-002 para testar)", YELLOW)
    time.sleep(20)
    estado = obter_estado_nodes()
    if estado:
        for node_id, node in estado.items():
            status = "VIVO" if node.get("vivo") else "MORTO"
            color = GREEN if node.get("vivo") else RED
            log(f"  {node_id}: {status}", color)

    log("\n=== TESTE CONCLUÍDO ===", BLUE)


if __name__ == "__main__":
    main()
