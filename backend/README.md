# Backend — Event Manager API

API REST em **Java 21 + Spring Boot 3.5** com PostgreSQL, Flyway e Swagger.

```bash
mvn spring-boot:run   # http://localhost:8080 (requer PostgreSQL; ver variáveis DB_* no README raiz)
mvn test              # testes unitários (Mockito) + integração (MockMvc + H2)
```

- Swagger UI: http://localhost:8080/swagger-ui.html
- Health check: http://localhost:8080/actuator/health

Consulte o [README principal](../README.md) para arquitetura, endpoints e decisões técnicas.
