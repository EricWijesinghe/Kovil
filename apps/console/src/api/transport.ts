import { createDemoFetch } from "../demo/demoFetch";

/** Every console request goes through here. Demo builds (VITE_DEMO=1) answer from fixtures; others use the network. */
export const transport: typeof fetch = __DEMO__ ? createDemoFetch() : fetch;
