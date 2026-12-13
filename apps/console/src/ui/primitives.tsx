import { useContext, type ButtonHTMLAttributes, type InputHTMLAttributes, type ReactNode, type TextareaHTMLAttributes } from "react";
import { TopBarTools } from "./topBar";

type Tone = "neutral" | "success" | "danger" | "saffron" | "teal" | "trust" | "urgency";

const TONE: Record<Tone, string> = {
  neutral: "bg-black/[0.08] text-ink",
  success: "bg-success/10 text-success",
  danger: "bg-danger/10 text-danger",
  saffron: "bg-action/30 text-action-text",
  teal: "bg-brand/10 text-brand",
  trust: "bg-trust/20 text-trust-text",
  urgency: "bg-urgency/20 text-urgency-text",
};

export function Panel({ children, strong, className = "" }: { children: ReactNode; strong?: boolean; className?: string }) {
  return <section className={`rounded-xl border border-hairline bg-white p-4 ${strong ? "border-black/20" : ""} ${className}`}>{children}</section>;
}

export function Badge({ label, tone = "neutral" }: { label: string; tone?: Tone }) {
  return <span className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium ${TONE[tone]}`}>{label}</span>;
}

export function Button({
  variant = "primary",
  className = "",
  ...rest
}: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: "primary" | "danger" | "ghost" | "trust" | "accent" }) {
  const look = {
    primary: "bg-action text-white hover:brightness-125",
    /** Pink is reserved for coupon, discount and pay actions (owner rule). */
    accent: "bg-brand text-white hover:brightness-110",
    danger: "bg-danger text-white hover:brightness-110",
    trust: "bg-trust text-white hover:brightness-125",
    ghost: "border border-[#cccccc] bg-white text-ink hover:bg-black/[0.03]",
  }[variant];
  return (
    <button
      type="button"
      className={`inline-flex h-10 shrink-0 items-center justify-center gap-1.5 whitespace-nowrap rounded-[10px] px-4 text-sm font-bold transition-colors active:scale-[0.97] disabled:opacity-50 ${look} ${className}`}
      {...rest}
    />
  );
}

export function Field({ label, hint, ...rest }: InputHTMLAttributes<HTMLInputElement> & { label: string; hint?: string }) {
  return (
    <label className="flex flex-col gap-1.5 text-sm">
      <span className="font-medium text-ink">{label}</span>
      <input className="h-10 rounded-[10px] border border-[#dddddd] bg-white px-3 text-ink placeholder:text-faint" {...rest} />
      {hint ? <span className="text-xs text-dim">{hint}</span> : null}
    </label>
  );
}

export function TextArea({ label, ...rest }: { label: string } & TextareaHTMLAttributes<HTMLTextAreaElement>) {
  return (
    <label className="flex flex-col gap-1.5 text-sm">
      <span className="font-medium text-ink">{label}</span>
      <textarea className="glass min-h-32 p-3 font-mono text-sm text-ink" {...rest} />
    </label>
  );
}

/** Prototype .top bar: page title left; page tools then the Shell's bell (.tr0) right. */
export function PageTitle({ children, aside }: { children: ReactNode; aside?: ReactNode }) {
  const tools = useContext(TopBarTools);
  return (
    <header className="-mx-4 -mt-2 mb-6 flex min-h-[60px] flex-wrap items-center justify-between gap-3 border-b border-hairline bg-white px-4 py-3 md:-mx-7 md:-mt-[22px] md:px-7">
      <h1 className="text-xl font-semibold leading-tight tracking-tight">{children}</h1>
      {tools ? (
        <div className="flex items-center gap-3">
          {aside}
          {tools}
        </div>
      ) : (
        aside
      )}
    </header>
  );
}

/** Prototype .ptb underline tabs: the active tab gets a 2px ink rule; no fills. */
export function TabBar<K extends string>({ label, items, value, onChange }: { label: string; items: readonly { key: K; text: string }[]; value: K; onChange: (key: K) => void }) {
  return (
    <div role="tablist" aria-label={label} className="mb-4 flex flex-wrap gap-1 border-b border-[#e5e5e5]">
      {items.map((item) => (
        <button key={item.key} type="button" role="tab" aria-selected={item.key === value} onClick={() => onChange(item.key)}
          className={`-mb-px border-b-2 px-3.5 py-2.5 text-sm ${item.key === value ? "border-ink font-bold text-ink" : "border-transparent text-[#777777]"}`}>
          {item.text}
        </button>
      ))}
    </div>
  );
}

export const Muted = ({ children }: { children: ReactNode }) => <p className="text-sm text-dim">{children}</p>;

/** Shared empty state for lists and panels; use instead of ad-hoc muted text. */
export function EmptyState({ label }: { label: string }) {
  return <p className="rounded-xl border border-dashed border-black/10 px-4 py-6 text-center text-sm text-dim">{label}</p>;
}

/** Skeleton placeholder; the label stays in the DOM for screen readers. */
export const Loading = ({ label }: { label: string }) => (
  <div role="status" className="flex flex-col gap-3 py-2">
    <span className="sr-only">{label}</span>
    <span aria-hidden="true" className="skeleton h-4 w-2/5" />
    <span aria-hidden="true" className="skeleton h-24 w-full" />
    <span aria-hidden="true" className="skeleton h-4 w-3/5" />
  </div>
);

export function Failed({ message, retryLabel, onRetry }: { message: string; retryLabel: string; onRetry: () => void }) {
  return (
    <Panel>
      <p role="alert" className="mb-3 text-danger">
        {message}
      </p>
      <Button variant="ghost" onClick={onRetry}>
        {retryLabel}
      </Button>
    </Panel>
  );
}
