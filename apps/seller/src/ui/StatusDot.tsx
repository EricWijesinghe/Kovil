/** Prototype `.st`: 7px dot plus label. tone follows the prototype classes (g green, am amber, x grey, b blue, default black). */
export type Tone = "default" | "green" | "amber" | "grey" | "blue";
const DOT: Record<Tone, string> = { default: "bg-ink", green: "bg-[#12B76A]", amber: "bg-[#F79009]", grey: "bg-[#bbbbbb]", blue: "bg-[#2E90FA]" };
const TEXT: Record<Tone, string> = { default: "", green: "", amber: "", grey: "text-[#888888]", blue: "" };

export function StatusDot({ tone = "default", children }: { readonly tone?: Tone; readonly children: string }) {
  return (
    <span className={`inline-flex items-center gap-1.5 text-xs font-semibold whitespace-nowrap ${TEXT[tone]}`}>
      <i className={`size-[7px] rounded-full ${DOT[tone]}`} />
      {children}
    </span>
  );
}
