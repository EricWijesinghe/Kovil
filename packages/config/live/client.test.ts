import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { createLiveClient } from "./client";
import type { EventSourceLike, PublicConfigDoc } from "./client";

const BASE = "https://api.example.test";

class FakeStream implements EventSourceLike {
  readyState = 0;
  onopen: ((ev: unknown) => void) | null = null;
  onerror: ((ev: unknown) => void) | null = null;
  private listeners: Array<(ev: { data: string }) => void> = [];
  closed = false;
  addEventListener(_type: "config", listener: (ev: { data: string }) => void): void {
    this.listeners.push(listener);
  }
  close(): void {
    this.closed = true;
    this.readyState = 2;
  }
  open(): void {
    this.readyState = 1;
    this.onopen?.({});
  }
  fail(): void {
    this.onerror?.({});
  }
  emitConfig(): void {
    for (const listener of this.listeners) listener({ data: "{}" });
  }
}

function docResponse(version: number, etag: string): Response {
  const doc: PublicConfigDoc = { version, settings: { "home.heroMessage": `v${version}` }, flags: {} };
  return new Response(JSON.stringify(doc), { status: 200, headers: { ETag: etag } });
}

describe("createLiveClient", () => {
  let fetchMock: ReturnType<typeof vi.fn>;
  let streams: FakeStream[];

  beforeEach(() => {
    vi.useFakeTimers();
    streams = [];
    fetchMock = vi.fn(async () => docResponse(1, '"e1"'));
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  const build = (overrides: { stream?: boolean } = {}) =>
    createLiveClient({
      baseUrl: BASE,
      fetch: fetchMock as unknown as typeof fetch,
      createEventSource:
        overrides.stream === false
          ? null
          : () => {
              const s = new FakeStream();
              streams.push(s);
              return s;
            },
      pollIntervalMs: 30_000,
      maxStreamFailures: 3,
      streamRetryEveryPolls: 5,
    });

  it("fetches the public doc on start and exposes it as snapshot", async () => {
    const client = build();

    client.start();
    await vi.advanceTimersByTimeAsync(0);

    expect(client.getSnapshot()?.version).toBe(1);
    expect(fetchMock).toHaveBeenCalledWith(`${BASE}/v1/config/public?audience=customer`, { headers: {} });
  });

  it("refetches when a config event arrives on the stream", async () => {
    const client = build();
    client.start();
    await vi.advanceTimersByTimeAsync(0);
    streams[0]!.open();
    fetchMock.mockResolvedValueOnce(docResponse(2, '"e2"'));

    streams[0]!.emitConfig();
    await vi.advanceTimersByTimeAsync(0);

    expect(client.getSnapshot()?.version).toBe(2);
    expect(client.getMode()).toBe("stream");
  });

  it("falls back to 30 s polling after repeated stream failures", async () => {
    const client = build();
    client.start();
    await vi.advanceTimersByTimeAsync(0);
    const stream = streams[0]!;

    stream.fail();
    stream.fail();
    expect(client.getMode()).toBe("idle");
    stream.fail();

    expect(stream.closed).toBe(true);
    expect(client.getMode()).toBe("polling");
    fetchMock.mockClear();
    await vi.advanceTimersByTimeAsync(30_000);
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it("reopens the stream after the retry window and stops polling on open", async () => {
    const client = build();
    client.start();
    await vi.advanceTimersByTimeAsync(0);
    const first = streams[0]!;
    first.readyState = 2;
    first.fail();
    expect(client.getMode()).toBe("polling");

    await vi.advanceTimersByTimeAsync(30_000 * 5);
    expect(streams).toHaveLength(2);

    streams[1]!.open();
    fetchMock.mockClear();
    await vi.advanceTimersByTimeAsync(90_000);
    expect(client.getMode()).toBe("stream");
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("keeps the last snapshot when a poll fails", async () => {
    const client = build({ stream: false });
    client.start();
    await vi.advanceTimersByTimeAsync(0);
    fetchMock.mockRejectedValueOnce(new Error("offline"));

    await vi.advanceTimersByTimeAsync(30_000);

    expect(client.getSnapshot()?.version).toBe(1);
    expect(client.getMode()).toBe("polling");
  });

  it("uses ETag so an unchanged doc is a 304 and does not notify", async () => {
    const client = build({ stream: false });
    const listener = vi.fn();
    client.subscribe(listener);
    client.start();
    await vi.advanceTimersByTimeAsync(0);
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 304 }));

    await client.refresh();

    expect(fetchMock).toHaveBeenLastCalledWith(expect.any(String), { headers: { "If-None-Match": '"e1"' } });
    expect(listener).toHaveBeenCalledTimes(1);
  });
});
