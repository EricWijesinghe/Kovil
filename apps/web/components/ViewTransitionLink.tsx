"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import type { MouseEvent, ReactNode } from "react";
import { transitionNavigate } from "@/lib/viewTransition";

/** Client link that animates card-to-detail navigation with a View Transition; modified clicks keep native behaviour. */
export function ViewTransitionLink({ href, className, children }: { readonly href: string; readonly className?: string; readonly children: ReactNode }) {
  const router = useRouter();
  const onClick = (event: MouseEvent<HTMLAnchorElement>) => {
    if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
    event.preventDefault();
    transitionNavigate(() => router.push(href), href);
  };
  return (
    <Link href={href} className={className} onClick={onClick}>
      {children}
    </Link>
  );
}
