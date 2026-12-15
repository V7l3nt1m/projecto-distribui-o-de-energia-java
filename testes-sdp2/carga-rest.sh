#!/usr/bin/env bash
# Teste de CARGA e CONCORRÊNCIA na API REST de um Consumer Node.
#  Fase 1: leituras concorrentes (GET /balanco): latência p50/p95/p99, erros, débito.
#  Fase 2: escritas concorrentes (POST de M dispositivos) e verificação de consistência
#          (nenhum perdido, nenhum duplicado).
#  Fase 3: liga TODOS os dispositivos criados ao mesmo tempo (PATCH estado=LIGADO em paralelo)
#          e verifica que ficaram todos LIGADO; depois apaga-os em paralelo.
#
# Uso: ./carga-rest.sh [PORTA=8082] [PEDIDOS=2000] [CONCORRENCIA=20] [DISPOSITIVOS=100] [--sleep SEGUNDOS]
#   --sleep N  espera N segundos depois de ligar os dispositivos e antes de os apagar
#              (para ver o resultado no frontend). Por omissão: 0 (sem pausa).
#   Aceita também --sleep=N, e pode vir em qualquer posição.
set -euo pipefail

PAUSA=0; args=()
while [ $# -gt 0 ]; do
  case "$1" in
    --sleep)   [ $# -ge 2 ] || { echo "--sleep precisa de um valor (segundos)"; exit 2; }; PAUSA="$2"; shift 2 ;;
    --sleep=*) PAUSA="${1#--sleep=}"; shift ;;
    -h|--help) sed -n '2,12p' "$0"; exit 0 ;;
    *)         args+=("$1"); shift ;;
  esac
done
[[ "$PAUSA" =~ ^[0-9]+$ ]] || { echo "--sleep deve ser um inteiro >= 0 (recebido: $PAUSA)"; exit 2; }
PORTA="${args[0]:-8082}"; N="${args[1]:-2000}"; C="${args[2]:-20}"; M="${args[3]:-100}"
BASE="http://localhost:$PORTA"
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
falha=0

estatisticas() {   # $1 = ficheiro "codigo tempo_s"
  local f="$1" total ok
  total=$(wc -l < "$f"); ok=$(awk '$1 ~ /^2/' "$f" | wc -l)
  awk '{print $2*1000}' "$f" | sort -n | awk -v n="$total" -v ok="$ok" '
    { a[NR] = $1 }
    function p(q,  i) { i = int(n*q); if (i < n*q) i++; if (i < 1) i = 1; return a[i] }
    END { printf "   pedidos=%d  sucesso=%d  erros=%d | p50=%.0f ms  p95=%.0f ms  p99=%.0f ms  max=%.0f ms\n",
                 n, ok, n-ok, p(0.50), p(0.95), p(0.99), a[n] }'
}

echo "=== Fase 1: $N leituras de $BASE/api/consumernode/balanco com concorrência $C"
t0=$(date +%s.%N)
seq 1 "$N" | xargs -P "$C" -I@@ curl -s -o /dev/null -m 30 -w '%{http_code} %{time_total}\n' \
  "$BASE/api/consumernode/balanco" > "$tmp/leituras.txt"
t1=$(date +%s.%N)
estatisticas "$tmp/leituras.txt"
awk -v n="$N" -v a="$t0" -v b="$t1" 'BEGIN{printf "   débito: %.0f pedidos/s\n", n/(b-a)}'
erros=$(awk '$1 !~ /^2/' "$tmp/leituras.txt" | wc -l)
[ "$erros" -eq 0 ] || { echo "FALHOU  $erros leituras com erro"; falha=1; }

echo "=== Fase 2: $M criações concorrentes de dispositivos de consumo"
corpo='{"nome":"load-@@","potencia":0.1,"prioridade":3,"perfilUtilInicio":"00:00","perfilUtilFim":"23:59"}'
t0=$(date +%s.%N)
seq 1 "$M" | xargs -P "$C" -I@@ curl -s -o /dev/null -m 60 -w '%{http_code} %{time_total}\n' \
  -X POST "$BASE/api/consumodevice/create" -H 'Content-Type: application/json' -d "$corpo" > "$tmp/criar.txt"
