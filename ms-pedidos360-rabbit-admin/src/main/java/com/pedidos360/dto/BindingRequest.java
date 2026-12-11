package com.pedidos360.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class BindingRequest {

    @NotBlank
    @Size(min = 3, max = 120)
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$")
    private String queueName;

    @NotBlank
    @Size(min = 3, max = 120)
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$")
    private String exchangeName;

    @NotBlank(message = "routingKey es obligatorio")
    @Size(min = 1, max = 180)
    private String routingKey;

    public String getQueueName() {
        return queueName;
    }

    public void setQueueName(String queueName) {
        this.queueName = queueName;
    }

    public String getExchangeName() {
        return exchangeName;
    }

    public void setExchangeName(String exchangeName) {
        this.exchangeName = exchangeName;
    }

    public String getRoutingKey() {
        return routingKey;
    }

    public void setRoutingKey(String routingKey) {
        this.routingKey = routingKey;
    }
}
