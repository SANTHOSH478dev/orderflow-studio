# OrderPulse – Phase 2 (Spring Boot REST Edition)

This standalone module implements the same order management domain and status transition rules as Phase 1 using **Spring Boot 3**, **Spring Web (`@RestController`)**, **Spring Data JPA**, and **`@RestControllerAdvice`**, so you can compare manual Servlets + JDBC directly against Spring Boot.

## Run Locally (H2 In-Memory Demo Mode)
```bash
cd orderpulse-spring
mvn spring-boot:run
```

## Run Against MySQL 8
```bash
DB_URL="jdbc:mysql://localhost:3306/orderpulse_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC" \
DB_USER="orderpulse_user" \
DB_PASSWORD="your_password" \
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

## Run Tests
```bash
mvn test
```
