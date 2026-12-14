#!/usr/bin/env bash
set -euo pipefail

# ─── Uso ───
usar() {
    cat <<EOF
Uso: $0 [--node-id ID] [--nome "Nome do nó"] [--porta N]

  --node-id ID    (opcional) Identificador do nó, ex.: NODE-007.
                  Se omitido, é gerado a partir da porta (NODE-001, NODE-002, ...).
  --nome TEXTO    (opcional) Nome legível do nó, ex.: "Escola", "Casa do João".
                  Se omitido, usa o próprio node-id.
  --porta N       (opcional) Porta HTTP do nó, ex.: 8090.
                  Se omitida, usa a última porta Java em uso + 1.
  -h, --help      Mostra esta ajuda.

Exemplos:
  $0
  $0 --nome "Escola"
  $0 --porta 8090
  $0 --node-id NODE-010 --nome "Centro de Saúde" --porta 8095
EOF
}

# ─── Configuração ───
SCRIPT_KAFKA_ADMIN="./kafka-admin.sh"
JAR_CONSUMER_NODE="consumernode/target/consumernode-0.0.1-SNAPSHOT.jar"
PORTA_BASE_SERVICOS=8080

# ─── Parâmetros opcionais ───
ARG_NODE_ID=""
ARG_NOME_NODE=""
ARG_PORTA=""

while [ $# -gt 0 ]; do
    case "$1" in
        --node-id)    ARG_NODE_ID="${2:-}";    shift 2 ;;
        --node-id=*)  ARG_NODE_ID="${1#*=}";   shift ;;
        --nome)       ARG_NOME_NODE="${2:-}";  shift 2 ;;
        --nome=*)     ARG_NOME_NODE="${1#*=}"; shift ;;
        --porta)      ARG_PORTA="${2:-}";      shift 2 ;;
        --porta=*)    ARG_PORTA="${1#*=}";     shift ;;
        -h|--help)    usar; exit 0 ;;
        *) echo "ERRO: parâmetro desconhecido: $1"; usar; exit 1 ;;
    esac
done

# O node-id entra em nomes de tópicos e utilizadores Kafka: só caracteres seguros
if [ -n "$ARG_NODE_ID" ] && ! [[ "$ARG_NODE_ID" =~ ^[A-Za-z0-9._-]+$ ]]; then
    echo "ERRO: --node-id inválido ('$ARG_NODE_ID'). Use apenas letras, números, '.', '_' e '-'."
    exit 1
fi

# A porta tem de ser um número entre 1 e 65535
if [ -n "$ARG_PORTA" ]; then
    if ! [[ "$ARG_PORTA" =~ ^[0-9]+$ ]] || [ "$ARG_PORTA" -lt 1 ] || [ "$ARG_PORTA" -gt 65535 ]; then
        echo "ERRO: --porta inválida ('$ARG_PORTA'). Use um número entre 1 e 65535."
        exit 1
    fi
fi

# ─── 1) Define a porta (do parâmetro ou última porta Java em uso + 1) ───
if [ -n "$ARG_PORTA" ]; then
    PORTA_NOVO_NO="$ARG_PORTA"

    # Avisa e aborta se a porta já estiver ocupada
    if sudo ss -nlpt | awk '{print $4}' | grep -qE ":${PORTA_NOVO_NO}\$"; then
        echo "ERRO: a porta $PORTA_NOVO_NO já está em uso."
        exit 1
    fi
else
    ULTIMA_PORTA_JAVA=$(sudo ss -nlpt | grep java | awk '{print $4}' | cut -d: -f2 | sort -n | tail -n1 || true)

    if [ -z "$ULTIMA_PORTA_JAVA" ]; then
        PORTA_NOVO_NO=$((PORTA_BASE_SERVICOS + 1))
    else
        PORTA_NOVO_NO=$((ULTIMA_PORTA_JAVA + 1))
    fi
fi

# ─── 2) Define o node-id (do parâmetro ou gerado pela porta) ───
if [ -n "$ARG_NODE_ID" ]; then
    ID_NOVO_NO="$ARG_NODE_ID"
else
    NUMERO_SEQUENCIAL=$((PORTA_NOVO_NO - PORTA_BASE_SERVICOS - 1))
    ID_NOVO_NO=$(printf "NODE-%03d" "$NUMERO_SEQUENCIAL")
fi

# ─── 3) Define o nome legível (do parâmetro ou igual ao node-id) ───
NOME_NOVO_NO="${ARG_NOME_NODE:-$ID_NOVO_NO}"

echo "=========================================="
echo "  Novo nó"
echo "  Node ID: $ID_NOVO_NO"
echo "  Nome:    $NOME_NOVO_NO"
echo "  Porta:   $PORTA_NOVO_NO"
echo "=========================================="

# ─── 4) Cria o nó no Kafka (utilizador + tópico + ACLs) ───
echo "A criar o nó no Kafka..."
SAIDA_KAFKA_ADMIN=$("$SCRIPT_KAFKA_ADMIN" node "$ID_NOVO_NO" 2>&1)

# ─── 5) Extrai a password da saída do kafka-admin.sh ───
SENHA_KAFKA_NO=$(echo "$SAIDA_KAFKA_ADMIN" | grep -oP 'KAFKA_PASSWORD=\K[^ ]+' || true)

if [ -z "$SENHA_KAFKA_NO" ]; then
    echo "ERRO: não foi possível extrair a password do kafka-admin.sh"
    echo "Saída do kafka-admin.sh:"
    echo "$SAIDA_KAFKA_ADMIN"
    exit 1
fi

echo "Password gerada: $SENHA_KAFKA_NO"

# ─── 6) Arranca o Java ───
# Os nomes à esquerda são as variáveis de ambiente que o Spring lê (não mudar):
#   NODE_ID, NOME_NODE, SERVER_PORT, KAFKA_USER, KAFKA_PASSWORD
echo "A arrancar o Consumer Node..."

NODE_ID="$ID_NOVO_NO" \
NOME_NODE="$NOME_NOVO_NO" \
SERVER_PORT="$PORTA_NOVO_NO" \
KAFKA_USER="$ID_NOVO_NO" \
KAFKA_PASSWORD="$SENHA_KAFKA_NO" \
java -jar "$JAR_CONSUMER_NODE"