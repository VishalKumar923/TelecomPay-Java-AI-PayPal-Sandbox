# PayPal capture reconciliation fix for your existing USD 2 order

Your captured order shows:
- Order: `3VN75871RA427102X`
- Transaction: `cf53c63b-37f6-42dd-b378-549a5a304045`
- Capture: `0CH2199033770520P`
- PayPal capture status: `COMPLETED`

## Root cause in the original source

The old `PaypalGateway.captureOrder()` skipped a purchase unit unless
`unit.custom_id == transactionId`. In the real PayPal response,
`unit.reference_id == transactionId` and `payments.captures[0].custom_id == transactionId`.
The capture is `COMPLETED` but the old parsing therefore returned `false` and
`CheckoutService` saved `PENDING` and `paypalCaptureId=null`.

## Minimal change

This ZIP is the user's original uploaded project plus a modified
`payment-service/.../PaypalGateway.java` and one regression test.
The modified payment gateway **GETs the PayPal order first** and returns a
matching existing `COMPLETED` capture. It **does not POST another capture** when
PayPal already has a capture or the order isn't `APPROVED`.

### Steps

1. Back up your existing project.
2. Replace `payment-service/src/main/java/dev/telecompay/payment/PaypalGateway.java`
   with the fixed file in this archive (or open this whole project).
3. Reimport Maven in IntelliJ. Run `mvn -pl payment-service test`.
4. Restart **payment-service on :8082**; BFF and user-engagement can stay up.
5. Run ONLY the existing transaction's BFF capture endpoint, using its owner JWT:
   `POST http://localhost:8080/api/v1/transactions/cf53c63b-37f6-42dd-b378-549a5a304045/capture`
6. The fixed method first performs a read-only GET to PayPal, detects the
   existing capture ID, and updates the local transaction and **simulated**
   plan fulfillment. It must not initiate another PayPal capture for this order.
7. Check:
   `GET http://localhost:8080/api/v1/transactions/cf53c63b-37f6-42dd-b378-549a5a304045`

Expected local result after successful reconciliation: `paypalCaptureId` is
`0CH2199033770520P`, `paymentStatus=FULFILLED` and
`fulfillmentStatus=DEMO_PLAN_ACTIVATED`. `FULFILLED` is the demo's combined
payment/activation state, not evidence of real telecom BSS provisioning.

## Safety

Do not reset collection variables, delete MySQL rows, create a fresh order,
or call PayPal Capture manually while investigating existing successful orders.
No credentials are included in this patch. Use existing private environment variables.

## Validation

A unit test was added for the exact nested ID layout supplied in your PayPal
response. This ZIP was not Maven-built in the assistant environment, which does
not have Maven installed; run the test locally before use.
