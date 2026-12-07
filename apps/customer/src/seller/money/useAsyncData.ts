import { useCallback, useEffect, useState } from "react";

export type AsyncState<T> = { status: "loading" } | { status: "error" } | { status: "ready"; data: T };

/** Loads once per token and exposes a reload for retry. Skips the fetch until a token exists. */
export function useAsyncData<T>(fetcher: ((token: string) => Promise<T>) | null, token: string | undefined) {
  const [state, setState] = useState<AsyncState<T>>({ status: "loading" });

  const load = useCallback(() => {
    if (!token || !fetcher) return;
    setState({ status: "loading" });
    fetcher(token).then(
      (data) => setState({ status: "ready", data }),
      () => setState({ status: "error" }),
    );
  }, [fetcher, token]);

  useEffect(load, [load]);
  return { state, reload: load };
}
