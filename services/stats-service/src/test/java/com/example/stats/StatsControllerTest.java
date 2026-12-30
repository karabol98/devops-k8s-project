package com.example.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class StatsControllerTest {

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private final StatsController controller = new StatsController(redis);

    @Test
    void returnsVisitsFromRedis() {
        when(redis.opsForValue()).thenReturn(values);
        when(values.get("hits")).thenReturn("42");
        assertEquals(42L, controller.stats().get("visits"));
    }

    @Test
    void returnsZeroWhenNobodyVisitedYet() {
        when(redis.opsForValue()).thenReturn(values);
        when(values.get("hits")).thenReturn(null);
        assertEquals(0L, controller.stats().get("visits"));
    }
}