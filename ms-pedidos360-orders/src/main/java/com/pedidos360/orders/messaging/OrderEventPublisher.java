package com.pedidos360.orders.messaging;
import com.pedidos360.orders.model.OrderEntity;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.Map;
@Component
public class OrderEventPublisher {
  private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);
  private final ObjectProvider<RabbitTemplate> rabbit;
  private final ObjectProvider<KafkaTemplate<String, String>> kafka;
  @Value("${pedidos.messaging.enabled:true}") private boolean messagingEnabled;
  @Value("${pedidos.kafka.enabled:true}") private boolean kafkaEnabled;
  @Value("${pedidos.kafka.topic-events:orders.events}") private String topicEvents;
  @Value("${pedidos.kafka.topic-audit:audit.timeline}") private String topicAudit;
  public OrderEventPublisher(ObjectProvider<RabbitTemplate> rabbit, ObjectProvider<KafkaTemplate<String,String>> kafka){
    this.rabbit=rabbit; this.kafka=kafka;
  }
  public void publish(OrderEntity o, String eventType){
    String body = "{"orderId":"+o.getId()+","status":""+o.getStatus()+"","eventType":""+eventType+"","customer":""+o.getCustomerName()+"","at":""+Instant.now()+""}";
    if(messagingEnabled){
      try {
        RabbitTemplate t = rabbit.getIfAvailable();
        if(t!=null){
          t.convertAndSend("cmd.direct","order.notify", body);
          t.convertAndSend("cmd.direct","order.ticket", body);
          t.convertAndSend("cmd.topic","order.document", body);
          log.info("AMQP publicado orderId={} type={}", o.getId(), eventType);
        }
      } catch(Exception e){ log.warn("AMQP skip: {}", e.getMessage()); }
    }
    if(kafkaEnabled){
      try {
        KafkaTemplate<String,String> t = kafka.getIfAvailable();
        if(t!=null){
          String key = String.valueOf(o.getId());
          t.send(topicEvents, key, body);
          t.send(topicAudit, key, body);
          log.info("Kafka publicado orderId={} type={}", o.getId(), eventType);
        }
      } catch(Exception e){ log.warn("Kafka skip: {}", e.getMessage()); }
    }
  }
}
