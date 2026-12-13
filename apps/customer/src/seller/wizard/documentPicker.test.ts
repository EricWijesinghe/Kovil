import { beforeEach, describe, expect, it, vi } from "vitest";
import { DOCUMENT_TYPES, MAX_DOCUMENT_BYTES, PICK_DOCUMENT, documentProblem } from "./documentPicker";

const picker = vi.hoisted(() => ({ getDocumentAsync: vi.fn() }));
vi.mock("expo-document-picker", () => picker);

describe("documentProblem", () => {
  it("accepts a PDF or an image under the size cap", () => {
    for (const mimeType of DOCUMENT_TYPES) {
      expect(documentProblem({ uri: "u", name: "n", mimeType, size: 1 })).toBeNull();
    }
  });

  it("refuses an unsupported type", () => {
    expect(documentProblem({ uri: "u", name: "a.docx", mimeType: "application/msword", size: 1 })).toBe("type");
  });

  it("refuses a file over the server's 20 MB document cap", () => {
    expect(documentProblem({ uri: "u", name: "a.pdf", mimeType: "application/pdf", size: MAX_DOCUMENT_BYTES + 1 })).toBe("size");
  });
});

describe("PICK_DOCUMENT", () => {
  beforeEach(() => picker.getDocumentAsync.mockReset());

  it("opens the system picker for PDF and images only, one file, without base64", async () => {
    picker.getDocumentAsync.mockResolvedValue({ canceled: true, assets: null });
    expect(await PICK_DOCUMENT()).toBeNull();
    expect(picker.getDocumentAsync).toHaveBeenCalledWith({
      type: [...DOCUMENT_TYPES],
      multiple: false,
      copyToCacheDirectory: true,
      base64: false,
    });
  });

  it("maps the picked asset to an upload file", async () => {
    picker.getDocumentAsync.mockResolvedValue({
      canceled: false,
      assets: [{ uri: "file:///biz.pdf", name: "biz.pdf", mimeType: "application/pdf", size: 4096 }],
    });
    expect(await PICK_DOCUMENT()).toEqual({ uri: "file:///biz.pdf", name: "biz.pdf", mimeType: "application/pdf", size: 4096 });
  });

  it("infers a PDF type from the name when the platform gives none", async () => {
    picker.getDocumentAsync.mockResolvedValue({
      canceled: false,
      assets: [{ uri: "file:///x", name: "Scan.PDF", size: 10 }],
    });
    expect((await PICK_DOCUMENT())?.mimeType).toBe("application/pdf");
  });

  it("throws when the size is unknown, since the upload contract needs exact bytes", async () => {
    picker.getDocumentAsync.mockResolvedValue({ canceled: false, assets: [{ uri: "file:///x", name: "a.pdf" }] });
    await expect(PICK_DOCUMENT()).rejects.toThrow("document size unknown");
  });
});
