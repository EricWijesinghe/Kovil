import { Redirect } from "expo-router";

/** Product creation moved to the submit wizard (F09-02). */
export default function NewProductScreen() {
  return <Redirect href="/(seller)/products/wizard" />;
}
