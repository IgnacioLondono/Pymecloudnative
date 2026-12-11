package com.pedidos360.notify.web;
import com.pedidos360.notify.listener.OrderNotifyListener;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
@RestController @RequestMapping("/api/notify")
public class NotifyController {
  private final OrderNotifyListener listener;
  public NotifyController(OrderNotifyListener listener){ this.listener=listener; }
  @GetMapping("/recent") public List<String> recent(){ return listener.recent(); }
}
