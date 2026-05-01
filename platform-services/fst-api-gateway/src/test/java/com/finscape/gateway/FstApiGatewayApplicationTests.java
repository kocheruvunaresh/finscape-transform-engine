package com.finscape.gateway;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FstApiGatewayApplicationTests {

    @Test
    void applicationMainClassIsAccessible() throws Exception {
        Class<?> clazz = Class.forName("com.finscape.gateway.FstApiGatewayApplication");
        assertNotNull(clazz);
    }

    @Test
    void smokeAssertionPasses() {
        assertTrue(true, "Smoke test baseline");
    }
}
