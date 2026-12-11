package com.pedidos360.catalog.web;
import com.pedidos360.catalog.model.Product;
import com.pedidos360.catalog.repo.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/catalog/products")
public class ProductController {
  private final ProductRepository repo;
  public ProductController(ProductRepository repo){ this.repo=repo; }
  @GetMapping public List<Product> list(){ return repo.findAll(); }
  @PostMapping @ResponseStatus(HttpStatus.CREATED) public Product create(@RequestBody Product p){ return repo.save(p); }
  @PutMapping("/{id}") public Product update(@PathVariable Long id, @RequestBody Product p){
    Product cur = repo.findById(id).orElseThrow();
    cur.setName(p.getName()); cur.setPrice(p.getPrice()); cur.setStock(p.getStock());
    return repo.save(cur);
  }
}
