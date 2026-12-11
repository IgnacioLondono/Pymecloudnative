package com.pedidos360.bff.web;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
@RestController
public class GatewayController {
  private final RestClient.Builder builder;
  @Value("${pedidos.orders-url}") String ordersUrl;
  @Value("${pedidos.catalog-url}") String catalogUrl;
  @Value("${pedidos.report-url}") String reportUrl;
  @Value("${pedidos.audit-url}") String auditUrl;
  public GatewayController(RestClient.Builder builder){ this.builder=builder; }
  @GetMapping("/api/orders") public String orders(@RequestParam(required=false) String status){
    var c=builder.baseUrl(ordersUrl).build();
    return status==null? c.get().uri("/api/orders").retrieve().body(String.class)
      : c.get().uri("/api/orders?status={s}", status).retrieve().body(String.class);
  }
  @PostMapping(value="/api/orders", consumes=MediaType.APPLICATION_JSON_VALUE)
  public String createOrder(@RequestBody String body){
    return builder.baseUrl(ordersUrl).build().post().uri("/api/orders").contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(String.class);
  }
  @PutMapping(value="/api/orders/{id}/status", consumes=MediaType.APPLICATION_JSON_VALUE)
  public String status(@PathVariable Long id, @RequestBody String body){
    return builder.baseUrl(ordersUrl).build().put().uri("/api/orders/{id}/status", id).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(String.class);
  }
  @GetMapping("/api/catalog/products") public String products(){
    return builder.baseUrl(catalogUrl).build().get().uri("/api/catalog/products").retrieve().body(String.class);
  }
  @PostMapping(value="/api/catalog/products", consumes=MediaType.APPLICATION_JSON_VALUE)
  public String createProduct(@RequestBody String body){
    return builder.baseUrl(catalogUrl).build().post().uri("/api/catalog/products").contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(String.class);
  }
  @GetMapping("/api/report/kpis") public String kpis(){
    return builder.baseUrl(reportUrl).build().get().uri("/api/report/kpis").retrieve().body(String.class);
  }
  @GetMapping("/api/report/top-products") public String top(){
    return builder.baseUrl(reportUrl).build().get().uri("/api/report/top-products").retrieve().body(String.class);
  }
  @GetMapping("/api/audit/timeline") public String audit(){
    return builder.baseUrl(auditUrl).build().get().uri("/api/audit/timeline").retrieve().body(String.class);
  }
}
