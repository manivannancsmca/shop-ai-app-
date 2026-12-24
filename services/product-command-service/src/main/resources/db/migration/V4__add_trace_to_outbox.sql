-- Which request made this event? Debezium copies it into the Kafka header "traceparent",
-- so the monitoring can show one path through all services. NULL if the monitoring is off.
ALTER TABLE outbox_event
    ADD COLUMN trace_parent VARCHAR(55) NULL;
