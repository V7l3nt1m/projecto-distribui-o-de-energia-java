#!/usr/bin/env bash
# Teste de CARGA no Kafka + coordinator.
# Injecta eventos ENERGY_EQUILIBRIUM de nós "fantasma" (GHOST-nnn), com duplicados,
# e mede o débito até o consumer group "coordinator" ficar sem lag.
#
# Uso: ./carga-kafka.sh [EVENTOS=20000] [NOS_FANTASMA=50] [PCT_DUPLICADOS=10]
# Requer: docker (contentor "kafka"), coordinator a correr em :8080. "jq" é opcional.
# Efeito: os nós fantasma ficam na memória do coordinator; reinicia o coordinator para os limpar.
set -euo pipefail

EVENTOS="${1:-20000}"; NOS="${2:-50}"; DUP="${3:-10}"
COORD="${COORD_URL:-http://localhost:8080}"
TOPICO="energia.events"; GRUPO="coordinator"
KB="docker exec kafka /opt/kafka/bin"
BS="--bootstrap-server localhost:9092"
CFG="/tmp/admin.properties"

docker exec kafka test -f "$CFG" || docker exec kafka bash -c "cat > $CFG <<'X'
security.protocol=SASL_PLAINTEXT
sasl.mechanism=PLAIN
sasl.jaas.config=org.apache.kafka.common.security.plain.PlainLoginModule required username=\"admin\" password=\"admin-secret\";
X"

lag() {
  $KB/kafka-consumer-groups.sh $BS --command-config "$CFG" --describe --group "$GRUPO" 2>/dev/null \
    | awk -v t="$TOPICO" '$2==t && $6 ~ /^[0-9]+$/ {s+=$6} END{print s+0}'
}

ficheiro="$(mktemp)"; trap 'rm -f "$ficheiro"' EXIT
agora="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
inc="$(date +%s)000-carga"        # cresce a cada execução (o coordinator ignora incarnations antigas)

awk -v n="$EVENTOS" -v nos="$NOS" -v dup="$DUP" -v ts="$agora" -v inc="$inc" -v run="$(date +%s)" 'BEGIN {
  srand(42)
  dados = "{\"producaoKwh\":1,\"consumoKwh\":1,\"qtdExcedentekwh\":0,\"qtdDeficitKwh\":0,\"deficitPorPrioridade\":{},\"energiaDisponivelBatKwh\":0,\"espacoDisponivelBatKwh\":0,\"potenciaMaxCarga\":0,\"potenciaMaxDescarga\":0,\"cargaNecessariaKwh\":0,\"descargaNecessariaKwh\":0}"
  for (i = 0; i < n; i++) {
    no = sprintf("GHOST-%03d", i % nos); v = int(i / nos) + 1
    l = sprintf("%s#{\"eventId\":\"carga-%s-%d\",\"correlationId\":null,\"tipo\":\"ENERGY_EQUILIBRIUM\",\"sourceNodeId\":\"%s\",\"timestamp\":\"%s\",\"dados\":%s,\"versao\":%d,\"incarnationId\":\"%s\"}", no, run, i, no, ts, dados, v, inc)
    print l
    if (rand() * 100 < dup) print l
  }
}' > "$ficheiro"

linhas=$(wc -l < "$ficheiro")
echo ">> $linhas mensagens geradas ($EVENTOS únicas, $NOS nós, ~$DUP% duplicadas)"
lag0=$(lag)
echo ">> lag inicial do grupo '$GRUPO': $lag0"

t0=$(date +%s.%N)
docker exec -i kafka /opt/kafka/bin/kafka-console-producer.sh $BS --producer.config "$CFG" \
  --topic "$TOPICO" --property parse.key=true --property key.separator='#' < "$ficheiro" > /dev/null
t1=$(date +%s.%N)
echo ">> enviadas em $(awk -v a="$t0" -v b="$t1" 'BEGIN{printf "%.1f", b-a}') s"

limite=$((SECONDS + 180)); drenado=0
while [ $SECONDS -lt $limite ]; do
  l=$(lag)
  if [ "$l" -le "$lag0" ]; then drenado=1; break; fi
  printf "   lag actual: %s\r" "$l"; sleep 1
done
t2=$(date +%s.%N)
echo

tempo=$(awk -v a="$t0" -v b="$t2" 'BEGIN{printf "%.2f", b-a}')
debito=$(awk -v n="$linhas" -v t="$tempo" 'BEGIN{printf "%.0f", n/t}')
falha=0
if [ "$drenado" -eq 1 ]; then
  echo "OK  coordinator consumiu tudo em ${tempo} s (~${debito} mensagens/s ponta a ponta)"
else
  echo "FALHOU  lag não esvaziou em 180 s"; falha=1
fi

sleep 2
registados=$( (curl -s "$COORD/api/coordinator" | grep -o '"nodeId":"GHOST-[0-9]*"' || true) | sort -u | wc -l)
if [ "$registados" -eq "$NOS" ]; then
  echo "OK  $registados/$NOS nós fantasma registados no coordinator"
else
  echo "FALHOU  só $registados/$NOS nós fantasma registados"; falha=1
fi

if command -v jq >/dev/null; then
  echo ">> a aguardar 25 s: sem heartbeats, o coordinator deve marcar todos como mortos..."
  sleep 25
  mortos=$(curl -s "$COORD/api/coordinator" | jq '[.[] | select(.nodeId|startswith("GHOST")) | select(.vivo==false)] | length')
  if [ "$mortos" -eq "$NOS" ]; then echo "OK  $mortos/$NOS nós fantasma detectados como indisponíveis"
  else echo "FALHOU  só $mortos/$NOS detectados como indisponíveis"; falha=1; fi
else
  echo "(instala 'jq' para verificar também a detecção em massa de nós mortos)"
fi

echo ">> grupo depois: lag=$(lag). Reinicia o coordinator para limpar os nós fantasma."
exit $falha
