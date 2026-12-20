# TelecomPay Jamaica — PayPal Sandbox Mode (NO MOCK by default)

This is your uploaded project, with **payment.mode default changed to PAYPAL** and a **PayPal-only Postman collection**. The three Spring Boot services are the same as your original ZIP. Java PayPal integration is already implemented in `payment-service/src/main/java/dev/telecompay/payment/PaypalGateway.java`.

## 1. Get PayPal seller credentials and buyer

At https://developer.paypal.com/dashboard/applications/sandbox : choose your REST API app and copy its **Sandbox Client ID** and **Sandbox Secret**. At https://developer.paypal.com/dashboard/accounts create/use a *personal* sandbox buyer and *business* sandbox merchant. Never use live credentials or real money.

## 2. Run database

In your project directory on Windows PowerShell:

```powershell
docker compose up -d
docker compose ps
```

## 3. Start ONLY payment-service with PayPal credentials

In PowerShell (the SAME shell in which you start payment-service):

```powershell
$env:PAYMENT_MODE="PAYPAL"
$env:PAYPAL_CLIENT_ID="PASTE_YOUR_SANDBOX_CLIENT_ID"
$env:PAYPAL_CLIENT_SECRET="PASTE_YOUR_SANDBOX_SECRET"
mvn -pl payment-service spring-boot:run
```

If launching from IntelliJ instead of Maven, add `PAYMENT_MODE=PAYPAL`, `PAYPAL_CLIENT_ID=...`, `PAYPAL_CLIENT_SECRET=...` to **Run -> Edit Configurations -> PaymentApplication -> Environment variables**; then stop/restart `PaymentApplication`. Environment variables set in an external PowerShell session are **not automatically inherited** by a previously open IntelliJ process.

Run `user-engagement-service` and `app-bff` normally; keep them on 8081 and 8080. The JWT_SECRET must be consistent across all three services.

## 4. Import Postman collection and execute steps

Import `postman/TelecomPay_PayPal_Sandbox_Exact_Postman.json` into Postman.

1. Health services.
2. Register customer `POST /api/v1/auth/register` (may return 409 if customer already exists).
3. Login `POST /api/v1/auth/login`; JWT saved in collection variables.
4. GET `/api/v1/plans?type=PREPAID`: Daily Data plan ID 1, **USD 2**.
5. POST `/api/v1/payments/checkout`: `itemType=PREPAID_PLAN`, `planId=1`, `billId=null`, `msisdn=8765551234`, unique `clientRequestId`.
6. Ensure returned `paypalOrderId` **does not** start with `MOCK-`. Ensure `approvalUrl` points to `sandbox.paypal.com`. Open URL **in browser** and log in as *sandbox buyer*; approve.
7. POST `/api/v1/transactions/{{prepaidTransactionId}}/capture` only **after** the buyer approves.
8. GET `/api/v1/transactions/{{prepaidTransactionId}}` and GET `/api/v1/transactions` to inspect outcomes.

## Critical: old MOCK orders

The backend uses the unique `clientRequestId` to prevent duplicate orders. If you use the same ID from a MOCK checkout, you will get the stored MOCK order back *even though the new service is PAYPAL mode* (the older data remain in MySQL). In Postman > Variables, **clear** `prepaidClientRequestId` and run checkout again to generate a new ID. Do **not** delete all MySQL rows to fix this.

## Payment lifecyle

Postman client -> App BFF :8080 -> Feign -> Payment Proxy :8082 -> PayPal OAuth -> PayPal Orders v2 create -> MySQL `transaction_history` -> approval URL -> browser buyer approves -> Postman capture -> PayPal Orders v2 capture -> DB status. The local project **simulates** telecom activation after successful payment; it does NOT integrate real telecom BSS/utility API. No PayPal webhook handler exists in this version; local capture is explicitly initiated by Postman.

Verify in MySQL:

```sql
USE telecompay_payments;
SELECT transaction_id, item_type, item_name, amount, currency_code,
       payment_status, fulfillment_status, paypal_order_id, paypal_capture_id
FROM transaction_history ORDER BY created_at DESC;
```

If you get `502 Bad Gateway`, check sanitized payment-service logs and that the credentials belong to the **sandbox REST app** and the PayPal seller supports your chosen currency. If approval returned but capture fails, verify buyer approval in the browser and compare provider order status. Do not automatically retry capture with a new request ID: you might create a duplicate financial transaction.

`application.yml` remains environment-driven (no credentials checked in). The Java source is unchanged except for the YAML default. This configuration was packaged and JSON-validated here, but PayPal requests were not executed because credentials were not provided.


---

## NEW: Day 3 AI Payment Incident Investigator (Port 8083)

This edition extends **TelecomPay_PayPal_Capture_Reconciliation_Fix.zip**, preserving its corrected PayPal reconciliation and both working prepaid/postpaid business flows. A fourth Spring Boot module, `ai-investigator`, provides JWT-protected read-only transaction investigation.

**Start here:** [README_AI_DAY3_IMPLEMENTATION.md](README_AI_DAY3_IMPLEMENTATION.md). This covers the new `AI_MODE=DEMO` and genuine `AI_MODE=OPENAI` (Spring AI 1.1.8, LLM + embeddings + SimpleVectorStore RAG + read-only tools), optional ELK integration and Postman imports.

To avoid losing existing test data, **leave your current Docker MySQL container and named volume running**. Do not run `docker compose down -v` or recreate MySQL from another extracted folder. Run only the new AI service and restart BFF after importing the new root Maven project.
