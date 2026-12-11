package com.pedidos360.report.listener;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import java.util.Map; import java.util.concurrent.ConcurrentHashMap; import java.util.concurrent.atomic.AtomicLong;
@Component
public class OrdersEventsListener {
  private static final Logger log = LoggerFactory.getLogger(OrdersEventsListener.class);
  private final AtomicLong total = new AtomicLong();
  private final Map<String, AtomicLong> byType = new ConcurrentHashMap<>();
  @KafkaListener(topics="orders.events", groupId="pedidos360-report-cg")
  public void onEvent(String payload){
    total.incrementAndGet();
    String type = payload.contains("OrderCreated")? "OrderCreated" : payload.contains("eventType")? "OrderEvent":"Other";
    byType.computeIfAbsent(type, t->new AtomicLong()).incrementAndGet();
    log.info("KPI event: {}", payload);
  }
  public Map<String,Object> kpis(){
    return Map.of("ordersEvents", total.get(), "byType", byType, "range", "last24h");
  }
}
