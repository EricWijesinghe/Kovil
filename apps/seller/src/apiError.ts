/** RFC 9457 problem details; `code` is the stable machine identifier. Kept apart from api.ts so pure rules do not load config. */
export class SellerApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
  ) {
    super(code);
    this.name = "SellerApiError";
  }
}
