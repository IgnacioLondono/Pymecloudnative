package com.pedidos360.catalog.repo;
import com.pedidos360.catalog.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProductRepository extends JpaRepository<Product, Long> {}
