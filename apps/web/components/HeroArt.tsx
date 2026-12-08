/** Original glossy blue orbs with a yellow sparkle (not brand art). Decorative; sits behind the hero product photos. */
export function HeroArt() {
  return (
    <svg className="k-hero-art" viewBox="0 0 500 400" preserveAspectRatio="xMidYMid meet" aria-hidden="true" focusable="false">
      <defs>
        <radialGradient id="k-orb" cx="36%" cy="30%" r="72%">
          <stop offset="0" stopColor="#F4F4F5" />
          <stop offset="0.35" stopColor="#777777" />
          <stop offset="0.8" stopColor="#111111" />
          <stop offset="1" stopColor="#111111" />
        </radialGradient>
        <radialGradient id="k-sheen" cx="50%" cy="50%" r="50%">
          <stop offset="0" stopColor="#FFFFFF" stopOpacity="0.9" />
          <stop offset="1" stopColor="#FFFFFF" stopOpacity="0" />
        </radialGradient>
        <radialGradient id="k-sun" cx="40%" cy="35%" r="70%">
          <stop offset="0" stopColor="#FFF3B8" />
          <stop offset="1" stopColor="#FFC9DD" />
        </radialGradient>
      </defs>
      <ellipse cx="250" cy="352" rx="190" ry="22" fill="#1B2B44" opacity="0.12" />
      <circle cx="150" cy="210" r="112" fill="url(#k-orb)" />
      <ellipse cx="112" cy="150" rx="46" ry="26" fill="url(#k-sheen)" transform="rotate(-24 112 150)" />
      <circle cx="350" cy="150" r="78" fill="url(#k-orb)" />
      <ellipse cx="326" cy="116" rx="30" ry="16" fill="url(#k-sheen)" transform="rotate(-24 326 116)" />
      <circle cx="330" cy="302" r="40" fill="url(#k-orb)" />
      <path
        d="M420 52 L430 84 L462 94 L430 104 L420 136 L410 104 L378 94 L410 84 Z"
        fill="url(#k-sun)"
        stroke="#111111"
        strokeWidth="2"
      />
      <circle cx="78" cy="64" r="7" fill="#FFC9DD" />
    </svg>
  );
}
