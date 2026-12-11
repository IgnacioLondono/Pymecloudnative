package com.pedidos360.orders.web;
import com.pedidos360.orders.model.OrderEntity;
import com.pedidos360.orders.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
@RestController @RequestMapping("/api/orders")
public class OrderController {
  private final OrderService service;
  public OrderController(OrderService service){ this.service=service; }
  @GetMapping public List<OrderEntity> list(@RequestParam(required=false) String status){ return service.findAll(status); }
  @GetMapping("/{id}") public OrderEntity get(@PathVariable Long id){ return service.find(id); }
  @PostMapping @ResponseStatus(HttpStatus.CREATED) public OrderEntity create(@RequestBody OrderEntity body){ return service.create(body); }
  @PutMapping("/{id}/status") public OrderEntity status(@PathVariable Long id, @RequestBody Map<String,String> body){
    return service.updateStatus(id, body.getOrDefault("status","ACEPTADO"));
  }
}
