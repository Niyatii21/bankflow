# Design notes

```mermaid
flowchart LR
    Client[Postman / client] --> Controller[REST controllers + request DTOs]
    Controller --> Service[Transactional services]
    Service --> Repository[Spring Data JPA]
    Repository --> Database[(MySQL)]
    Flyway[Flyway migrations] --> Database
```

Customer 1 → N Account. Each account has an INR balance and ACTIVE/CLOSED status. BankTransaction references nullable source/target accounts with amount, unique reference, timestamp and post-operation balance snapshots. Deposit: target only; withdrawal: source only; transfer: both. Foreign keys preserve references. History has no update/delete API and immutable column mappings; it is not a tamper-proof audit log.

Java BigDecimal and SQL DECIMAL(19,2) avoid floating-point money errors. Validation rejects zero/negative/oversized/overprecision amounts. Services also validate amounts for non-HTTP callers.

Each banking operation has a service-level @Transactional boundary. PESSIMISTIC_WRITE account locks last until commit/rollback. Transfers lock the smaller account ID first, then the larger ID; validate accounts; update balances; insert the journal. Consistent lock ordering avoids the common opposite-direction transfer deadlock. Database contention/timeouts remain possible and produce conflicts. POST requests are not retried automatically.

If journal persistence fails after balances change, both changes roll back. Tests simulate this failure. Concurrent tests use separate threads and real transactions; they are not wrapped in one test transaction.

Closure acquires the same account lock as money operations, preventing a deposit/close race. Foreign keys prevent orphaned accounts if customer deletion races account creation.

Flyway owns migrations; Hibernate validates mappings. V1 matches the original customer schema; V2 adds banking tables and indexes. Existing databases require explicit baseline handling (README). Demo/tests run the same migrations on H2 in MySQL mode. Actual MySQL behavior requires MySQL verification.

Request DTOs exclude server-managed fields. Customer responses reuse the simple Customer entity; accounts/transactions have explicit response records. No persistence relationships are serialized. Lazy relationship IDs are mapped inside service transactions.

The journal is an operation history, not a double-entry ledger. Authentication, authorization, idempotency, interest, scheduled jobs and multi-currency settlement are follow-up work.
