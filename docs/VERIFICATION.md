# Verification record — 30 November 2026

Environment: Windows, JDK 21.0.7, Spring Boot 3.5.7.

- Maven `clean verify`: PASS; executable JAR produced.
- H2 2.3.232: 10 tests, 0 failures/errors/skips.
- MySQL 8.0.42: same 10 tests, 0 failures/errors/skips, using a separate temporary MySQL data directory and database. Flyway applied both migrations and Hibernate schema validation succeeded.
- Packaged JAR with demo profile: 13 real HTTP requests using the Postman collection's methods, URLs and payloads passed. The requests were executed with PowerShell, not the Postman UI or Newman. Checked transfer snapshots, rejected overdraft, final balances (INR 650/250) and three source history entries.

| Suite | Tests | Coverage focus |
|---|---:|---|
| BankflowApplicationTests | 1 | Context and migration startup |
| BankingApiTests | 2 | HTTP workflow, validation, error statuses, DTO boundaries |
| BankingIntegrationTests | 6 | Balance/history consistency, invalid operations, closure, concurrent withdrawals/transfers |
| TransferRollbackTests | 1 | Journal persistence failure rolls back both balances |

Reproduce H2 checks with `mvnw clean verify` using JDK 21. To run the same tests on a **dedicated disposable MySQL database**, use Maven system properties to override the test profile's data source:

```powershell
.\mvnw.cmd test '-Dspring.datasource.url=jdbc:mysql://localhost:3306/bankflow_test' '-Dspring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver' '-Dspring.datasource.username=bankflow_test' '-Dspring.datasource.password=your-test-password'
```

Tests insert sample records and exercise deletion; never point them at a database containing important data. The schema must be empty or already migrated by this version of BankFlow.

Docker Compose execution, container build and GitHub-hosted CI were not run in this session. Configuration files are supplied; their runtime behavior still needs checking on those platforms. No load benchmark, authentication/security audit or coverage percentage is claimed.
