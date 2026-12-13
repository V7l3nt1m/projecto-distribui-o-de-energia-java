#!/usr/bin/env bash
set -euo pipefail

BIN=/opt/kafka/bin; BS=localhost:9092; CFG=/tmp/admin.properties
K="docker exec kafka"
ACL="$K $BIN/kafka-acls.sh --bootstrap-server $BS --command-config $CFG --add"
TOPIC="$K $BIN/kafka-topics.sh --bootstrap-server $BS --command-config $CFG --create --if-not-exists"

$K bash -c "cat > $CFG <<'EOF'
security.protocol=SASL_PLAINTEXT
sasl.mechanism=PLAIN
sasl.jaas.config=org.apache.kafka.common.security.plain.PlainLoginModule required username=\"admin\" password=\"admin-secret\";
EOF"

case "${1:-}" in

  base)   # corre UMA vez
    $TOPIC --topic energia.events --partitions 3 --replication-factor 1

    $ACL --allow-principal User:coordinator --operation Read --operation Write --operation Describe --topic energia.events
    $ACL --allow-principal User:coordinator --operation Write --operation Describe --topic energia.node. --resource-pattern-type prefixed
    $ACL --allow-principal User:coordinator --operation Read --group coordinator

    $ACL --allow-principal User:central --operation Read --operation Write --operation Describe --topic energia.events
    $ACL --allow-principal User:central --operation Read --group reserve-central
    echo "Base pronta."
    ;;

  node)   # corre por cada node novo: ./kafka-admin.sh node NODE-007
    N="${2:?uso: ./kafka-admin.sh node NODE-007}"
    PASS="$(openssl rand -hex 12)"
    T="energia.node.$N.commands"

    $K $BIN/kafka-configs.sh --bootstrap-server $BS --command-config $CFG --alter \
      --add-config "SCRAM-SHA-256=[password=$PASS]" --entity-type users --entity-name "$N"
    $TOPIC --topic "$T" --partitions 1 --replication-factor 1
    $ACL --allow-principal "User:$N" --operation Write --operation Describe --topic energia.events
    $ACL --allow-principal "User:$N" --operation Read  --operation Describe --topic "$T"
    $ACL --allow-principal "User:$N" --operation Read  --group "consumer-node-$N-commands"

    echo
    echo "Node $N criado. Arranca-o com:"
    echo "  NODE_ID=$N SERVER_PORT=<porta> KAFKA_PASSWORD=$PASS ./mvnw spring-boot:run"
    ;;

  remove) # ./kafka-admin.sh remove NODE-007
    N="${2:?uso: ./kafka-admin.sh remove NODE-007}"
    $K $BIN/kafka-configs.sh --bootstrap-server $BS --command-config $CFG --alter \
      --delete-config 'SCRAM-SHA-256' --entity-type users --entity-name "$N"
    echo "Credenciais de $N removidas."
    ;;

  *) echo "uso: $0 base | node <ID> | remove <ID>"; exit 1 ;;
esac