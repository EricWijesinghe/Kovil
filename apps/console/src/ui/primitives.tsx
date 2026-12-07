import type { ButtonHTMLAttributes, InputHTMLAttributes, ReactNode, TextareaHTMLAttributes } from "react";

type Tone = "neutral" | "success" | "danger" | "saffron" | "teal" | "trust" | "urgency";

const TONE: Record<Tone, string> = {
  neutral: "bg-white/15 text-white",
  success: "bg-success/20 text-success",
  danger: "bg-danger/20 text-danger",
  saffron: "bg-saffron/20 text-saffron",
  teal: "bg-teal/20 text-teal",
  trust: "bg-trust/20 text-trust-text",
  urgency: "bg-urgency/20 text-urgency-text",
};

export function Panel({ children, strong, className = "" }: { children: ReactNode; strong?: boolean; className?: string }) {
  return <section className={`glass glass-transition p-5 ${strong ? "glass-strong" : ""} ${className}`}>{children}</section>;
}

export function Badge({ label, tone = "neutral" }: { label: string; tone?: Tone }) {
  return <span className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-medium ${TONE[tone]}`}>{label}</span>;
}

export function Button({
  variant = "primary",
  className = "",
  ...rest
}: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: "primary" | "danger" | "ghost" | "trust" }) {
  const look = {
    primary: "bg-saffron text-ink",
    danger: "bg-danger text-ink",
    trust: "bg-trust text-ink",
    ghost: "glass text-white",
  }[variant];
  return (
    <button
      type="button"
      className={`min-h-11 rounded-xl px-4 font-semibold transition-transform active:scale-[0.98] disabled:opacity-50 ${look} ${className}`}
      {...rest}
    />
  );
}

export function Field({ label, hint, ...rest }: InputHTMLAttributes<HTMLInputElement> & { label: string; hint?: string }) {
  return (
    <label className="flex flex-col gap-1.5 text-sm">
      <span className="font-medium text-white/90">{label}</span>
      <input className="glass min-h-11 px-3 text-white placeholder:text-white/50" {...rest} />
      {hint ? <span className="text-xs text-white/70">{hint}</span> : null}
    </label>
  );
}

export function TextArea({ label, ...rest }: { label: string } & TextareaHTMLAttributes<HTMLTextAreaElement>) {
  return (
    <label className="flex flex-col gap-1.5 text-sm">
      <span className="font-medium text-white/90">{label}</span>
      <textarea className="glass min-h-32 p-3 font-mono text-sm text-white" {...rest} />
    </label>
  );
}

export function PageTitle({ children, aside }: { children: ReactNode; aside?: ReactNode }) {
  return (
    <header className="mb-8 flex flex-wrap items-end justify-between gap-3">
      <h1 className="text-[28px] font-semibold leading-tight tracking-tight">{children}</h1>
      {aside}
    </header>
  );
}

export const Muted = ({ children }: { children: ReactNode }) => <p className="text-sm text-white/[0.74]">{children}</p>;

export const Loading = ({ label }: { label: string }) => (
  <p role="status" className="text-white/[0.74]">
    {label}
  </p>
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
