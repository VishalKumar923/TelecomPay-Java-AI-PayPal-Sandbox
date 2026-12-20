# TelecomPay Jamaica — Java 21 Spring Boot Microservices + PayPal Sandbox

**From zero to end-to-end prepaid plan selection and postpaid bill payment.**

This is an original educational implementation inspired by general telecom BFF → payment proxy patterns. Plan names, pricing and customer numbers are fictitious demo data. No production code, Paytm secrets, private customer data, or Redmond payloads are included.

## 0. App screen -> backend mapping

| Customer screen | App action | API you invoke via Postman | What backend does |
|---|---|---|---|
| Home / Login | Login | POST /api/v1/auth/login | BFF → User Engagement → MySQL user → returns JWT |
| Prepaid Plans | Browse plans | GET /api/v1/plans?type=PREPAID | BFF → Feign → Payment Proxy → MySQL telecom_plans |
| Select Weekly Combo | Tap plan #2 | POST /api/v1/payments/checkout | BFF → Feign → Payment Proxy loads **server-side price** → creates order |
| Pay with PayPal | Open approvalUrl | Browser page (MOCK or PayPal Sandbox) | Buyer approves; JWT never goes to PayPal |
| Order Confirmation | Capture then status | POST /api/v1/transactions/{id}/capture | Payment Proxy → PayPal capture → database status update |
| Transactions | View status | GET /api/v1/transactions/{id} | Payment Proxy queries transaction_history |
| Postpaid bill | View unpaid bill | GET /api/v1/postpaid/bills/{msisdn} | Query postpaid_bills, check ownership |
| Pay postpaid bill | Select bill | POST /api/v1/payments/checkout with itemType POSTPAID_BILL | Checkout using authoritative bill amount |

![Sample telecom app flow](assets/telecom-app-flow.png)

## 1. Install prerequisites (Windows)

- Java JDK 21 (`java -version`)
- Maven 3.9+ (`mvn -version`)
- Docker Desktop, WSL2 enabled (`docker version`)
- IntelliJ IDEA (open **root pom.xml** as Maven project)
- Postman, browser

Build uses Spring Boot 3.5.16 and Spring Cloud 2025.0.2 (supported compatibility line). Java 21 is used throughout.

## 2. Start MySQL

Run **from the repository root directory**:

```powershell
cd path\to\TelecomPay_Java_AI_Lab
docker compose up -d mysql
docker compose ps
```

Wait for MySQL to become healthy. The first boot creates `telecompay_users` and `telecompay_payments`; separate schemas, same local MySQL container. `db/init/01-schema.sql` only executes on the first initialization of the MySQL volume. For an already-used volume, create the payments database manually or reset the disposable lab volume.

## 3. Build and start three services

Open 4 terminals, from **repository root** (so `logs/` goes to same folder). Do not expose local-demo ports to the internet.

Terminal 1:
```powershell
mvn clean package -DskipTests
```

Terminal 2:
```powershell
mvn -pl user-engagement-service spring-boot:run
```

Terminal 3:
```powershell
mvn -pl payment-service spring-boot:run
```

Terminal 4:
```powershell
mvn -pl app-bff spring-boot:run
```

Health endpoints: http://localhost:8080/actuator/health, :8081/actuator/health, :8082/actuator/health.

Local defaults use payment mode `MOCK`, no PayPal secrets. Change `JWT_SECRET` to your own random 32+ byte secret **in all 3 terminal environments** before deploying anywhere beyond local learning. The bundled fallback is explicitly a demo secret.

## 4. Import Postman collection

Import `postman/TelecomPay_Runnable_Prepaid_Postpaid.postman_collection.json`.

**Prepaid:** Run `01 Prepaid` requests 1–4 in order. Response to step 4 gives `approvalUrl`; paste it into a browser, click **Approve test payment** (MOCK). Step 5 shows the state before approval/capture; then run requests 6–8. A transaction changes `INITIATED` → `AWAITING_APPROVAL` → `CAPTURED` → `FULFILLED` after browser approval and capture. `FULFILLED` here means only **simulated** telecom activation.

**Postpaid:** Run `02 Postpaid` requests 1–4; approve the URL in browser, then run capture request 5. This demo customer has `msisdn=8765556789` with a seeded USD 19.99 unpaid bill. Registration email `postpaid@example.test` must be unique.

Postman **run 4 before run 6** is insufficient: approval is a separate browser action. Don't paste your own amount: server uses MySQL plan/bill price to prevent tampering.

## 5. Switch MOCK to actual PayPal Sandbox

1. Create PayPal Sandbox seller and buyer accounts in the official developer dashboard.
2. Obtain seller app's **Sandbox Client ID** and **Sandbox Secret**. Keep both out of Git and Postman mobile-client headers.
3. Stop only `payment-service`; set environment variables *in its terminal*:

