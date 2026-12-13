/** Order list row actions (prototype c-orders). Each action opens a screen; detail screens re-check eligibility. */
export type OrderRowAction = "cancel" | "details" | "track" | "confirm" | "problem" | "refundDetails";

export interface OrderRowInput {
  readonly status: string;
  readonly preparing: boolean;
}

export function orderRowActions(o: OrderRowInput): OrderRowAction[] {
  switch (o.status) {
    case "PAID":
      // Once a seller is preparing, cancelling becomes a request made from the detail screen.
      return o.preparing ? ["details"] : ["cancel", "details"];
    case "PREPARING":
      return ["details"];
    case "SHIPPED":
    case "PARTIAL":
      return ["track", "details"];
    case "DELIVERED":
      return ["confirm", "problem"];
    case "CANCELLED":
    case "REFUNDED":
      return ["refundDetails"];
    default:
      return ["details"];
  }
}

/** Status label key for the row badge; a paid order a seller is packing reads "Preparing". */
export const orderRowStatusKey = (o: OrderRowInput): string =>
  o.status === "PAID" && o.preparing ? "order.filter.PREPARING" : `order.status.${o.status}`;
