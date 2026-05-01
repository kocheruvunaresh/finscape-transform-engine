package com.finscape.jsontransformer.service;

import java.time.Duration;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.Refill;
import io.github.bucket4j.distributed.proxy.ProxyManager;

@Service
public class RateLimiter {

	@Autowired
	ProxyManager<String> proxyManager;

	public Bucket resolveBucket(String key, Integer requestAPICount) {
		Supplier<BucketConfiguration> configSupplier = getConfigSupplierForUser(key, requestAPICount);
		return proxyManager.builder().build(key, configSupplier);
	}

	private Supplier<BucketConfiguration> getConfigSupplierForUser(String key, Integer requestAPICount) {
		Refill refill = Refill.intervally(requestAPICount, Duration.ofMinutes(1));
		Bandwidth limit = Bandwidth.classic(requestAPICount, refill);
		return () -> (BucketConfiguration.builder().addLimit(limit).build());
	}

}
