# PayVault 💳

A distributed payment and wallet system built with Spring Boot, Kafka, Redis, MongoDB, and JWT.

---

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Backend | Spring Boot 2.7.16, Java 17 |
| Database | MongoDB |
| Cache | Redis |
| Messaging | Apache Kafka |
| Auth | JWT (jjwt 0.12) |
| Containerization | Docker Compose |

---

## Run Locally

### Prerequisites
- Docker + Docker Compose installed

### Start everything
```bash
docker-compose up --build
```

App runs at: `http://localhost:8080`

---

## API Reference

### Auth
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register new user |
| POST | `/api/auth/login` | Login and get JWT |

### Wallet
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/wallet/balance` | Get wallet balance |
| POST | `/api/wallet/topup?amount=500` | Add money to wallet |

### Transactions
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/transactions/transfer` | Transfer money |
| GET | `/api/transactions/sent` | View sent transactions |
| GET | `/api/transactions/received` | View received transactions |

---

## Sample Requests

### Register
```json
POST /api/auth/register
{
  "fullName": "Sam",
  "email": "kuchbhi@example.com",
  "password": "secret123",
  "phone": "9999999999"
}
```

### Transfer
```json
POST /api/transactions/transfer
Authorization: Bearer <token>
{
  "receiverId": "user_id_here",
  "amount": 500.00,
  "description": "Lunch split",
  "idempotencyKey": "unique-uuid-generated-by-client"
}
```

---

## Architecture

```
Client → AuthController   → AuthService        → MongoDB
       → WalletController → WalletService      → Redis (cache) → MongoDB
       → TxnController    → TransactionService → Kafka
                                                    ↓
                                              PaymentConsumer
                                                    ↓
                                              WalletService (debit + credit)
                                                    ↓
                                              MongoDB + Redis evict
```

---

## Key Design Decisions

- **Idempotency Keys**: Client sends a UUID with every transfer. Duplicate requests return the original result without reprocessing.
- **Async Payments**: Transfer endpoint returns immediately with PENDING status. Kafka consumer processes the actual debit/credit asynchronously.
- **Redis Cache**: Wallet balances are cached with 10-minute TTL. Cache is evicted on every debit/credit to keep balances accurate.
- **JWT Auth**: Stateless authentication — no server-side sessions.