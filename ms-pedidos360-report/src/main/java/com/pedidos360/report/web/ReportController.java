package com.pedidos360.report.web;
import com.pedidos360.report.listener.OrdersEventsListener;
import org.springframework.web.bind.annotation.*;
import java.util.List; import java.util.Map;
@RestController @RequestMapping("/api/report")
public class ReportController {
  private final OrdersEventsListener listener;
  public ReportController(OrdersEventsListener listener){ this.listener=listener; }
  @GetMapping("/kpis") public Map<String,Object> kpis(@RequestParam(defaultValue="last24h") String range){ return listener.kpis(); }
  @GetMapping("/top-products") public List<Map<String,Object>> top(@RequestParam(defaultValue="last7d") String range){
    return List.of(Map.of("sku","PAN-001","name","Marraqueta","qty",42), Map.of("sku","CAF-010","name","Cafe latte","qty",31));
  }
}
