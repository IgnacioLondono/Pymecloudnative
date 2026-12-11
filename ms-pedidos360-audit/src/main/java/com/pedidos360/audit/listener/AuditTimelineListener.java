package com.pedidos360.audit.listener;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import java.time.Instant; import java.util.*; import java.util.concurrent.CopyOnWriteArrayList;
@Component
public class AuditTimelineListener {
  private static final Logger log = LoggerFactory.getLogger(AuditTimelineListener.class);
  private final List<Map<String,Object>> timeline = new CopyOnWriteArrayList<>();
  @KafkaListener(topics="audit.timeline", groupId="pedidos360-audit-cg")
  public void onEvent(String payload){
    Map<String,Object> row = new LinkedHashMap<>();
    row.put("at", Instant.now().toString());
    row.put("payload", payload);
    row.put("actor", "system");
    timeline.add(0, row);
    if(timeline.size()>100) timeline.remove(timeline.size()-1);
    log.info("Audit: {}", payload);
  }
  public List<Map<String,Object>> list(){ return List.copyOf(timeline); }
}
