"use client";

import { useEffect } from "react";
import { usePathname } from "next/navigation";

const REDUCED_MOTION = "(prefers-reduced-motion: reduce)";
const REVEAL_ROOT_MARGIN = "0px 0px -8% 0px";
const REVEAL_THRESHOLD = 0.12;
const SCROLLED_AFTER_PX = 8;

/**
 * Scroll-linked polish: reveal sections on enter, drift hero art (data-parallax = speed), elevate the header.
 * Reduced motion attaches nothing; CSS keeps every section visible without the k-motion class.
 */
export function Motion() {
  const path = usePathname();
  useEffect(() => {
    if (window.matchMedia(REDUCED_MOTION).matches) return undefined;
    const root = document.documentElement;
    root.classList.add("k-motion");
    const detachReveal = attachReveal();
    const detachScroll = attachScroll();
    return () => {
      detachReveal();
      detachScroll();
      root.classList.remove("k-motion");
    };
  }, [path]);
  return null;
}

function attachReveal(): () => void {
  const observer = new IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (!entry.isIntersecting) continue;
        entry.target.classList.add("is-in");
        observer.unobserve(entry.target);
      }
    },
    { rootMargin: REVEAL_ROOT_MARGIN, threshold: REVEAL_THRESHOLD },
  );
  document.querySelectorAll("[data-reveal]:not(.is-in)").forEach((el) => observer.observe(el));
  return () => observer.disconnect();
}

function attachScroll(): () => void {
  let frame = 0;
  const update = () => {
    frame = 0;
    const y = window.scrollY;
    document.querySelectorAll<HTMLElement>("[data-parallax]").forEach((el) => {
      const speed = Number(el.dataset.parallax) || 0;
      el.style.transform = `translate3d(0, ${(y * speed).toFixed(1)}px, 0)`;
    });
    document.documentElement.dataset.scrolled = String(y > SCROLLED_AFTER_PX);
  };
  const onScroll = () => {
    if (!frame) frame = requestAnimationFrame(update);
  };
  update();
  window.addEventListener("scroll", onScroll, { passive: true });
  return () => {
    window.removeEventListener("scroll", onScroll);
    cancelAnimationFrame(frame);
  };
}
