# API examples

Base URL: `http://localhost:8080`. Use `Content-Type: application/json`. IDs below are examples; use returned IDs. Unknown body fields are rejected.

## Authentication

`POST /api/auth/register` → 201:

```json
{"fullName":"Aarav Sharma","email":"aarav@example.com","phone":"9876543210","password":"change-this-password"}
```

`POST /api/auth/login` → 200:

```json
{"email":"aarav@example.com","password":"change-this-password"}
```

Both return an access token. Add it to every protected call:

```http
Authorization: Bearer <accessToken>
```

`/api/health` and `/api/auth/**` are public. Other endpoints require a valid token. Customers can access only their own customer/account records. A transfer requires ownership of the source account.

## Customers

`POST /api/customers` (201 + Location) and `PUT /api/customers/{id}` (200):

```json
{"fullName":"Aarav Sharma","email":"aarav@example.com","phone":"9876543210"}
```

Name: nonblank, max 100. Email: valid, max 150, stored lowercase with whitespace stripped. Phone: optional/null, otherwise 7–14 digits with optional leading +. PUT requires name and email. Responses: id, fullName, email, phone. GET collection returns an array. DELETE unreferenced customer: 204. Duplicate email or deleting a customer with accounts: 409.

## Accounts

`POST /api/accounts` → 201 + Location:

```json
{"customerId":1,"accountType":"SAVINGS"}
```

Types: SAVINGS or CURRENT. Starts ACTIVE with 0.00 INR. Response: id, UUID accountNumber, customerId, accountType, balance, currency, status, createdAt (UTC).

`GET /api/accounts/1/balance` returns accountId, balance and currency.

`POST /api/accounts/1/close` returns the account (200). Requires ACTIVE status and zero balance. Closed accounts remain readable and reject money operations/repeat closure with 409.

## Deposit / withdrawal

`POST /api/accounts/1/deposits` or `/api/accounts/1/withdrawals` → 201:

```json
{"amount":1000.00,"description":"Opening deposit"}
```

Amount: positive, at most 17 integer digits and 2 decimal places; extra decimals rejected, not rounded. Description optional, max 255. Maximum balance 99999999999999999.99 INR. No overdrafts.

## Transfer

`POST /api/transfers` → 201:

```json
{"sourceAccountId":1,"targetAccountId":2,"amount":250.00,"description":"Shared expenses"}
```

Example response (IDs/timestamps vary):

```json
{
  "id":3,
  "referenceId":"11111111-2222-3333-4444-555555555555",
  "type":"TRANSFER",
  "sourceAccountId":1,
  "targetAccountId":2,
  "amount":250.00,
  "sourceBalanceAfter":650.00,
  "targetBalanceAfter":250.00,
  "description":"Shared expenses",
  "createdAt":"2026-11-30T10:00:00Z"
}
```

Deposits have null source/sourceBalanceAfter; withdrawals have null target/targetBalanceAfter. One transfer record appears in both accounts' history. Self-transfers: 400. Insufficient funds, balance overflow, closed accounts: 409. Missing resources: 404.

## Pagination

`GET /api/accounts/1/transactions?page=0&size=20` and `/api/customers/1/accounts?page=0&size=20`:

```json
{"content":[],"page":0,"size":20,"totalElements":0,"totalPages":0}
```

Zero-based pages; size 1–100. History sorts newest first by timestamp then ID; account lists sort descending by ID. Missing parent: 404, not an empty page.

## Errors

```json
{"timestamp":"2026-11-30T10:00:00Z","status":400,"error":"Bad Request","message":"Validation failed","fieldErrors":{"amount":"must be greater than or equal to 0.01"}}
```

fieldErrors appears on bean validation failures. Malformed JSON, invalid enum values, unknown fields and invalid parameter types return 400. Lock conflicts return 409. There is no authentication or authorization.
