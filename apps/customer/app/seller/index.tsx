import { Redirect } from "expo-router";

/**
 * /seller home: the dashboard for now. A static redirect, not a lazy screen importing the nav model, so the
 * seller nav strings stay in the seller layout chunk and out of the shared web chunk (check-web-bundle-budget).
 */
export default function SellerHome() {
  return <Redirect href="/seller/dashboard" />;
}
