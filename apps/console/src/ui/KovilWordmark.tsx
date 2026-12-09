/** Logo (prototype v1.3 .logo): Poppins 800 "kovil" in brand pink over tracked Montserrat 900 "STYLE", centred. `onDark` makes STYLE white (.logo.w). */
export function KovilWordmark({ onDark = false }: { onDark?: boolean }) {
  return (
    <span role="img" aria-label="kovil STYLE" className="inline-flex flex-col items-center text-center leading-none">
      <span className="font-logo text-[22px] font-extrabold tracking-[-0.8px] text-brand">kovil</span>
      <span aria-hidden="true" className={`mt-0.5 pl-1 font-logo-sub text-[6.5px] font-black tracking-[4px] ${onDark ? "text-white" : "text-ink"}`}>
        STYLE
      </span>
    </span>
  );
}
