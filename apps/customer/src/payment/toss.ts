import type { TossClientParams } from "../api/commerceTypes";
import { appLive } from "../config/live";
import { pickTossClientKey, TOSS_CLIENT_KEY_SETTING } from "./clientKey";
import { DEFAULT_PAY_SELECTION, type PaySelection } from "./methods";

// shortcut: web only. Native needs a WebView (react-native-webview is not installed; no installs this phase), so native throws NATIVE_UNSUPPORTED.
// Toss v2 standard SDK loaded by script tag, no npm dependency. Toss facts UNVERIFIED in repo docs: SDK URL, TossPayments() global, requestPayment shape, method codes (VIRTUAL_ACCOUNT, EASY_PAY + easyPay.provider).
const SDK_URL = "https://js.tosspayments.com/v2/standard";
const BUILD_CLIENT_KEY = process.env.EXPO_PUBLIC_TOSS_CLIENT_KEY ?? "";

interface TossPaymentsSdk {
  payment: (opts: { customerKey: string }) => { requestPayment: (req: Record<string, unknown>) => Promise<void> };
}
type TossFactory = (clientKey: string) => TossPaymentsSdk;

let loading: Promise<TossFactory> | undefined;

function loadSdk(): Promise<TossFactory> {
  if (loading) return loading;
  loading = new Promise<TossFactory>((resolve, reject) => {
    const scope = globalThis as unknown as { TossPayments?: TossFactory };
    if (scope.TossPayments) return resolve(scope.TossPayments);
    const script = document.createElement("script");
    script.src = SDK_URL;
    script.async = true;
    script.onload = () => (scope.TossPayments ? resolve(scope.TossPayments) : reject(new Error("TOSS_SDK_MISSING")));
    script.onerror = () => {
      loading = undefined;
      reject(new Error("TOSS_SDK_LOAD_FAILED"));
    };
    document.head.appendChild(script);
  });
  return loading;
}

/** Refreshes the public config, then reads the key. A fetch failure falls back to the build key. */
async function runtimeClientKey(): Promise<unknown> {
  await appLive.refresh().catch(() => undefined);
  return appLive.getSnapshot()?.settings[TOSS_CLIENT_KEY_SETTING];
}

/** Opens the Toss card widget for a server-issued checkout. Amount is the server amount, never a client figure. */
export async function requestTossPayment(
  p: TossClientParams,
  platformOs: string,
  selection: PaySelection = DEFAULT_PAY_SELECTION,
): Promise<void> {
  if (platformOs !== "web") throw new Error("NATIVE_UNSUPPORTED");
  const clientKey = pickTossClientKey(await runtimeClientKey(), BUILD_CLIENT_KEY, p.clientKey);
  const factory = await loadSdk();
  await factory(clientKey)
    .payment({ customerKey: p.customerKey })
    .requestPayment({
      method: selection.method,
      ...(selection.method === "EASY_PAY" ? { easyPay: { provider: selection.provider } } : {}),
      amount: { currency: "KRW", value: p.amount },
      orderId: p.orderId,
      orderName: p.orderName,
      successUrl: p.successUrl,
      failUrl: p.failUrl,
    });
}
