# Supported couriers and manual checks

## Seller guide: supported couriers

Enter the waybill with one of these couriers. The courier code is what the seller picks in the shipment form.

| Courier | Code |
| --- | --- |
| CJ대한통운 | CJ_LOGISTICS |
| 한진 | HANJIN |
| 롯데 | LOTTE |
| 우체국 | EPOST |
| 로젠 | LOGEN |
| 경동택배 | KDEXP |
| 대신택배 | DAESIN |
| 일양로지스 | ILYANG |

Only these couriers are accepted in the shipment form. Any other courier needs the manual check below.

## Admin: manual check for other couriers

1. A seller ships with a courier outside the list above. Tracking does not update automatically.
2. Open the order in the admin console and confirm the waybill on the courier's own site.
3. Record the outcome on the order (delivered or not, and date) before the purchase-confirmation timer runs out.
4. If a courier is requested often, add its code to `CarrierCode` and the `shipment_carrier_code_check` constraint in a new migration.
