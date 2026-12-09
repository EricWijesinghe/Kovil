import type { Session } from "../api/types";

// Demo session, kept apart from demo.ts so the session provider stays small in production.

export const DEMO_SESSION: Session = {
  accessToken: "demo-token",
  refreshToken: "demo-refresh",
  me: { id: "u-demo", name: "Min-ji", locale: "ko", roles: ["CUSTOMER", "SELLER"] },
};
