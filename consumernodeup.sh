#!/usr/bin/env bash
set -euo pipefail

# ─── Configuração ───
KAFKA_ADMIN="./kafka-admin.sh"
JAR="consumernode/target/consumernode-0.0.1-SNAPSHOT.jar"
PORTA_BASE=8080

# ─── 1) Descobre a última porta Java em uso ───
ultimaporta=$(sudo ss -nlpt | grep java | awk '{print $4}' | cut -d: -f2 | sort -n | tail -n1)

if [ -z "$ultimaporta" ]; then
    novaporta=$((PORTA_BASE + 1))
else
    novaporta=$((ultimaporta + 1))
fi

# ─── 2) Gera o nodeId ───
numeronode=$((novaporta - PORTA_BASE - 1))
nodename=$(printf "NODE-%03d" "$numeronode")

echo "=========================================="
echo "  Novo nó: $nodename"
echo "  Porta:   $novaporta"
echo "=========================================="

# ─── 3) Cria o nó no Kafka (utilizador + tópico + ACLs) ───
echo "A criar o nó no Kafka..."
SAIDA_KAFKA=$("$KAFKA_ADMIN" node "$nodename" 2>&1)

# ─── 4) Extrai a password da saída do kafka-admin.sh ───
KAFKA_PASSWORD=$(echo "$SAIDA_KAFKA" | grep -oP 'KAFKA_PASSWORD=\K[^ ]+' || true)

if [ -z "$KAFKA_PASSWORD" ]; then
    echo "ERRO: não foi possível extrair a password do kafka-admin.sh"
    echo "Saída do kafka-admin.sh:"
    echo "$SAIDA_KAFKA"
    exit 1
fi

echo "Password gerada: $KAFKA_PASSWORD"

# ─── 5) Arranca o Java ───
echo "A arrancar o Consumer Node..."
sleep 0.5

NODE_ID="$nodename" \
SERVER_PORT="$novaporta" \
KAFKA_USER="$nodename" \
KAFKA_PASSWORD="$KAFKA_PASSWORD" \
java -jar "$JAR"