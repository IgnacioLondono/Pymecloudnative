package com.pedidos360.notify.listener;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.ArrayList; import java.util.List;
@Component
public class OrderNotifyListener {
  private static final Logger log = LoggerFactory.getLogger(OrderNotifyListener.class);
  private final List<String> processed = new ArrayList<>();
  @RabbitListener(queues = "q.order.notify")
  public void onMessage(String body, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long tag) throws IOException {
    try {
      if(body==null || body.isBlank()) throw new IllegalArgumentException("payload vacio");
      log.info("Notificacion/email procesada: {}", body);
      synchronized(processed){ processed.add(0, body); if(processed.size()>50) processed.remove(processed.size()-1); }
      channel.basicAck(tag, false);
    } catch(Exception e){
      log.error("Mensaje a DLQ (NACK sin requeue): {} — {}", e.getMessage(), body);
      channel.basicNack(tag, false, false);
    }
  }
  @RabbitListener(queues = "q.order.notify.dlq")
  public void onDlq(String body){ log.warn("DLQ notify: {}", body); }
  public List<String> recent(){ synchronized(processed){ return List.copyOf(processed); } }
}
