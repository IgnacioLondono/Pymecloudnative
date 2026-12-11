package com.pedidos360.catalog.model;
import jakarta.persistence.*;
@Entity @Table(name="products")
public class Product {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(unique=true, nullable=false) private String sku;
  @Column(nullable=false) private String name;
  private double price; private int stock;
  public Long getId(){return id;} public void setId(Long id){this.id=id;}
  public String getSku(){return sku;} public void setSku(String v){sku=v;}
  public String getName(){return name;} public void setName(String v){name=v;}
  public double getPrice(){return price;} public void setPrice(double v){price=v;}
  public int getStock(){return stock;} public void setStock(int v){stock=v;}
}
