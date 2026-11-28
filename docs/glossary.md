# Glossary

Words used in the architecture and the specs. Payment terms are the ones a core-banking or switch team would use. The simulators follow the public standards, not a bank's private spec.

| Term | Meaning |
|------|---------|
| Available balance | Ledger balance minus the sum of open holds. This is what a new payment may spend. |
| Capture | Close a hold by posting the journal entry. The money has moved. |
| Clearing account | An internal account that stands for money in flight with a switch. An outbound transfer credits this account and debits the customer. |
| Client | A registered application (`mobile-app`, `postman`). It is not a user and it does not get its own user token. |
| Correlation id | An id carried across HTTP and Kafka so one payment can be traced. In our code it is a `ScopedValue`, copied into the log context. |
| Hold | A reservation against available balance. The ledger balance does not change until the hold is captured. |
| Idempotency key | A client-supplied key. Repeating the same transfer request returns the original payment. |
| Journal entry | One balanced movement: debit lines and credit lines that sum to the same amount. Journal tables are append-only. A correction is a new reversing entry. |
| Ledger balance | The posted position of an account. Holds do not change it. |
| Outbox | A row written in the same database transaction as the state change, later published to Kafka. |
| Pivot step | The saga step after which we cannot simply undo. Submitting to the switch is the pivot: a missing answer means the outcome is unknown. |
| Rail | One path to the outside world. This project has three simulated rails: Napas, Citad, and VNPay. |
| Release | Cancel a hold because the payment will not be posted. Available balance returns. |
| Saga | A sequence of local transactions across services, with a defined compensation when a later step fails. This project uses an orchestrated saga owned by `payment-service`. |
| Scope | A permission carried in the token, such as `payments:write` or `integration:inquiry`. |
| Service token | A token obtained with client credentials, used when one service calls another. It has no user claims. |
| STAN | Systems trace audit number. In ISO 8583, part of how a request is matched with its response. |
| RRN | Retrieval reference number. The other half of ISO 8583 correlation, and the id used on a reversal. |
| `pacs.008` | ISO 20022 customer credit transfer. The Citad rail sends this. |
| `pacs.002` | ISO 20022 payment status report. The Citad simulator replies with this. |
| `pacs.028` | ISO 20022 status request, used when the outcome of a Citad transfer is unknown. |
| `0200` / `0210` | ISO 8583 financial request and response. |
| `0420` / `0430` | ISO 8583 reversal request and response, sent when a Napas response was lost. |
| Unknown outcome | The switch was asked to move money and did not give an answer in time. The hold stays until an inquiry or a reversal settles it. |
