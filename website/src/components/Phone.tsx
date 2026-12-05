import type { CSSProperties, ReactNode } from 'react'

interface Props {
  src?: string
  alt?: string
  children?: ReactNode
  className?: string
  style?: CSSProperties
}

const EDGE = [1, 2, 3, 4, 5, 6, 7, 8]

/** A plain phone: rounded body, screen and shadow, no notch or buttons. Tilt it with CSS. */
export function Phone({ src, alt = '', children, className = '', style }: Props) {
  return (
    <div className={`phone ${className}`} style={style}>
      <div className="phone-body">
        {/* Thin slices stacked behind the front, so the tilted phone shows a solid side. */}
        {EDGE.map((i) => (
          <span key={i} className="phone-edge" style={{ '--i': i } as CSSProperties} />
        ))}
        <div className="phone-screen">
          {src ? <img src={src} alt={alt} width={540} height={1200} decoding="async" /> : children}
        </div>
      </div>
    </div>
  )
}
