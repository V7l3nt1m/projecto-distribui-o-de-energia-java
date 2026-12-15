#!/usr/bin/env bash
set -euo pipefail

usar() {
    cat <<EOF
Uso: $0 [--node-id ID] [--nome "Nome do nó"] [--porta N] [--password SENHA] [--intervalo-horas H]

  --node-id ID         (opcional) Ex.: NODE-007. Por omissão deriva da porta.
  --nome TEXTO         (opcional) Nome legível do nó.
  --porta N            (opcional) Porta HTTP. Por omissão, a maior porta Java + 1.
  --password S         (opcional) Password de um nó já existente. Se omitida, usa
                       credenciais/<ID>.txt; se não servir, é pedida. Ignorada em nó novo.
  --intervalo-horas H  (opcional) Duração do intervalo de simulação em horas (ex.: 1, 0.5, 0.25).
                       Por omissão usa o valor da propriedade (1). Deve ser > 0 e igual ao do
                       coordinator e da central.
  -h, --help           Mostra esta ajuda.

Nó novo:     a password é gerada e guardada em credenciais/<ID>.txt
Nó existente: usa --password, senão o ficheiro credenciais/<ID>.txt, senão pede.
EOF
}

SCRIPT_KAFKA_ADMIN="./kafka-admin.sh"
JAR_CONSUMER_NODE="consumernode/target/consumernode-0.0.1-SNAPSHOT.jar"
PORTA_BASE_SERVICOS=8080
CRED_DIR="./credenciais"
EXIT_JA_EXISTE=10             # deve coincidir com kafka-admin.sh
MAX_TENTATIVAS=3

# Testa se id/password autenticam no Kafka. Usa --list, que não exige nenhuma
# ACL (só mostra os tópicos que o nó pode ver), logo só falha por autenticação
# ou ligação. Em caso de falha, guarda a causa em ERRO_KAFKA.
ERRO_KAFKA=""
credenciais_validas() {
    local id="$1" pass="$2" cfg="/tmp/check-$1.properties" saida rc=0
    docker exec kafka bash -c "cat > $cfg <<EOF
security.protocol=SASL_PLAINTEXT
sasl.mechanism=SCRAM-SHA-256
sasl.jaas.config=org.apache.kafka.common.security.scram.ScramLoginModule required username=\"$id\" password=\"$pass\";
EOF" >/dev/null 2>&1
    saida=$(docker exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 \
        --command-config "$cfg" --list 2>&1) || rc=1
    docker exec kafka rm -f "$cfg" >/dev/null 2>&1 || true
    if [ "$rc" -ne 0 ]; then
        ERRO_KAFKA="$(grep -m1 -E 'Exception|rror|denied' <<<"$saida" || true)"
        [ -n "$ERRO_KAFKA" ] || ERRO_KAFKA="$(tail -n1 <<<"$saida")"
    fi
    return "$rc"
}

# ─── Parâmetros ───
ARG_NODE_ID=""; ARG_NOME=""; ARG_PORTA=""; ARG_PASSWORD=""; ARG_INTERVALO=""
while [ $# -gt 0 ]; do
    case "$1" in
        --node-id)   ARG_NODE_ID="${2:-}";    shift 2 ;;
        --node-id=*) ARG_NODE_ID="${1#*=}";   shift ;;
        --nome)      ARG_NOME="${2:-}";       shift 2 ;;
        --nome=*)    ARG_NOME="${1#*=}";      shift ;;
        --porta)     ARG_PORTA="${2:-}";      shift 2 ;;
        --porta=*)   ARG_PORTA="${1#*=}";     shift ;;
        --password)   ARG_PASSWORD="${2:-}";  shift 2 ;;
        --password=*) ARG_PASSWORD="${1#*=}"; shift ;;
        --intervalo-horas)   ARG_INTERVALO="${2:-}";  shift 2 ;;
        --intervalo-horas=*) ARG_INTERVALO="${1#*=}"; shift ;;
        -h|--help)   usar; exit 0 ;;
        *) echo "ERRO: parâmetro desconhecido: $1"; usar; exit 1 ;;
    esac
