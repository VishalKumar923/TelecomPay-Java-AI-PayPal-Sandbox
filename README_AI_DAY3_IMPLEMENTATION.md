# DAY 3 — Spring AI Incident Investigator: Integrated with the PayPal Capture Reconciliation Fix project

## Exactly which project?

This ZIP is based on **TelecomPay_PayPal_Capture_Reconciliation_Fix.zip**. No replacement with the earlier source editions. The original `user-engagement-service` and `payment-service` business code, including the corrected `PaypalGateway.captureOrder` reconciliation, remain unchanged.

Two small integration edits were made to App BFF: `services.ai-url` in `application.yml`, and a secured `/api/v1/ai/investigate` endpoint + `AiClient` Feign interface. The root `pom.xml` now has a fourth module called `ai-investigator`.

## What happens when an investigation request arrives?

```text
Postman (Bearer prepaidToken or postpaidToken)
   -> BFF :8080 POST /api/v1/ai/investigate
   -> Feign AiClient -> AI Investigator :8083
   -> Validate the SAME customer JWT
   -> Feign GET Payment Proxy :8082 /internal/transactions/{transactionId}
      - Payment Proxy verifies JWT ownership; different user's transaction = 404
   -> Redact mobile number and omit PayPal credentials from model context
   -> Read synthetic payment troubleshooting runbooks
   -> DEMO: keyword retrieval + deterministic explanation; no LLM, no embeddings, no API usage
   -> OPENAI: real OpenAI embeddings -> Spring AI SimpleVectorStore similarity search (RAG)
   -> OPENAI: ChatClient prompt + two bounded @Tool read-only evidence methods -> LLM analysis
   -> Optional ELK read-only index lookup for transactionId (AI_ELK_ENABLED=true)
   -> JSON explanation, runbook sources and safe recommended checks
```

AI DOES NOT invoke PayPal capture, change the transaction status, write payment records, or perform BSS activation.

## Requirements

- Existing working Java 21, Maven, IntelliJ IDEA and Docker Desktop
- `user-engagement-service` on 8081, `payment-service` on 8082, `app-bff` on 8080
- The original MySQL containers and your existing records stay untouched
- SAME `JWT_SECRET` in the BFF, Payment Proxy, User Engagement and now AI Investigator
- For real AI, an **OpenAI API key** with API billing configured; ChatGPT Plus does not automatically provide API credit

## How to open in IntelliJ (Windows)

1. Back up your previous project directory.
2. Extract this NEW ZIP to a different directory so you cannot overwrite your working payment copy by accident.
3. IntelliJ > File > Open > select the root `pom.xml` or its containing directory.
4. Let Maven reload the reactor (now 4 modules).
5. Run the existing three apps exactly as before; payment environment variables stay unchanged (`PAYMENT_MODE=PAYPAL`, PayPal Sandbox seller Client ID/Secret on **payment-service** only).
6. Add a new Run Configuration for `dev.telecompay.ai.AiInvestigatorApplication`; set the SAME `JWT_SECRET`.
7. Start the AI app on 8083.
8. Do not run `docker compose down -v`, reset database volumes, delete transactions or create another PayPal checkout just to test AI.

### DEMO mode: no OpenAI key required

In AI run configuration use:

```text
JWT_SECRET=<your existing shared JWT_SECRET>
AI_MODE=DEMO
AI_ELK_ENABLED=false
```

Launch `AiInvestigatorApplication`, check:

```http
GET http://localhost:8083/actuator/health
```

Then import **postman/TelecomPay_Real_Sandbox_WITH_AI_Investigation.postman_collection.json** into Postman. It is your REAL Sandbox collection with 3 AI requests appended (no payments started by those requests). Or import **postman/TelecomPay_AI_Standalone.postman_collection.json** and set its variables manually.

If your Postman collection has `prepaidToken` and `prepaidTransactionId`, select `04 — AI Investigator` -> `Analyze prepaid transaction`.

```http
POST http://localhost:8080/api/v1/ai/investigate
Authorization: Bearer <your-current-prepaidToken>
Content-Type: application/json

{"transactionId":"cf53c63b-37f6-42dd-b378-549a5a304045",
 "question":"Why did this transaction stay PENDING after buyer approval?"}
```

