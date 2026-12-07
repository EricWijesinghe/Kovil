import type { ReactNode } from "react";

// Templates re-mount on every navigation, so this wrapper gives each page a fade-up entrance (CSS, reduced-motion aware).
export default function Template({ children }: { children: ReactNode }) {
  return <div className="k-page">{children}</div>;
}