```powershell
$env:PAYMENT_MODE="PAYPAL"
$env:PAYPAL_CLIENT_ID="YOUR_SANDBOX_CLIENT_ID"
$env:PAYPAL_CLIENT_SECRET="YOUR_SANDBOX_SECRET"
mvn -pl payment-service spring-boot:run
```

4. Login/Register and choose a plan again, but change Postman `clientRequestId` to a **new unique value**. If you reuse the old ID, the idempotent API will return the old MOCK order.
5. Open returned PayPal approval URL in browser, sign in as the **sandbox buyer**, approve, then call Capture from Postman.
6. GET transaction detail and run SQL below.

We use PayPal Orders v2: OAuth `POST /v1/oauth2/token`; create `POST /v2/checkout/orders`; capture `POST /v2/checkout/orders/{id}/capture`. Caller-provided amount is never trusted. Return URL can be changed in `payment-service/src/main/resources/application.yml`; use HTTPS and webhook verification for externally deployed versions.

## 6. SQL queries to see what happened

```sql
USE telecompay_payments;
SELECT id,name,price,currency_code,validity_days FROM telecom_plans;
SELECT * FROM postpaid_bills;
SELECT transaction_id,item_type,item_name,msisdn,amount,currency_code,payment_status,fulfillment_status,paypal_order_id,created_at FROM transaction_history ORDER BY created_at DESC;
```

Key understanding: `transaction_id` is our internal ID. `paypal_order_id` is the third-party gateway order ID. `paypal_capture_id` is the final capture ID. Do **not** consider an order successful just because it has an approval URL.

## 7. ELK logging (optional after core flow)

All 3 apps write JSON to `logs/<service>.json`, with MDC `correlationId` at the BFF and correlation ID sent into Payment Proxy. Start the ELK stack:

```powershell
docker compose -f docker-compose.elk.yml up -d
```

Kibana: http://localhost:5601 . Create a data view `telecompay-*`. Search `correlationId : "demo-telecompay-001"` or `message : "TRANSACTION_INITIATED"`. Filebeat reads `./logs/*.json` and forwards to Elasticsearch. **If Elasticsearch fails on Windows**, grant Docker Desktop 2+ GB memory for the ELK containers.

## 8. Source folders

- `user-engagement-service`: register/login, BCrypt, JWT generation, MySQL `telecompay_users`
- `app-bff`: public app/Postman contract, JWT validation, OpenFeign to User Engagement and Payment Proxy
- `payment-service`: plan catalog, postpaid bills, checkout, mock/PayPal gateway, transaction tracking, MySQL `telecompay_payments`
- `postman`: exact endpoint collection and variable extraction
- `docs/AI-DAY3.md`: next exercise on Spring AI/RAG/incident investigation
- `assets`: illustrative mobile app screen/storyboard (not a functioning Android frontend)

## 9. Important learning/prod boundaries

- **Safe for local demo only:** `ddl-auto=update`, one MySQL instance, shared symmetric JWT secret, demo account data, mock approval, synchronous demo fulfillment, no webhook consumer. For production: Flyway migrations, service-specific data credentials, asymmetric JWT keys/JWKS, strict TLS and mTLS/service auth, gateway webhook signature verification, idempotent fulfillment and reconciliation worker, monitored queues/outbox, tested multi-instance locking and audit/PII redaction.
- A Java payment gateway checkout does **not itself** activate a cellular plan. Real telecom systems call a billing/fulfillment/BSS/utility proxy after verified capture. Here this activation is explicitly simulated.
- HTTP 200 from PayPal or the proxy **does not alone prove payment is final**. Check capture's `status`, `custom_id`, currency and amount, then reconcile with DB.
- The demo stores one transaction record and the payment state. In production, preserve an immutable ledger/event history and store webhook event IDs to guard against duplicates.
- A transient gateway error after MySQL `INITIATED` intentionally leaves an incomplete record to investigate. Add a reconciler on Day 3.
- If you use a real PayPal Sandbox, confirm accounts and country/currency support in your developer account.

## 10. Learning questions you must be able to explain

1. Why does Postman send `planId=2` rather than `amount=5`? Because the server is authoritative for pricing.
2. What does Feign do? It turns a Java interface in BFF into a server-to-server HTTP client.
3. What is JWT used for? The customer's authenticated identity; it is **not** the PayPal OAuth token.
4. Why save `INITIATED` first? So even a downstream timeout is traceable and can be reconciled.
5. Why open approval URL? The payer must approve the order before PayPal capture.
6. What's the difference between prepaid and postpaid? Prepaid selects a catalog plan; postpaid pays an outstanding bill amount from billing records.
7. Why can payment be captured while service is not fulfilled? Money collection and telecom activation are distinct distributed operations.
8. What does AI/RAG add? Read-only evidence gathering across DB/logs plus retrieval of troubleshooting knowledge for RCA.

## 11. Walk through the code visually

Open `docs/CODE-WALKTHROUGH.md` for app-screen-to-controller-to-Feign-to-database steps and IntelliJ breakpoint locations.
