package com.pedidos360.audit.web;
import com.pedidos360.audit.listener.AuditTimelineListener;
import org.springframework.web.bind.annotation.*;
import java.util.List; import java.util.Map;
@RestController @RequestMapping("/api/audit")
public class AuditController {
  private final AuditTimelineListener listener;
  public AuditController(AuditTimelineListener listener){ this.listener=listener; }
  @GetMapping("/timeline") public List<Map<String,Object>> timeline(){ return listener.list(); }
}
