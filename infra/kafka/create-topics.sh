#!/bin/bash
# Creates the Kafka topics. Add new topics here in later phases.
set -e

create_topic() {
  kafka-topics --bootstrap-server kafka:29092 --create --if-not-exists \
    --topic "$1" --partitions 3 --replication-factor 1 --config retention.ms="$2"
}

# -1 = keep forever, so we can rebuild Elasticsearch by reading the topic again
create_topic product.events.v1 -1

# Dead-letter topic: messages that could not be processed. Kept for 30 days.
create_topic product.events.v1-dlt 2592000000