Use the exact transaction ID already in your OWN transaction history; the sample above only works if the record is accessible to your JWT customer. The demo response includes `mode=DEMO` and an explanation grounded in the current local payment status, but does not call an LLM or verify PayPal.

For completed postpaid, use transaction `f72423be-6726-454c-a057-e46015626b24` if still owned by your logged-in postpaid JWT.

### Real LLM + RAG mode

Add **only to AI Investigator** Run Configuration:

```text
JWT_SECRET=<same JWT_SECRET>
AI_MODE=OPENAI
OPENAI_API_KEY=<your OpenAI API key>
AI_CHAT_MODEL=gpt-4.1-mini
AI_EMBEDDING_MODEL=text-embedding-3-small
AI_ELK_ENABLED=false
```

Restart only AI Investigator. The first request creates a `SimpleVectorStore` by embedding 6 fictional/runbook documents from `src/main/resources/knowledge`, stores vectors under `.ai-data/telecompay-vectors.json`, performs semantic retrieval and calls the LLM through Spring AI ChatClient. Subsequent requests load the cached vectors or use in-memory store; deleting the cache deliberately will re-embed (may incur API usage). Do not change the embedding model without clearing the cache. Provider rate limits, network outages or invalid API keys can produce upstream failures; do not interpret those as payment failures.

**Real RAG only runs in `AI_MODE=OPENAI`.** DEMO uses keyword matching instead and clearly marks its response mode.

### Optional ELK query

Your preexisting `docker-compose.elk.yml` exposes Elasticsearch on `localhost:9200`, Kibana on `localhost:5601`, and Filebeat forwards `logs/*.json` to index `telecompay-*`. When ELK is running, add AI environment variables:

```text
AI_ELK_ENABLED=true
AI_ELK_URL=http://localhost:9200
AI_ELK_INDEX=telecompay-*
```

The AI service searches only up to 5 recent lines matching the authorized transaction ID in the message field. Logs are treated as untrusted, truncated and scrubbed before becoming LLM context. If disabled, the response explicitly says so.

### Example AI response shape

```json
{
 "transactionId":"f72423be-6726-454c-a057-e46015626b24",
 "mode":"DEMO",
 "localPaymentStatus":"FULFILLED",
 "fulfillmentStatus":"DEMO_BILL_SETTLED",
 "paypalStatusIndependentlyVerified":false,
 "explanation":"Local MySQL shows FULFILLED ... simulated telecom fulfillment ...",
 "recommendedChecks":["Confirm local capture ID is present","Check corresponding PayPal capture status independently if needed"],
 "knowledgeSources":[{"source":"payment-lifecycle.md","text":"..."}],
 "logEvidence":["ELK lookup disabled ..."]
}
```

### Suggested learning checkpoints

1. Read `AiClient.java` + `AiController.java`: Feign + JWT integration.
2. Read `TransactionEvidence.java`: remove PII before passing data to a model.
3. Read `KnowledgeService.java`: embedding, vector index, semantic similarity search and source citations (real RAG).
4. Read `ReadOnlyEvidenceTools.java`: Spring AI `@Tool` function calling, tightly scoped to authorized evidence.
5. Read `IncidentInvestigator.java`: retrieval, guardrail prompt, model call, response.
6. Read `ElkEvidence.java`: optional safe read-only ELK query.
7. Run Postman with `FULFILLED`, `PENDING`, and unknown transaction ID scenarios.
8. Test access isolation: another customer's JWT must not see a different customer's transaction.

### Limits / production follow-ups

This is a learning integration, NOT a production incident agent. It doesn't read PayPal directly or automatically reconcile payments. The codebase retains the original simplified local JWT secret sharing and transaction capture concurrency; move to proper service auth, role scopes, audit controls, LLM monitoring, vector-store versioning, and real BSS integration before production use. Never paste secrets into Postman or provide real customer data to a third-party model.

### Run Maven tests

```powershell
mvn -pl ai-investigator test
mvn clean package
```

If using IntelliJ, Maven reload may be required to discover the new module. If BFF was already running, restart BFF after importing this ZIP, because its controller gained a new route.
