package com.pedidos360.service;

import com.pedidos360.dto.BindingRequest;
import com.pedidos360.dto.ExchangeRequest;
import com.pedidos360.dto.QueueRequest;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Exchange;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.HeadersExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

@Service
public class RabbitAdminService {

    private final RabbitAdmin rabbitAdmin;

    public RabbitAdminService(RabbitAdmin rabbitAdmin) {
        this.rabbitAdmin = rabbitAdmin;
    }

    public Map<String, Object> createQueue(QueueRequest request) {
        QueueBuilder builder = request.isDurable()
                ? QueueBuilder.durable(request.getName())
                : QueueBuilder.nonDurable(request.getName());

        if (request.isExclusive()) {
            builder = builder.exclusive();
        }
        if (request.isAutoDelete()) {
            builder = builder.autoDelete();
        }
        if (StringUtils.hasText(request.getDeadLetterRoutingKey())) {
            builder = builder
                    .withArgument("x-dead-letter-exchange", "")
                    .withArgument("x-dead-letter-routing-key", request.getDeadLetterRoutingKey());
        }

        Queue queue = builder.build();
        rabbitAdmin.declareQueue(queue);

        Map<String, Object> result = new HashMap<>();
        result.put("name", queue.getName());
        result.put("durable", queue.isDurable());
        result.put("exclusive", queue.isExclusive());
        result.put("autoDelete", queue.isAutoDelete());
        return result;
    }

    public void deleteQueue(String name) {
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("Nombre de cola vacio");
        }
        boolean deleted = Boolean.TRUE.equals(rabbitAdmin.deleteQueue(name));
        if (!deleted) {
            throw new IllegalArgumentException("No se pudo eliminar la cola: " + name);
        }
    }

    public Map<String, Object> createExchange(ExchangeRequest request) {
        Exchange exchange = switch (request.getType().toLowerCase()) {
            case "direct" -> new DirectExchange(request.getName(), request.isDurable(), request.isAutoDelete());
            case "topic" -> new TopicExchange(request.getName(), request.isDurable(), request.isAutoDelete());
            case "fanout" -> new FanoutExchange(request.getName(), request.isDurable(), request.isAutoDelete());
            case "headers" -> new HeadersExchange(request.getName(), request.isDurable(), request.isAutoDelete());
            default -> throw new IllegalArgumentException("Tipo de exchange no soportado");
        };
        rabbitAdmin.declareExchange(exchange);

        Map<String, Object> result = new HashMap<>();
        result.put("name", exchange.getName());
        result.put("type", exchange.getType());
        result.put("durable", exchange.isDurable());
        result.put("autoDelete", exchange.isAutoDelete());
        return result;
    }

    public void deleteExchange(String name) {
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("Nombre de exchange vacio");
        }
        rabbitAdmin.deleteExchange(name);
    }

    public Map<String, Object> createBinding(BindingRequest request) {
        // Binding a exchange directo/topic: se declara como binding generico via RabbitAdmin
        rabbitAdmin.declareBinding(
                BindingBuilder
                        .bind(new Queue(request.getQueueName()))
                        .to(new DirectExchange(request.getExchangeName()))
                        .with(request.getRoutingKey())
        );

        Map<String, Object> result = new HashMap<>();
        result.put("queue", request.getQueueName());
        result.put("exchange", request.getExchangeName());
        result.put("routingKey", request.getRoutingKey());
        return result;
    }

    public void deleteBinding(BindingRequest request) {
        rabbitAdmin.removeBinding(
                BindingBuilder
                        .bind(new Queue(request.getQueueName()))
                        .to(new DirectExchange(request.getExchangeName()))
                        .with(request.getRoutingKey())
        );
    }

    public Properties getQueueInfo(String name) {
        Properties props = rabbitAdmin.getQueueProperties(name);
        if (props == null) {
            throw new IllegalArgumentException("Cola no encontrada: " + name);
        }
        return props;
    }
}
