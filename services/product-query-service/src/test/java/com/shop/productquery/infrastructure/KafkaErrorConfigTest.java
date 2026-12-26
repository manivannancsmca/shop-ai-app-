package com.shop.productquery.infrastructure;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.listener.ListenerExecutionFailedException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KafkaErrorConfigTest {

    @Test
    void waitsOnlyWhenElasticsearchIsDown() {
        Exception down = new DataAccessResourceFailureException("Connection refused");
        Exception badMessage = new DataIntegrityViolationException("Wrong value");

        assertTrue(KafkaErrorConfig.isElasticsearchDown(new ListenerExecutionFailedException("failed", down)));
        assertFalse(KafkaErrorConfig.isElasticsearchDown(new ListenerExecutionFailedException("failed", badMessage)));
    }
}
