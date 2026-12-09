# Known gaps without a definition

Gaps where the spec or the data model does not yet define the figure. No issue exists yet and nothing is implemented for them. Companion to gap-analysis.md (which lists A-DASH-01).

| ID | Size | Gap | Issue | Spec / design ref |
|---|---|---|---|---|
| A-SELL-01 | S | Seller screen tab counts (입점 심사 2, 판매 중 186, 노출 제한 3, 정지 1): no count endpoint for applications or sellers by status | none (needs count endpoints) | design-screens a-sellers (prototype tabs) |
| A-SELL-02 | M | Seller screen 노출 제한 and 정지 tabs: the admin seller API does not list restriction or suspension state | none (needs sanction-status list) | design-screens a-sellers; a-seller-sanction |
| A-SELL-03 | S | Application list column 솔루션 (store solution, e.g. 사방넷 or none): no field in the application or seller data model | none (needs product decision) | design-screens a-sellers |
