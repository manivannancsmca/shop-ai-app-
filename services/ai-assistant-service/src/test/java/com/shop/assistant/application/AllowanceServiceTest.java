package com.shop.assistant.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A customer has 1000 tokens each day here. */
class AllowanceServiceTest {

    private static final Customer CUSTOMER = new Customer("customer-1", "token");
    private static final Customer GUEST = Customer.guest("10.0.0.1");
    private static final Customer OTHER_GUEST = Customer.guest("10.0.0.2");

    private final Map<String, Long> saved = new HashMap<>(); // instead of Redis
    private final SettingsService settings = mock(SettingsService.class);
    private final AllowanceService service = new AllowanceService(createRedis(), settings);

    @BeforeEach
    void setLimit() {
        when(settings.get()).thenReturn(new AssistantSettings(true, true, true, true, 1000));
    }

    @Test
    void aCustomerCanUseAllTokens() {
        service.addUsedTokens(CUSTOMER, 999);
        assertDoesNotThrow(() -> service.check(CUSTOMER));
        assertEquals(99, service.getUsedPercent(CUSTOMER));

        service.addUsedTokens(CUSTOMER, 1);
        assertEquals("ALLOWANCE_USED", getProblem(CUSTOMER));
    }

    @Test
    void aGuestHasAFifthOfIt() {
        service.addUsedTokens(GUEST, 100);
        assertDoesNotThrow(() -> service.check(GUEST));
        assertEquals(50, service.getUsedPercent(GUEST));

        service.addUsedTokens(GUEST, 100);
        assertEquals("GUEST_ALLOWANCE_USED", getProblem(GUEST));
        assertDoesNotThrow(() -> service.check(OTHER_GUEST));
        assertDoesNotThrow(() -> service.check(CUSTOMER));
    }

    @Test
    void allGuestsTogetherHaveALimitToo() {
        for (int i = 0; i < 100; i++) { // somebody with many addresses
            service.addUsedTokens(Customer.guest("10.0.1." + i), 100);
        }

        assertEquals("GUEST_ALLOWANCE_USED", getProblem(GUEST));
        assertEquals(100, service.getUsedPercent(GUEST));
        assertDoesNotThrow(() -> service.check(CUSTOMER));
    }

    private String getProblem(Customer customer) {
        return assertThrows(LimitReachedException.class, () -> service.check(customer)).getCode();
    }

    @SuppressWarnings("unchecked")
    private StringRedisTemplate createRedis() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.increment(anyString(), anyLong())).thenAnswer(call ->
                saved.merge(call.getArgument(0), call.<Long>getArgument(1), Long::sum));
        when(values.get(anyString())).thenAnswer(call -> {
            Long tokens = saved.get(call.<String>getArgument(0));
            return tokens == null ? null : tokens.toString();
        });
        return redis;
    }
}
