import { lazyScreen } from "../../../src/seller/lazyScreen";

export default lazyScreen(() => import("../../../src/seller/screens/orders/cancelRequests"));
