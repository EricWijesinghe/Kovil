# PG contract checklist

Source: improvement report 2026-12-09, items 관-04 and 관-05 (decision 6). Confirm before launch. Owner signs off; no purchase or signature without owner approval (ADR-045).

Context: fraud detection is delegated to the payment gateway (관-04). Chargebacks are handled as they come (관-05). Overseas card share may be large, so chargeback loss can fall on Kovil.

## Must confirm in the contract

- [ ] **Overseas card 3DS:** 3-D Secure authentication applies to overseas cards, and the fallback when 3DS fails is documented.
- [ ] **Chargeback notice:** the method (portal, email, API) and timing by which the gateway notifies Kovil.
- [ ] **Rebuttal deadline:** the number of days Kovil has to respond to a chargeback, and the evidence accepted.
- [ ] **Loss bearer:** who pays the chargeback amount (Kovil or seller), and any per-case or monthly cap.
- [ ] **Fraud screening:** what the gateway screens for, and whether Kovil can set its own rules.

## Record

- Gateway name and contract version:
- Date confirmed:
- Owner sign-off (initials or link):
- Open questions:
