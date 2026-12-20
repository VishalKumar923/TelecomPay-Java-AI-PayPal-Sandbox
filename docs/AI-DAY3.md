# Day 3: Add Spring AI + RAG to this lab

Keep the payment flow working before adding AI. Your AI tool should not perform capture, change status, or expose secrets.

1. Add an `ai-investigator` Spring Boot service on :8083 using Spring AI ChatClient and one LLM provider (API key supplied by environment).
2. Use `SimpleVectorStore` initially: index five synthetic runbooks (payment states, PayPal errors, transaction mapping, idempotency, telecom fulfillment). Store embeddings locally.
3. Add two **read-only tools**: `getTransaction(transactionId)` through a scoped backend endpoint; `getLogs(correlationId)` through a constrained Elastic search client. Authorize both by JWT customer ownership. Never allow free-form SQL or arbitrary Elasticsearch queries from the LLM.
4. Prompt: 'Cite retrieved evidence, separate observed facts from hypotheses, give confidence and next action, avoid asserting captured payment without PayPal evidence.'
5. Return a JSON schema: `{transactionId, observedFacts, hypotheses, evidenceIds, recommendedActions, uncertainty}`.
6. Simulate two incidents: INITIATED + PayPal timeout and CAPTURED + DEMO fulfillment failure. Ensure the LLM does not hallucinate a successful charge.
7. Evaluate with 5 expected-answer test cases. Log token usage and redact msisdn, email, payer data.

Read official docs: https://docs.spring.io/spring-ai/reference/

**Advanced later:** payment webhook verification, reconciliation scheduler, Kafka outbox, Redis and multi-agent architecture.


**Implemented in this edition:** see `../README_AI_DAY3_IMPLEMENTATION.md` and the `../ai-investigator/` module. The older plan above may describe future work that is now available.
