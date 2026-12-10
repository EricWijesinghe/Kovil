/**
 * Live config client. Reads the public document, follows epoch events over SSE and falls back to
 * polling when the stream fails. Dependency-free so web, console and React Native can share it.
 */

export type LiveAudience = "customer" | "console";

export interface PublicConfigDoc {
  readonly version: number;
  readonly settings: Readonly<Record<string, unknown>>;
  readonly flags: Readonly<Record<string, boolean>>;
  /** Public Cloudflare Turnstile site key; null when unset (the secret stays server side). */
  readonly turnstileSiteKey?: string | null;
}

export interface LiveEvent {
  readonly key: string;
  readonly version: number;
}

/** The subset of the browser EventSource API this client uses. */
export interface EventSourceLike {
  readyState: number;
  onopen: ((ev: unknown) => void) | null;
  onerror: ((ev: unknown) => void) | null;
  addEventListener(type: "config", listener: (ev: { data: string }) => void): void;
  close(): void;
}

export type EventSourceFactory = (url: string) => EventSourceLike;

export type LiveMode = "idle" | "stream" | "polling";

export interface LiveClientOptions {
  readonly baseUrl: string;
  readonly audience?: LiveAudience;
  readonly fetch?: typeof fetch;
  /** Omit or return null to run polling only (for example React Native without EventSource). */
  readonly createEventSource?: EventSourceFactory | null;
  readonly pollIntervalMs?: number;
  readonly maxStreamFailures?: number;
  /** Polls between attempts to re-open a failed stream while in polling mode. */
  readonly streamRetryEveryPolls?: number;
}

export interface LiveClient {
  getSnapshot(): PublicConfigDoc | null;
  getMode(): LiveMode;
  subscribe(listener: () => void): () => void;
  start(): void;
  stop(): void;
  refresh(): Promise<void>;
}

export const DEFAULT_POLL_MS = 30_000;
export const DEFAULT_MAX_STREAM_FAILURES = 3;
export const DEFAULT_STREAM_RETRY_EVERY_POLLS = 5;

const EVENT_SOURCE_CLOSED = 2;

export function createLiveClient(options: LiveClientOptions): LiveClient {
  const audience = options.audience ?? "customer";
  const doFetch = options.fetch ?? globalThis.fetch.bind(globalThis);
  const pollMs = options.pollIntervalMs ?? DEFAULT_POLL_MS;
  const maxFailures = options.maxStreamFailures ?? DEFAULT_MAX_STREAM_FAILURES;
  const retryEvery = options.streamRetryEveryPolls ?? DEFAULT_STREAM_RETRY_EVERY_POLLS;
  const docUrl = `${options.baseUrl}/v1/config/public?audience=${audience}`;
  const streamUrl = `${options.baseUrl}/v1/config/stream?audience=${audience}`;

  const listeners = new Set<() => void>();
  let snapshot: PublicConfigDoc | null = null;
  let etag: string | null = null;
  let mode: LiveMode = "idle";
  let started = false;
  let stream: EventSourceLike | null = null;
  let streamFailures = 0;
  let pollTimer: ReturnType<typeof setInterval> | null = null;
  let pollsSinceStreamAttempt = 0;

  const notify = (): void => {
    for (const listener of listeners) listener();
  };

  const setMode = (next: LiveMode): void => {
    if (mode !== next) {
      mode = next;
      notify();
    }
  };

  async function refresh(): Promise<void> {
    const headers: Record<string, string> = {};
    if (etag) headers["If-None-Match"] = etag;
    const response = await doFetch(docUrl, { headers });
    if (response.status === 304) return;
    if (!response.ok) throw new Error(`config fetch failed: ${response.status}`);
    const doc = (await response.json()) as PublicConfigDoc;
    etag = response.headers.get("ETag");
    if (!snapshot || snapshot.version !== doc.version) {
      snapshot = doc;
      notify();
    }
  }

  /** Errors keep the last good snapshot; the next tick or event retries. */
  const safeRefresh = (): void => {
    refresh().catch(() => undefined);
  };

  function stopPolling(): void {
    if (pollTimer !== null) {
      clearInterval(pollTimer);
      pollTimer = null;
    }
  }

  function startPolling(): void {
    if (pollTimer !== null) return;
    setMode("polling");
    pollsSinceStreamAttempt = 0;
    pollTimer = setInterval(() => {
      safeRefresh();
      pollsSinceStreamAttempt += 1;
      if (options.createEventSource && pollsSinceStreamAttempt >= retryEvery) {
        pollsSinceStreamAttempt = 0;
        openStream();
      }
    }, pollMs);
  }

  function onStreamFailure(): void {
    streamFailures += 1;
    if (streamFailures < maxFailures && stream?.readyState !== EVENT_SOURCE_CLOSED) return;
    stream?.close();
    stream = null;
    startPolling();
  }

  function openStream(): void {
    if (!options.createEventSource || stream) return;
    const source = options.createEventSource(streamUrl);
    stream = source;
    source.onopen = () => {
      streamFailures = 0;
      stopPolling();
      setMode("stream");
      safeRefresh(); // catch up on anything missed while disconnected
    };
    source.addEventListener("config", () => safeRefresh());
    source.onerror = () => onStreamFailure();
  }

  return {
    getSnapshot: () => snapshot,
    getMode: () => mode,
    subscribe(listener) {
      listeners.add(listener);
      return () => {
        listeners.delete(listener);
      };
    },
    start() {
      if (started) return;
      started = true;
      safeRefresh();
      if (options.createEventSource) {
        openStream();
      } else {
        startPolling();
      }
    },
    stop() {
      started = false;
      stopPolling();
      stream?.close();
      stream = null;
      setMode("idle");
    },
    refresh,
  };
}
