package edu.lab.food;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MenuController {
  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;

  @Value("${app.demo.latency-enabled:false}")
  private boolean demoLatencyEnabled;

  public MenuController(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  @PostConstruct
  void initializeDatabase() {
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS menu_items ("
            + "id INT PRIMARY KEY AUTO_INCREMENT, "
            + "name VARCHAR(120) NOT NULL, "
            + "price INT NOT NULL)");
    jdbcTemplate.execute(
        "CREATE TABLE IF NOT EXISTS orders ("
            + "id BIGINT PRIMARY KEY AUTO_INCREMENT, "
            + "order_id VARCHAR(64) NOT NULL UNIQUE, "
            + "items_json TEXT NOT NULL, "
            + "total_amount INT NOT NULL, "
            + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

    Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM menu_items", Integer.class);
    if (count != null && count == 0) {
      jdbcTemplate.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Margherita Pizza", 249);
      jdbcTemplate.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Veg Burger", 129);
      jdbcTemplate.update("INSERT INTO menu_items (name, price) VALUES (?, ?)", "Pasta Alfredo", 199);
    }
  }

  @GetMapping("/menu")
  public List<Map<String, Object>> menu(@RequestParam(required = false) Integer delayMs)
      throws InterruptedException {
    if (demoLatencyEnabled && delayMs != null && delayMs > 0) {
      Thread.sleep(Math.min(delayMs, 5000));
    }
    return jdbcTemplate.queryForList("SELECT id, name, price FROM menu_items ORDER BY id");
  }

  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> order(@RequestBody Map<String, Object> body)
      throws Exception {
    Object rawItems = body.getOrDefault("items", List.of());
    List<Map<String, Object>> items =
        objectMapper.convertValue(rawItems, new TypeReference<List<Map<String, Object>>>() {});
    if (items == null || items.isEmpty()) {
      return ResponseEntity.badRequest().body(Map.of("message", "Order must contain at least one item"));
    }

    int totalAmount = 0;
    for (Map<String, Object> item : items) {
      Object priceObj = item.get("price");
      if (priceObj instanceof Number number) {
        totalAmount += number.intValue();
      }
    }

    String orderId = "FOOD-" + System.currentTimeMillis();
    String itemsJson = objectMapper.writeValueAsString(items);
    jdbcTemplate.update(
        "INSERT INTO orders (order_id, items_json, total_amount) VALUES (?, ?, ?)",
        orderId,
        itemsJson,
        totalAmount);

    return ResponseEntity.ok(
        Map.of(
            "message", "Demo order received",
            "orderId", orderId,
            "items", items,
            "totalAmount", totalAmount));
  }

  @GetMapping("/orders")
  public List<Map<String, Object>> listOrders() throws Exception {
    List<Map<String, Object>> rows =
        jdbcTemplate.queryForList(
            "SELECT order_id, items_json, total_amount, created_at FROM orders ORDER BY id DESC LIMIT 20");
    List<Map<String, Object>> result = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      List<Map<String, Object>> items =
          objectMapper.readValue(
              String.valueOf(row.get("items_json")),
              new TypeReference<List<Map<String, Object>>>() {});
      Map<String, Object> order = new LinkedHashMap<>();
      order.put("orderId", row.get("order_id"));
      order.put("items", items);
      order.put("totalAmount", row.get("total_amount"));
      order.put("createdAt", String.valueOf(row.get("created_at")));
      result.add(order);
    }
    return result;
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    return HealthController.checkDatabase(jdbcTemplate);
  }
}

@RestController
class HealthController {
  private final JdbcTemplate jdbcTemplate;

  HealthController(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @GetMapping("/health")
  public ResponseEntity<Map<String, String>> health() {
    return checkDatabase(jdbcTemplate);
  }

  static ResponseEntity<Map<String, String>> checkDatabase(JdbcTemplate jdbcTemplate) {
    try {
      Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
      if (result != null && result == 1) {
        return ResponseEntity.ok(Map.of("status", "ok", "database", "up"));
      }
    } catch (Exception ex) {
      return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
          .body(Map.of("status", "error", "database", "down"));
    }
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(Map.of("status", "error", "database", "down"));
  }
}
