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

/**
 * Only below-the-fold sections are armed (hidden until they enter). Anything else, including sections that
 * never get observed, stays visible, so content is never stuck hidden.
 */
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
  const arm = (el: Element) => {
    if (!(el instanceof HTMLElement) || el.classList.contains("is-in")) return;
    if (el.getBoundingClientRect().top < window.innerHeight) return;
    el.classList.add("is-armed");
    observer.observe(el);
  };
  const scan = (root: ParentNode) => root.querySelectorAll("[data-reveal]:not(.is-in)").forEach(arm);
  scan(document);
  // Sections rendered after mount (client-side data) are armed as they arrive.
  const mutations = new MutationObserver((records) => {
    for (const record of records) {
      record.addedNodes.forEach((node) => {
        if (!(node instanceof HTMLElement)) return;
        if (node.matches("[data-reveal]:not(.is-in)")) arm(node);
        scan(node);
      });
    }
  });
  mutations.observe(document.body, { childList: true, subtree: true });
  return () => {
    mutations.disconnect();
    observer.disconnect();
  };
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
