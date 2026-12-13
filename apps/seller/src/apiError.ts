/** RFC 9457 problem details; `code` is the stable machine identifier. Kept apart from api.ts so pure rules do not load config. */
export class SellerApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    /** Problem `detail`; for AUTO_CHECK_FAILED it lists the failing rules. */
    readonly detail: string = "",
  ) {
    super(code);
    this.name = "SellerApiError";
  }
}
