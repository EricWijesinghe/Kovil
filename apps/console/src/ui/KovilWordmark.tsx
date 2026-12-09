/** Wordmark: ink "kovil" (pink is reserved for discount/coupon/select/pay) over tracked "STYLE" (prototype .logo). Sans text, no serif fallback (P0-3). */
export function KovilWordmark() {
  return (
    <span role="img" aria-label="kovil STYLE" className="inline-flex flex-col leading-none">
      <span className="text-[22px] font-extrabold tracking-tight text-ink">kovil</span>
      <span aria-hidden="true" className="mt-0.5 ps-1 text-[7px] font-black tracking-[0.3em] text-console-side-text">STYLE</span>
    </span>
  );
}
