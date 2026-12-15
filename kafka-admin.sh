#!/usr/bin/env bash
set -euo pipefail

BIN=/opt/kafka/bin; BS=localhost:9092; CFG=/tmp/admin.properties
K="docker exec kafka"
ACL="$K $BIN/kafka-acls.sh --bootstrap-server $BS --command-config $CFG"
TOPICS="$K $BIN/kafka-topics.sh --bootstrap-server $BS --command-config $CFG"
CONFIGS="$K $BIN/kafka-configs.sh --bootstrap-server $BS --command-config $CFG"

CRED_DIR="./credenciais"      # uma password por nó: credenciais/NODE-007.txt
EXIT_JA_EXISTE=10             # o tópico do nó já existe -> nada foi criado

$K bash -c "cat > $CFG <<'EOF'
security.protocol=SASL_PLAINTEXT
sasl.mechanism=PLAIN
sasl.jaas.config=org.apache.kafka.common.security.plain.PlainLoginModule required username=\"admin\" password=\"admin-secret\";
EOF"

case "${1:-}" in

  base)
    $TOPICS --create --if-not-exists --topic energia.events --partitions 3 --replication-factor 1

    $ACL --add --allow-principal User:coordinator --operation Read --operation Write --operation Describe --topic energia.events
    $ACL --add --allow-principal User:coordinator --operation Write --operation Describe --topic energia.node. --resource-pattern-type prefixed
    $ACL --add --allow-principal User:coordinator --operation Read --group coordinator

    $ACL --add --allow-principal User:central --operation Read --operation Write --operation Describe --topic energia.events
    $ACL --add --allow-principal User:central --operation Read --group reserve-central
    echo "Base pronta."
    ;;

  node)
    N="${2:?uso: ./kafka-admin.sh node NODE-007}"
    T="energia.node.$N.commands"

    # O tópico do nó é a prova de que o nó existe
    TOPICOS_EXISTENTES="$($TOPICS --list)"
    if grep -qx "$T" <<<"$TOPICOS_EXISTENTES"; then
        echo "O nó $N já existe (tópico $T)."
        exit "$EXIT_JA_EXISTE"
    fi

    PASS="$(openssl rand -hex 12)"

    # Utilizador SCRAM
    $CONFIGS --alter --add-config "SCRAM-SHA-256=[password=$PASS]" \
      --entity-type users --entity-name "$N"

    # Guarda a password antes de criar o tópico: se algo falhar a meio,
    # como o tópico ainda não existe, basta correr de novo.
    mkdir -p "$CRED_DIR"
    echo "$PASS" > "$CRED_DIR/$N.txt"

    # ACLs
    $ACL --add --allow-principal "User:$N" --operation Write --operation Describe --topic energia.events
    $ACL --add --allow-principal "User:$N" --operation Read --operation Describe --topic "$T"
    $ACL --add --allow-principal "User:$N" --operation Read --group "consumer-node-$N-commands"

    # Tópico por último: marca o nó como criado
    $TOPICS --create --if-not-exists --topic "$T" --partitions 1 --replication-factor 1

    echo "Nó $N criado. Password guardada em $CRED_DIR/$N.txt"
    ;;

  remove)
    N="${2:?uso: ./kafka-admin.sh remove NODE-007}"
    T="energia.node.$N.commands"
    $ACL --remove --force --allow-principal "User:$N" --topic energia.events
    $ACL --remove --force --allow-principal "User:$N" --topic "$T"
    $ACL --remove --force --allow-principal "User:$N" --group "consumer-node-$N-commands"
    $TOPICS --delete --if-exists --topic "$T"
    $CONFIGS --alter --delete-config 'SCRAM-SHA-256' --entity-type users --entity-name "$N"
    rm -f "$CRED_DIR/$N.txt"
    echo "Nó $N removido (tópico, ACLs, credenciais)."
    ;;

  *) echo "uso: $0 base | node <ID> | remove <ID>"; exit 1 ;;
esac