package com.pedidos360.orders.messaging;
import org.springframework.amqp.core.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration
@ConditionalOnProperty(name="pedidos.messaging.enabled", havingValue="true", matchIfMissing=true)
public class RabbitConfig {
  @Bean DirectExchange cmdDirect(){ return new DirectExchange("cmd.direct", true, false); }
  @Bean TopicExchange cmdTopic(){ return new TopicExchange("cmd.topic", true, false); }
  @Bean Queue notifyQ(){ return QueueBuilder.durable("q.order.notify").withArgument("x-dead-letter-exchange","").withArgument("x-dead-letter-routing-key","q.order.notify.dlq").build(); }
  @Bean Queue notifyDlq(){ return QueueBuilder.durable("q.order.notify.dlq").build(); }
  @Bean Queue ticketQ(){ return QueueBuilder.durable("q.order.ticket").withArgument("x-dead-letter-exchange","").withArgument("x-dead-letter-routing-key","q.order.ticket.dlq").build(); }
  @Bean Queue ticketDlq(){ return QueueBuilder.durable("q.order.ticket.dlq").build(); }
  @Bean Queue docQ(){ return QueueBuilder.durable("q.order.document").withArgument("x-dead-letter-exchange","").withArgument("x-dead-letter-routing-key","q.order.document.dlq").build(); }
  @Bean Queue docDlq(){ return QueueBuilder.durable("q.order.document.dlq").build(); }
  @Bean Binding b1(Queue notifyQ, DirectExchange cmdDirect){ return BindingBuilder.bind(notifyQ).to(cmdDirect).with("order.notify"); }
  @Bean Binding b2(Queue ticketQ, DirectExchange cmdDirect){ return BindingBuilder.bind(ticketQ).to(cmdDirect).with("order.ticket"); }
  @Bean Binding b3(Queue docQ, TopicExchange cmdTopic){ return BindingBuilder.bind(docQ).to(cmdTopic).with("order.#"); }
}
