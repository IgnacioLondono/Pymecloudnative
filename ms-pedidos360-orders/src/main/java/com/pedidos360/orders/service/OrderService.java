package com.pedidos360.orders.service;
import com.pedidos360.orders.messaging.OrderEventPublisher;
import com.pedidos360.orders.model.OrderEntity;
import com.pedidos360.orders.repo.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
@Service
public class OrderService {
  private final OrderRepository repo; private final OrderEventPublisher publisher;
  public OrderService(OrderRepository repo, OrderEventPublisher publisher){ this.repo=repo; this.publisher=publisher; }
  public List<OrderEntity> findAll(String status){ return status==null||status.isBlank()? repo.findAll(): repo.findByStatus(status); }
  public OrderEntity find(Long id){ return repo.findById(id).orElseThrow(()->new IllegalArgumentException("Pedido no encontrado")); }
  @Transactional
  public OrderEntity create(OrderEntity o){
    o.setStatus("CREADO"); o.setCreatedAt(Instant.now()); o.setUpdatedAt(Instant.now());
    OrderEntity saved = repo.save(o);
    publisher.publish(saved, "OrderCreated");
    return saved;
  }
  @Transactional
  public OrderEntity updateStatus(Long id, String status){
    OrderEntity o = find(id);
    o.setStatus(status); o.setUpdatedAt(Instant.now());
    OrderEntity saved = repo.save(o);
    publisher.publish(saved, "Order"+status.substring(0,1)+status.substring(1).toLowerCase());
    return saved;
  }
}
