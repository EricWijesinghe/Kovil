import { Redirect } from "expo-router";

/** Product creation is the registration wizard (s-reg-*); one route serves it so the bundle keeps one copy. */
export default function NewProductRedirect() {
  return <Redirect href="/(seller)/register" />;
}
