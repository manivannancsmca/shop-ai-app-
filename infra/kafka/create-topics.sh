#!/bin/bash
# Creates the Kafka topics. Add new topics here in later phases.
set -e

create_topic() {
  kafka-topics --bootstrap-server kafka:29092 --create --if-not-exists \
    --topic "$1" --partitions 3 --replication-factor 1 --config retention.ms="$2"
}

# -1 = keep forever, so we can rebuild Elasticsearch by reading the topic again
create_topic product.events.v1 -1

# Order, stock and payment events, kept for 30 days
create_topic order.events.v1 2592000000
create_topic inventory.events.v1 2592000000
create_topic payment.events.v1 2592000000

# A customer deleted the account
create_topic customer.events.v1 2592000000

# A product on a wishlist got cheaper
create_topic wishlist.events.v1 2592000000

# What the AI model did. ai-governance-service saves it in MySQL
create_topic ai.usage.v1 2592000000

# Dead-letter topics: messages that could not be processed. Kept for 30 days.
create_topic product.events.v1-dlt 2592000000
create_topic order.events.v1-dlt 2592000000
create_topic inventory.events.v1-dlt 2592000000
create_topic payment.events.v1-dlt 2592000000
create_topic ai.usage.v1-dlt 2592000000
create_topic customer.events.v1-dlt 2592000000
create_topic wishlist.events.v1-dlt 2592000000