t1=$(date +%s.%N)
estatisticas "$tmp/criar.txt"
awk -v n="$M" -v a="$t0" -v b="$t1" 'BEGIN{printf "   débito: %.1f criações/s\n", n/(b-a)}'

sleep 1
curl -s "$BASE/api/consumodevice" > "$tmp/lista.json"
guardados=$( (grep -o '"nome":"load-[0-9]*"' "$tmp/lista.json" || true) | wc -l)
unicos=$( (grep -o '"nome":"load-[0-9]*"' "$tmp/lista.json" || true) | sort -u | wc -l)
criados=$(awk '$1 ~ /^2/' "$tmp/criar.txt" | wc -l)
echo "   criados (HTTP 2xx)=$criados | guardados=$guardados | nomes distintos=$unicos"
[ "$guardados" -eq "$criados" ] && [ "$unicos" -eq "$criados" ] \
  || { echo "FALHOU  inconsistência: dispositivos perdidos ou duplicados"; falha=1; }

grep -oP '"id":"\K[^"]+(?=","nodeId":"[^"]*","nome":"load-)' "$tmp/lista.json" > "$tmp/ids.txt" || true
total_ids=$(wc -l < "$tmp/ids.txt")

echo "=== Fase 3: ligar $total_ids dispositivos ao mesmo tempo (PATCH estado=LIGADO, concorrência $C)"
echo "   balanço antes : $(curl -s "$BASE/api/consumernode/balanco" | head -c 300)"
t0=$(date +%s.%N)
xargs -a "$tmp/ids.txt" -P "$C" -I@@ curl -s -o /dev/null -m 60 -w '%{http_code} %{time_total}\n' \
  -X PATCH "$BASE/api/consumodevice/estado/@@" -H 'Content-Type: application/json' \
  -d '{"estado":"LIGADO"}' > "$tmp/ligar.txt"
t1=$(date +%s.%N)
estatisticas "$tmp/ligar.txt"
awk -v n="$total_ids" -v a="$t0" -v b="$t1" 'BEGIN{printf "   débito: %.1f alterações/s\n", n/(b-a)}'
erros=$(awk '$1 !~ /^2/' "$tmp/ligar.txt" | wc -l)
[ "$erros" -eq 0 ] || { echo "FALHOU  $erros alterações de estado com erro"; falha=1; }

sleep 1
curl -s "$BASE/api/consumodevice" > "$tmp/lista2.json"
ligados=$( (grep -oP '"nome":"load-[0-9]*"[^}]*?"estado":"LIGADO"' "$tmp/lista2.json" || true) | wc -l)
echo "   dispositivos de teste LIGADO=$ligados de $total_ids"
echo "   balanço depois: $(curl -s "$BASE/api/consumernode/balanco" | head -c 300)"
[ "$ligados" -eq "$total_ids" ] \
  || { echo "FALHOU  nem todos os dispositivos ficaram LIGADO"; falha=1; }

if [ "$PAUSA" -gt 0 ]; then
  echo ">> pausa de $PAUSA s: ver o resultado no frontend (dispositivos load-* LIGADO). A limpeza segue depois."
  for ((r=PAUSA; r>0; r--)); do printf "   a apagar em %ss \r" "$r"; sleep 1; done
  echo
fi

echo "=== Limpeza: a apagar os dispositivos de teste em paralelo"
xargs -a "$tmp/ids.txt" -P "$C" -I@@ curl -s -o /dev/null -m 30 -w '%{http_code}\n' \
  -X DELETE "$BASE/api/consumodevice/@@" > "$tmp/apagar.txt" || true
restam=$( (curl -s "$BASE/api/consumodevice" | grep -o '"nome":"load-[0-9]*"' || true) | wc -l)
echo "   restam $restam dispositivos de teste"
[ "$restam" -eq 0 ] || { echo "FALHOU  ficaram dispositivos por apagar"; falha=1; }

[ "$falha" -eq 0 ] && echo "OK  carga REST concluída sem erros" || echo "FALHOU  ver acima"
exit $falha