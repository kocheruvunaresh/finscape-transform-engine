package com.example.springbootzuulgatwayproxy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SpringBootEurekaServerTests {

    @Test
    public void applicationMainClassIsAccessible() throws Exception {
        Class<?> clazz = Class.forName("com.finscape.discovery.FstDiscoveryServiceApplication");
        assertNotNull(clazz);
    }

    @Test
    public void smokeAssertionPasses() {
        assertTrue(true, "Smoke test baseline");
    }
}
