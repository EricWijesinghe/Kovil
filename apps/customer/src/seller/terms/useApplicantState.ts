import {
  getMySellerApplication,
  listMySellerDocuments,
  type SellerApplication,
  type SellerDocumentView,
} from "../../api/sellerMoney";
import { getSellerTerms } from "../../api/sellerTerms";
import { expectedMissing } from "../money/expectedMissing";

export interface ApplicantState {
  application: SellerApplication | null;
  termsAgreed: boolean | null;
}

export const loadApplicantState = (token: string): Promise<ApplicantState> =>
  Promise.all([
    getMySellerApplication(token).catch(expectedMissing),
    getSellerTerms(token).then((s) => s.agreed, expectedMissing),
  ]).then(([application, termsAgreed]) => ({ application, termsAgreed }));

/** Terms agreement only: null when the caller is not an approved seller (no profile). */
export const loadTermsAgreed = (token: string): Promise<boolean | null> =>
  getSellerTerms(token).then((s) => s.agreed, expectedMissing);

export interface RejectionState {
  application: SellerApplication | null;
  documents: SellerDocumentView[];
}

export const loadRejection = (token: string): Promise<RejectionState> =>
  Promise.all([getMySellerApplication(token).catch(expectedMissing), listMySellerDocuments(token)]).then(
    ([application, documents]) => ({ application, documents }),
  );
