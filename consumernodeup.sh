#!/bin/bash

# 1) Descobre a última porta Java em uso (ordenação numérica)
ultimaporta=$(sudo ss -nlpt | grep java | awk '{print $4}' | cut -d: -f2 | sort -n | tail -n1)

# 2) Se não houver portas Java, começa em 8081
if [ -z "$ultimaporta" ]; then
    novaporta=8082
else
    novaporta=$((ultimaporta + 1))
fi

# 3) Gera o nodeId
numeronode=$(((novaporta - 8080)-1))
nodename=$(printf "NODE-%03d" "$numeronode")

# 4) Arranca o nó
echo "Iniciando $nodename na porta localhost:$novaporta"
sleep 0.5

SERVER_PORT=$novaporta NODE_ID=$nodename java -jar consumernode/target/*.jar