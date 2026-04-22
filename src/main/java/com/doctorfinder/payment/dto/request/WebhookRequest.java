package com.doctorfinder.payment.dto.request;

import lombok.Data;

@Data
public class WebhookRequest {
    private String event;
    private WebhookPayload payload;

    @Data
    public static class WebhookPayload {
        private WebhookPaymentEntity payment;
    }

    @Data
    public static class WebhookPaymentEntity {
        private WebhookPaymentItem entity;
    }

    @Data
    public static class WebhookPaymentItem {
        private String id;
        private String order_id;
        private String status;
        private String description;
        private Long amount;
        private String currency;
        private String error_description;
    }
}
