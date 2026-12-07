import { Screen } from "@kovil/ui";
import { CouponWallet } from "../../src/coupons/CouponWallet";
import { useSession } from "../../src/session/SessionProvider";

/** Coupon wallet: owned coupons and code entry. */
export default function CouponsScreen() {
  const { token } = useSession();
  return <Screen>{token ? <CouponWallet token={token} /> : null}</Screen>;
}
