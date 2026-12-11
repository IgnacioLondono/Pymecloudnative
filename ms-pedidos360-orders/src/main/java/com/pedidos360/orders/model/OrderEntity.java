package com.pedidos360.orders.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="orders")
public class OrderEntity {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(nullable=false) private String customerName;
  @Column(nullable=false) private String productSku;
  private int quantity;
  private double total;
  @Column(nullable=false) private String status; // CREADO|ACEPTADO|EN_PREPARACION|DESPACHADO|ENTREGADO|CANCELADO
  private Instant createdAt = Instant.now();
  private Instant updatedAt = Instant.now();
  public Long getId(){return id;} public void setId(Long id){this.id=id;}
  public String getCustomerName(){return customerName;} public void setCustomerName(String v){customerName=v;}
  public String getProductSku(){return productSku;} public void setProductSku(String v){productSku=v;}
  public int getQuantity(){return quantity;} public void setQuantity(int v){quantity=v;}
  public double getTotal(){return total;} public void setTotal(double v){total=v;}
  public String getStatus(){return status;} public void setStatus(String v){status=v;}
  public Instant getCreatedAt(){return createdAt;} public void setCreatedAt(Instant v){createdAt=v;}
  public Instant getUpdatedAt(){return updatedAt;} public void setUpdatedAt(Instant v){updatedAt=v;}
}
