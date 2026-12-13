import { createContext, createElement, useContext, useEffect, useSyncExternalStore } from "react";
import type { ReactNode } from "react";
import { DEFAULT_APP_CONFIG } from "./client";
import type { AppConfig, AppConfigClient } from "./client";

const AppConfigContext = createContext<AppConfigClient | null>(null);
const NOOP_SUBSCRIBE = (): (() => void) => () => undefined;
const DEFAULTS = (): AppConfig => DEFAULT_APP_CONFIG;

/** Loads app-config once on mount; children render immediately with stored or bundled values. */
export function AppConfigProvider(props: { client: AppConfigClient; children?: ReactNode }): ReactNode {
  const { client, children } = props;
  useEffect(() => {
    void client.load();
  }, [client]);
  return createElement(AppConfigContext.Provider, { value: client }, children);
}

/** Current app-config: bundled defaults until a stored or fresh copy arrives. */
export function useAppConfig(): AppConfig {
  const client = useContext(AppConfigContext);
  return useSyncExternalStore(client ? client.subscribe : NOOP_SUBSCRIBE, client ? client.getSnapshot : DEFAULTS, DEFAULTS);
}
