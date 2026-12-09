import { SellerOrdersScreen } from "./SellerOrdersScreen";

/** Buyer cancel requests waiting for a decision (screen s-cancel-req). */
export default function SellerCancelRequests() {
  return <SellerOrdersScreen cancelRequestsOnly />;
}
