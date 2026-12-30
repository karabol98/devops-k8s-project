package com.example.stats;

import java.util.Map;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatsController {

    private final StringRedisTemplate redis;

    public StatsController(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @GetMapping("/api/stats")
    public Map<String, Long> stats() {
        String hits = redis.opsForValue().get("hits");
        long visits = (hits == null) ? 0 : Long.parseLong(hits);
        return Map.of("visits", visits);
    }
}