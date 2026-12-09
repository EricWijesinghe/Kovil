import { ApiError } from "./client";
import { API_BASE_URL, DEMO } from "./config";

export interface BulkRowError {
  row: number;
  field: string;
  message: string;
}

/** Mirrors BulkUploadResult: nothing is created unless errors is empty. */
export interface BulkUploadResult {
  created: string[];
  errors: BulkRowError[];
}

const XLSX_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

export async function downloadBulkTemplate(token: string): Promise<Blob> {
  if (DEMO) return new Blob([], { type: XLSX_TYPE });
  const res = await fetch(`${API_BASE_URL}/v1/seller/products/bulk/template`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!res.ok) throw new ApiError(res.status, "UNKNOWN");
  return res.blob();
}

/** 201 (created) and 422 (row errors) both carry a BulkUploadResult body. */
export async function uploadBulkFile(file: Blob, token: string): Promise<BulkUploadResult> {
  if (DEMO) return { created: [], errors: [] };
  const form = new FormData();
  form.append("file", file, "products.xlsx");
  const res = await fetch(`${API_BASE_URL}/v1/seller/products/bulk`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}` },
    body: form,
  });
  if (res.status === 201 || res.status === 422) return (await res.json()) as BulkUploadResult;
  const problem = (await res.json().catch(() => ({}))) as { code?: unknown };
  throw new ApiError(res.status, typeof problem.code === "string" ? problem.code : "UNKNOWN");
}
