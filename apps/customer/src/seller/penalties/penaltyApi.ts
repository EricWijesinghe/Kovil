import { apiRequest } from "../../api/client";
import { USE_MOCK } from "../../api/config";

// Mirrors PenaltyDtos.StatusView (penalties module, GET /v1/seller/penalties).
export type PenaltyKind = "RESPONSE_DELAY" | "SOLD_OUT_RATE";

export interface PenaltyWarning {
  kind: PenaltyKind;
  issuedAt: string;
}

export interface PenaltyStatus {
  restricted: boolean;
  restrictedUntil: string | null;
  warningsTowardNext: number;
  threshold: number;
  warnings: PenaltyWarning[];
}

const NO_PENALTY: PenaltyStatus = {
  restricted: false,
  restrictedUntil: null,
  warningsTowardNext: 0,
  threshold: 3,
  warnings: [],
};

/** shortcut: mock mode reports no warnings, matching the other seller screens. */
export const getPenaltyStatus = (token: string): Promise<PenaltyStatus> =>
  USE_MOCK
    ? Promise.resolve(NO_PENALTY)
    : apiRequest<PenaltyStatus>("/v1/seller/penalties", { token });
