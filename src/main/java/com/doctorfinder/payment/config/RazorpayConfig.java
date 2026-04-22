package com.doctorfinder.payment.config;

/**
 * RazorpayConfig is intentionally empty.
 *
 * RazorpayClient is instantiated directly inside RazorpayGateway via its constructor
 * (injecting key-id and key-secret via @Value). This avoids a duplicate bean conflict
 * and keeps Razorpay wiring self-contained within the gateway implementation.
 *
 * If you need to add global Razorpay settings in the future (e.g. timeouts, proxies),
 * add them here and inject this config into RazorpayGateway.
 */
public class RazorpayConfig {
    // Intentionally empty — see class Javadoc above
}

