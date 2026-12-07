import { createContext, useCallback, useContext, useMemo, useReducer, useRef, type ReactNode } from "react";

export type ToastTone = "neutral" | "success" | "danger";
export interface ToastItem { readonly id: number; readonly message: string; readonly tone: ToastTone }
type Action = { type: "push"; item: ToastItem } | { type: "dismiss"; id: number };

/** Most toasts shown at once; the oldest is dropped first. */
export const TOAST_LIMIT = 3;
/** Auto-dismiss after this many ms. */
export const TOAST_MS = 4000;

const TONE_RULE: Record<ToastTone, string> = {
  neutral: "border-l-brand",
  success: "border-l-success",
  danger: "border-l-danger",
};

/** Pure queue update: push keeps the newest TOAST_LIMIT, dismiss removes by id. */
export function toastReducer(items: readonly ToastItem[], action: Action): ToastItem[] {
  if (action.type === "dismiss") return items.filter((i) => i.id !== action.id);
  return [...items, action.item].slice(-TOAST_LIMIT);
}

interface ToastApi { readonly show: (message: string, tone?: ToastTone) => void }
const ToastContext = createContext<ToastApi>({ show: () => undefined });

/** Renders the toast stack (aria-live) and provides `useToast().show(message, tone)`. */
export function ToastProvider({ children }: { readonly children: ReactNode }) {
  const [items, dispatch] = useReducer(toastReducer, []);
  const nextId = useRef(1);
  const show = useCallback((message: string, tone: ToastTone = "neutral") => {
    const id = nextId.current++;
    dispatch({ type: "push", item: { id, message, tone } });
    window.setTimeout(() => dispatch({ type: "dismiss", id }), TOAST_MS);
  }, []);
  const api = useMemo(() => ({ show }), [show]);
  return (
    <ToastContext.Provider value={api}>
      {children}
      <div role="status" aria-live="polite" className="pointer-events-none fixed inset-x-0 bottom-4 z-50 flex flex-col items-center gap-2 px-4">
        {items.map((item) => (
          <div key={item.id} className={`toast-enter glass glass-strong rounded-2xl border-l-4 px-4 py-3 text-sm font-medium text-ink shadow-md ${TONE_RULE[item.tone]}`}>
            {item.message}
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast(): ToastApi {
  return useContext(ToastContext);
}
