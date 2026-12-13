import type { ButtonHTMLAttributes } from "react";

type Variant = "primary" | "outline" | "pink" | "danger";
type Size = "sm" | "md" | "block";

/** Prototype `.pb`: one height per size, text centred, black primary. Pink is reserved for pay/discount actions; danger (red-500) for irreversible actions such as 품절 취소. */
const VARIANT: Record<Variant, string> = {
  primary: "bg-ink text-white",
  outline: "border border-[#cccccc] bg-white text-ink",
  pink: "bg-brand text-white",
  danger: "bg-[#F04438] text-white",
};

const SIZE: Record<Size, string> = {
  sm: "h-8 px-2.5 text-xs",
  md: "h-10 px-4 text-sm",
  block: "h-12 w-full px-4 text-sm",
};

const BASE =
  "inline-flex items-center justify-center gap-1.5 whitespace-nowrap rounded-[10px] font-bold leading-none transition-opacity disabled:cursor-not-allowed disabled:opacity-40";

export function Button({
  variant = "primary",
  size = "md",
  className = "",
  type = "button",
  ...rest
}: ButtonHTMLAttributes<HTMLButtonElement> & { readonly variant?: Variant; readonly size?: Size }) {
  return <button type={type} className={`${BASE} ${VARIANT[variant]} ${SIZE[size]} ${className}`} {...rest} />;
}
