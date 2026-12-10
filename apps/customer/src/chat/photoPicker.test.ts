import { beforeEach, describe, expect, it, vi } from "vitest";
import { PICK_PHOTOS } from "./photoPicker";

const picker = vi.hoisted(() => ({
  requestMediaLibraryPermissionsAsync: vi.fn(),
  launchImageLibraryAsync: vi.fn(),
}));
vi.mock("expo-image-picker", () => picker);

describe("PICK_PHOTOS", () => {
  beforeEach(() => {
    picker.requestMediaLibraryPermissionsAsync.mockReset();
    picker.launchImageLibraryAsync.mockReset();
  });

  it("returns nothing and never opens the library when no slot is left", async () => {
    expect(await PICK_PHOTOS(0)).toEqual([]);
    expect(picker.requestMediaLibraryPermissionsAsync).not.toHaveBeenCalled();
  });

  it("returns nothing when the library permission is denied", async () => {
    picker.requestMediaLibraryPermissionsAsync.mockResolvedValue({ granted: false });
    expect(await PICK_PHOTOS(3)).toEqual([]);
    expect(picker.launchImageLibraryAsync).not.toHaveBeenCalled();
  });

  it("returns nothing when the user cancels", async () => {
    picker.requestMediaLibraryPermissionsAsync.mockResolvedValue({ granted: true });
    picker.launchImageLibraryAsync.mockResolvedValue({ canceled: true, assets: null });
    expect(await PICK_PHOTOS(3)).toEqual([]);
  });

  it("maps picked assets to upload files and caps the selection at the slots left", async () => {
    picker.requestMediaLibraryPermissionsAsync.mockResolvedValue({ granted: true });
    picker.launchImageLibraryAsync.mockResolvedValue({
      canceled: false,
      assets: [
        { uri: "file:///a.jpg", fileName: "a.jpg", mimeType: "image/jpeg", fileSize: 1200 },
        { uri: "file:///b.png", fileName: null, mimeType: null, fileSize: 900 },
      ],
    });

    const files = await PICK_PHOTOS(2);

    expect(picker.launchImageLibraryAsync).toHaveBeenCalledWith(
      expect.objectContaining({ mediaTypes: ["images"], allowsMultipleSelection: true, selectionLimit: 2 }),
    );
    expect(files).toEqual([
      { uri: "file:///a.jpg", name: "a.jpg", mimeType: "image/jpeg", size: 1200 },
      { uri: "file:///b.png", name: "photo-2.jpg", mimeType: "image/jpeg", size: 900 },
    ]);
  });

  it("fails loudly when the picker does not report a size", async () => {
    picker.requestMediaLibraryPermissionsAsync.mockResolvedValue({ granted: true });
    picker.launchImageLibraryAsync.mockResolvedValue({
      canceled: false,
      assets: [{ uri: "file:///c.jpg", fileName: "c.jpg", mimeType: "image/jpeg" }],
    });
    await expect(PICK_PHOTOS(1)).rejects.toThrow("photo size unknown");
  });
});
