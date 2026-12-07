import { createContext, createElement, useContext, useEffect, useSyncExternalStore } from "react";
import type { ReactNode } from "react";
import type { LiveClient, PublicConfigDoc } from "./client";

const LiveContext = createContext<LiveClient | null>(null);

const NOOP_SUBSCRIBE = (): (() => void) => () => undefined;
const NO_DOC = (): PublicConfigDoc | null => null;

export function LiveProvider(props: { client: LiveClient; children?: ReactNode }): ReactNode {
  const { client, children } = props;
  useEffect(() => {
    client.start();
    return () => client.stop();
  }, [client]);
  return createElement(LiveContext.Provider, { value: client }, children);
}

function useLiveDoc(): PublicConfigDoc | null {
  const client = useContext(LiveContext);
  return useSyncExternalStore(
    client ? client.subscribe : NOOP_SUBSCRIBE,
    client ? client.getSnapshot : NO_DOC,
    NO_DOC,
  );
}

/** Reads one public setting. Returns fallback until the first document arrives or if unset. */
export function useSetting<T>(key: string, fallback: T): T {
  const doc = useLiveDoc();
  if (!doc || !(key in doc.settings)) return fallback;
  return doc.settings[key] as T;
}

/** Reads one feature flag. Unknown or not-yet-loaded flags return the fallback. */
export function useFlag(key: string, fallback = false): boolean {
  const doc = useLiveDoc();
  return doc?.flags[key] ?? fallback;
}

/** The whole capability map (flag key to enabled). Same object identity until the doc changes. */
export function useCapabilities(): Readonly<Record<string, boolean>> {
  const doc = useLiveDoc();
  return doc?.flags ?? EMPTY_CAPABILITIES;
}

const EMPTY_CAPABILITIES: Readonly<Record<string, boolean>> = Object.freeze({});
