import { beforeEach, describe, expect, it, vi } from "vitest";

const apiRequest = vi.hoisted(() => vi.fn());
vi.mock("./client", () => ({ apiRequest }));

import { getNotice, listNotices } from "./notices";

describe("notices api", () => {
  beforeEach(() => {
    apiRequest.mockReset();
    apiRequest.mockResolvedValue(undefined);
  });

  it("lists with the bearer token and a 20-item limit", async () => {
    await listNotices("tok");
    expect(apiRequest).toHaveBeenCalledWith("/v1/notices?limit=20", { token: "tok" });
  });

  it("encodes the notice id in the path", async () => {
    await getNotice("tok", "a/b");
    expect(apiRequest).toHaveBeenCalledWith("/v1/notices/a%2Fb", { token: "tok" });
  });
});
