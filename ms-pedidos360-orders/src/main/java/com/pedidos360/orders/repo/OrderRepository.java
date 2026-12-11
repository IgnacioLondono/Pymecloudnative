package com.pedidos360.orders.repo;
import com.pedidos360.orders.model.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
  List<OrderEntity> findByStatus(String status);
}
