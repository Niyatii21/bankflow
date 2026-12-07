# Learning and interview guide

Read and demo the project in this order:

1. Startup, profiles, Maven dependencies and Flyway V1/V2. Explain environment credentials and demo data reset.
2. Customer controller → service → repository. Try invalid/duplicate emails; explain 201, 204, 400, 404, 409.
3. Account foreign keys and request DTOs. Explain why clients cannot choose opening balances.
4. Decimal validation and funds/maximum balance checks. Compare BigDecimal with double.
5. Transfer transaction boundary and both locks. Explain journal failure after balance changes.
6. History source-or-target query, snapshots, stable sort and bounded pagination.
7. Run mvnw clean verify; read concurrent withdrawal and persistence-failure tests.
8. Inspect Docker Compose/CI, then repeat Postman against MySQL before presenting it as a MySQL demo.

Questions to practice:

- Why does @Transactional belong on the public service operation?
- Does a transaction alone stop concurrent withdrawals reading the same balance?
- Why acquire both account locks in a consistent order?
- Why is a transfer visible in both histories with one row?
- How does this journal differ from a double-entry ledger?
- What happens if a commit succeeds but the client loses the response? How would an idempotency key help?
- How would Spring Security verify ownership of the source account?
- What do H2 tests prove, and what needs MySQL integration tests?

Only claim features you understand and can demonstrate. Do not invent throughput or test coverage numbers.
