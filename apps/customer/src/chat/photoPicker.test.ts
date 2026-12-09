import { describe, expect, it } from "vitest";
import { pickedFileOf } from "./photoPicker";

describe("pickedFileOf", () => {
  it("maps a browser file to the upload shape", () => {
    expect(pickedFileOf({ name: "a.jpg", type: "image/jpeg", size: 3 }, "blob:x")).toEqual({
      uri: "blob:x", name: "a.jpg", mimeType: "image/jpeg", size: 3,
    });
  });
});
