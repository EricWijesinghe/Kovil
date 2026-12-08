/** Subset of MediaQueryList used by the reduced-preference hooks. Kept free of react-native so it is unit-testable. */
export interface MediaQueryLike {
  readonly matches: boolean;
  addEventListener(type: "change", listener: () => void): void;
  removeEventListener(type: "change", listener: () => void): void;
}

/** Reports the current match now and on every change. Returns the unsubscribe; a missing query reports nothing. */
export function watchMediaQuery(mq: MediaQueryLike | null | undefined, onChange: (matches: boolean) => void): () => void {
  if (!mq) return () => undefined;
  const update = () => onChange(mq.matches);
  update();
  mq.addEventListener("change", update);
  return () => mq.removeEventListener("change", update);
}
