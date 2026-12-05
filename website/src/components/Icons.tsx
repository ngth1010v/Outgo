import { useId, type SVGProps } from 'react'

type P = SVGProps<SVGSVGElement>
const base = (p: P): P => ({
  width: 20,
  height: 20,
  viewBox: '0 0 24 24',
  fill: 'none',
  stroke: 'currentColor',
  strokeWidth: 1.9,
  strokeLinecap: 'round',
  strokeLinejoin: 'round',
  'aria-hidden': true,
  ...p,
})

export const Sun = (p: P) => (
  <svg {...base(p)}>
    <circle cx="12" cy="12" r="4" />
    <path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" />
  </svg>
)
export const Moon = (p: P) => (
  <svg {...base(p)}>
    <path d="M20.5 14.5A8.5 8.5 0 1 1 9.5 3.5a7 7 0 0 0 11 11z" />
  </svg>
)
export const GitHub = (p: P) => (
  <svg {...base({ ...p, fill: 'currentColor', stroke: 'none' })}>
    <path d="M12 .8a11.2 11.2 0 0 0-3.5 21.8c.6.1.8-.2.8-.5v-2c-3.1.7-3.8-1.3-3.8-1.3-.5-1.3-1.2-1.7-1.2-1.7-1-.7.1-.7.1-.7 1.1.1 1.7 1.2 1.7 1.2 1 1.7 2.6 1.2 3.3.9.1-.7.4-1.2.7-1.5-2.5-.3-5.1-1.2-5.1-5.5 0-1.2.4-2.2 1.2-3-.1-.3-.5-1.4.1-3 0 0 .9-.3 3 1.2a10.5 10.5 0 0 1 5.6 0c2.1-1.5 3-1.2 3-1.2.6 1.6.2 2.7.1 3 .7.8 1.2 1.8 1.2 3 0 4.3-2.6 5.2-5.1 5.5.4.3.8 1 .8 2v3c0 .3.2.6.8.5A11.2 11.2 0 0 0 12 .8z" />
  </svg>
)
export const Play = (p: P) => (
  <svg {...base({ ...p, stroke: 'none' })}>
    <path fill="#34A853" d="M3.6 2.2 13.5 12l-9.9 9.8c-.4-.2-.6-.7-.6-1.2V3.4c0-.5.2-1 .6-1.2z" />
    <path fill="#FBBC04" d="m16.8 15.3-3.3-3.3 3.3-3.3 3.8 2.2c1 .6 1 1.6 0 2.2l-3.8 2.2z" />
    <path fill="#4285F4" d="M16.8 15.3 13.5 12l-9.9 9.8c.4.2.9.2 1.4-.1l11.8-6.4z" />
    <path fill="#EA4335" d="M16.8 8.7 5 2.3c-.5-.3-1-.3-1.4-.1l9.9 9.8 3.3-3.3z" />
  </svg>
)
export const Download = (p: P) => (
  <svg {...base(p)}>
    <path d="M12 3v12M7 10l5 5 5-5M4 20h16" />
  </svg>
)
export const ArrowDown = (p: P) => (
  <svg {...base(p)}>
    <path d="M12 5v14M6 13l6 6 6-6" />
  </svg>
)
export const Globe = (p: P) => (
  <svg {...base(p)}>
    <circle cx="12" cy="12" r="9" />
    <path d="M3 12h18M12 3c2.5 2.6 3.8 5.6 3.8 9s-1.3 6.4-3.8 9c-2.5-2.6-3.8-5.6-3.8-9S9.5 5.6 12 3z" />
  </svg>
)
export const Caret = (p: P) => (
  <svg {...base(p)}>
    <path d="m6 9 6 6 6-6" />
  </svg>
)
export const Check = (p: P) => (
  <svg {...base(p)}>
    <path d="M5 12.5l4.5 4.5L19 7.5" />
  </svg>
)
export const Cross = (p: P) => (
  <svg {...base(p)}>
    <path d="M7 7l10 10M17 7 7 17" />
  </svg>
)
export const Star = (p: P) => (
  <svg {...base(p)}>
    <path d="M12 3.5l2.6 5.3 5.9.9-4.3 4.1 1 5.8-5.2-2.7-5.2 2.7 1-5.8-4.3-4.1 5.9-.9z" />
  </svg>
)

const features: Record<string, (p: P) => React.ReactElement> = {
  bolt: (p) => (
    <svg {...base(p)}>
      <path d="M13 2 4 14h7l-1 8 9-12h-7z" />
    </svg>
  ),
  lock: (p) => (
    <svg {...base(p)}>
      <rect x="4" y="10.5" width="16" height="10.5" rx="2.5" />
      <path d="M8 10.5V7a4 4 0 0 1 8 0v3.5M12 14.5v3" />
    </svg>
  ),
  chart: (p) => (
    <svg {...base(p)}>
      <path d="M12 3a9 9 0 1 0 9 9h-9z" />
      <path d="M15 2.6A9 9 0 0 1 21.4 9H15z" />
    </svg>
  ),
  target: (p) => (
    <svg {...base(p)}>
      <circle cx="12" cy="12" r="9" />
      <circle cx="12" cy="12" r="5" />
      <circle cx="12" cy="12" r="1" />
    </svg>
  ),
  layers: (p) => (
    <svg {...base(p)}>
      <path d="m12 3 9 5-9 5-9-5z" />
      <path d="m3 13 9 5 9-5" />
    </svg>
  ),
  file: (p) => (
    <svg {...base(p)}>
      <path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z" />
      <path d="M14 3v5h5M12 11v6M9 14l3 3 3-3" />
    </svg>
  ),
}

export function FeatureIcon({ name, ...p }: P & { name: string }) {
  const I = features[name] ?? features.bolt
  return <I width={24} height={24} {...p} />
}

/** Round language flags for the language menu: a square crop of the flag, rounded by CSS (.flag). */
export function Flag({ code }: { code: string }) {
  const id = useId()
  if (code === 'vi')
    return (
      <svg className="flag" viewBox="0 0 30 30" aria-hidden="true">
        <rect width="30" height="30" fill="#DA251D" />
        <polygon
          fill="#FFDD00"
          points="15,6.6 17.02,12.82 23.56,12.82 18.27,16.66 20.29,22.88 15,19.04 9.71,22.88 11.73,16.66 6.44,12.82 12.98,12.82"
        />
      </svg>
    )
  // Union Jack, the centre 30x30 of the 60x30 flag.
  return (
    <svg className="flag" viewBox="15 0 30 30" aria-hidden="true">
      <clipPath id={id}>
        <path d="M30 15h30v15zv15H0zH0V0zV0h30z" />
      </clipPath>
      <rect width="60" height="30" fill="#012169" />
      <path d="M0 0l60 30m0-30L0 30" stroke="#fff" strokeWidth="6" />
      <path d="M0 0l60 30m0-30L0 30" clipPath={`url(#${id})`} stroke="#C8102E" strokeWidth="4" />
      <path d="M30 0v30M0 15h60" stroke="#fff" strokeWidth="10" />
      <path d="M30 0v30M0 15h60" stroke="#C8102E" strokeWidth="6" />
    </svg>
  )
}