done

# ─── Intervalo (horas) ───
if [ -n "$ARG_INTERVALO" ]; then
    if ! [[ "$ARG_INTERVALO" =~ ^[0-9]+([.][0-9]+)?$ ]] \
       || ! awk -v v="$ARG_INTERVALO" 'BEGIN{exit !(v > 0)}'; then
        echo "ERRO: --intervalo-horas deve ser um número maior que 0, com ponto decimal (ex.: 0.5). Recebido: '$ARG_INTERVALO'"
        exit 1
    fi
fi

# ─── Porta ───
if [ -n "$ARG_PORTA" ]; then
    PORTA="$ARG_PORTA"
    if sudo ss -nlpt | awk '{print $4}' | grep -qE ":${PORTA}\$"; then
        echo "ERRO: a porta $PORTA já está em uso."; exit 1
    fi
else
    ULTIMA=$(sudo ss -nlpt | grep java | awk '{print $4}' | cut -d: -f2 | sort -n | tail -n1 || true)
    PORTA=$(( ${ULTIMA:-$PORTA_BASE_SERVICOS} + 1 ))
fi

# ─── ID e nome ───
ID="${ARG_NODE_ID:-$(printf "NODE-%03d" $((PORTA - PORTA_BASE_SERVICOS - 1)))}"
NOME="${ARG_NOME:-$ID}"

echo "=== Nó: $ID | Nome: $NOME | Porta: $PORTA | Intervalo: ${ARG_INTERVALO:-por omissão}h ==="

# ─── Cria o nó (ou descobre que já existe) ───
set +e
"$SCRIPT_KAFKA_ADMIN" node "$ID"
RC=$?
set -e

case "$RC" in
    0)
        SENHA="$(cat "$CRED_DIR/$ID.txt")"
        echo "Nó novo. Password guardada em $CRED_DIR/$ID.txt"
        [ -n "$ARG_PASSWORD" ] && echo "AVISO: --password ignorada (nó novo, password gerada)."
        ;;
    "$EXIT_JA_EXISTE")
        SENHA=""
        if [ -n "$ARG_PASSWORD" ]; then
            # 1) password passada por parâmetro
            SENHA="$ARG_PASSWORD"
            credenciais_validas "$ID" "$SENHA" || { echo "ERRO: não autenticou ($ERRO_KAFKA)."; exit 1; }
        elif [ -f "$CRED_DIR/$ID.txt" ]; then
            # 2) password guardada na criação do nó
            SENHA="$(cat "$CRED_DIR/$ID.txt")"
            if credenciais_validas "$ID" "$SENHA"; then
                echo "Password lida de $CRED_DIR/$ID.txt"
            else
                echo "A password em $CRED_DIR/$ID.txt não autentica no Kafka."
                echo "  Motivo: $ERRO_KAFKA"
                SENHA=""
            fi
        fi
        if [ -z "$SENHA" ]; then
            # 3) pede ao utilizador
            for ((i = 1; i <= MAX_TENTATIVAS; i++)); do
                read -r -s -p "Password de $ID (tentativa $i/$MAX_TENTATIVAS): " SENHA
                echo
                credenciais_validas "$ID" "$SENHA" && break
                echo "Falhou: $ERRO_KAFKA"
                [ "$i" -eq "$MAX_TENTATIVAS" ] && { echo "Tentativas esgotadas."; exit 1; }
            done
        fi
        ;;
    *)
        echo "ERRO: kafka-admin.sh falhou (código $RC)."; exit 1
        ;;
esac

# ─── Intervalo: só exporta se foi passado; senão vale o ambiente ou o 1 por omissão ───
if [ -n "$ARG_INTERVALO" ]; then
    export INTERVALO_HORAS="$ARG_INTERVALO"
fi

# ─── Arranca o Java ───
echo "A arrancar o Consumer Node..."
NODE_ID="$ID" \
NOME_NODE="$NOME" \
SERVER_PORT="$PORTA" \
KAFKA_USER="$ID" \
KAFKA_PASSWORD="$SENHA" \
java -jar "$JAR_CONSUMER_NODE"