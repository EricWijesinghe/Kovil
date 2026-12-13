import { describe, expect, it } from "vitest";
import { classifyOrderQuery, toOrderSearch, validateOrderSearch } from "./orderSearchRules";

const MEMBER = "0b8e1c2a-7f3d-4a6b-9c1e-2d3f4a5b6c7d";

describe("validateOrderSearch", () => {
  it("accepts blank fields, which are not searched", () => {
    expect(validateOrderSearch({})).toEqual({});
  });

  it("accepts real order, tracking, seller and member formats", () => {
    expect(
      validateOrderSearch({ orderNo: "20261208-0001", trackingNo: "2433 9901 2210", sellerId: "42", buyerId: MEMBER }),
    ).toEqual({});
  });

  it("flags a too short order number and a tracking number with symbols", () => {
    const errors = validateOrderSearch({ orderNo: "12", trackingNo: "1234;DROP" });
    expect(errors).toEqual({ orderNo: true, trackingNo: true });
  });

  it("flags a non-numeric seller id and a malformed member id", () => {
    expect(validateOrderSearch({ sellerId: "abc", buyerId: "M-88213" })).toEqual({ sellerId: true, buyerId: true });
  });
});

describe("toOrderSearch", () => {
  it("drops blank fields and trims the rest", () => {
    expect(toOrderSearch({ orderNo: " 20261208-0001 ", trackingNo: "  ", sellerId: "" })).toEqual({ orderNo: "20261208-0001" });
  });
});

describe("classifyOrderQuery", () => {
  it("routes one search term to the matching filter", () => {
    expect(classifyOrderQuery("kv-20261208-000001")).toEqual({ orderNo: "KV-20261208-000001" });
    expect(classifyOrderQuery("20261208-0001")).toEqual({ orderNo: "20261208-0001" });
    expect(classifyOrderQuery("0196f000-0000-7000-8000-00000000c013")).toEqual({ buyerId: "0196f000-0000-7000-8000-00000000c013" });
    expect(classifyOrderQuery("42")).toEqual({ sellerId: "42" });
    expect(classifyOrderQuery("512003318842")).toEqual({ trackingNo: "512003318842" });
    expect(classifyOrderQuery("2433 9901 2210")).toEqual({ trackingNo: "243399012210" });
    expect(classifyOrderQuery("  ")).toEqual({});
  });
});
