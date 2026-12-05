import { useLayoutEffect, useRef, useState, type CSSProperties } from 'react'
import { usePrefs } from '../prefs'
import type { Strings } from '../i18n'
import { Caret, Check, Cross, FeatureIcon } from '../components/Icons'

const SCREENS = ['home', 'add', 'analysis', 'accounts', 'history', 'categories', 'draft', 'analysis-categories']

/** Each row starts at a different screen, scrolls at its own speed (px/s), and every other row goes the other way. */
const ROWS = [
  { offset: 0, speed: 30, reverse: false },
  { offset: 3, speed: 22, reverse: true },
  { offset: 5, speed: 35, reverse: false },
  { offset: 2, speed: 25, reverse: true },
  { offset: 6, speed: 32, reverse: false },
  { offset: 1, speed: 20, reverse: true },
  { offset: 4, speed: 28, reverse: false },
]
const TILT = (9 * Math.PI) / 180
const GAP = 22

/**
 * Rows and screens per row are counted from the section's size, so the tilted wall covers it
 * whatever its height (tall on phones) and a row never runs out mid-loop.
 */
function ScreenWall() {
  const ref = useRef<HTMLDivElement>(null)
  const [wall, setWall] = useState({ w: 0, h: 0, imgH: 0, rows: 0, per: 0 })
  useLayoutEffect(() => {
    const el = ref.current!
    const measure = () => {
      const W = el.clientWidth
      const H = el.clientHeight
      const imgH = Math.round(Math.min(290, Math.max(200, window.innerHeight * 0.26)))
      // The box the rotated rows must fill to cover the section.
      const w = Math.ceil(W * Math.cos(TILT) + H * Math.sin(TILT))
      const h = Math.ceil(W * Math.sin(TILT) + H * Math.cos(TILT))
      const rows = Math.ceil((h + GAP) / (imgH + GAP))
      const per = Math.ceil(w / (imgH * 0.45 + GAP)) + 1
      setWall((s) => (s.w === w && s.h === h && s.imgH === imgH ? s : { w, h, imgH, rows, per }))
    }
    measure()
    const ro = new ResizeObserver(measure)
    ro.observe(el)
    window.addEventListener('resize', measure)
    return () => {
      ro.disconnect()
      window.removeEventListener('resize', measure)
    }
  }, [])

  const step = wall.imgH * 0.45 + GAP
  return (
    <div className="wall" aria-hidden="true" ref={ref}>
      <div className="wall-tilt" style={{ width: wall.w, height: wall.h, '--img-h': `${wall.imgH}px` } as CSSProperties}>
        {Array.from({ length: wall.rows }, (_, r) => {
          const row = ROWS[r % ROWS.length]
          const once = Array.from({ length: wall.per }, (_, i) => SCREENS[(row.offset + r + i) % SCREENS.length])
          return (
            <div
              key={r}
              className={`wall-row ${row.reverse ? 'reverse' : ''}`}
              style={{ '--dur': `${(wall.per * step) / row.speed}s` } as CSSProperties}
            >
              {/* Two copies, so translating by -50% loops without a seam. */}
              {[...once, ...once].map((s, i) => (
                <img key={i} src={`/screens/${s}.webp`} alt="" width={540} height={1200} decoding="async" />
              ))}
            </div>
          )
        })}
      </div>
      <div className="wall-cover" />
    </div>
  )
}

/** Wide screens: full text. Narrow: a short line plus a caret that opens the full text. */
function Feature({ f, a }: { f: Strings['about']['features'][number]; a: Strings['about'] }) {
  const [open, setOpen] = useState(false)
  return (
    <article className={`feature ${open ? 'open' : ''}`}>
      <span className="feature-icon">
        <FeatureIcon name={f.icon} />
      </span>
      <div className="feature-body">
        <h3>{f.title}</h3>
        <p className="short">{f.short}</p>
        <ul className="full">
          {f.points.map((p) => (
            <li key={p}>{p}</li>
          ))}
        </ul>
      </div>
      <button
        type="button"
        className="feature-toggle"
        aria-expanded={open}
        aria-label={`${open ? a.less : a.more}: ${f.title}`}
        onClick={() => setOpen((o) => !o)}
      >
        <Caret />
      </button>
    </article>
  )
}

export function About() {
  const { t } = usePrefs()
  const a = t.about
  return (
    <section id="about" className="section about">
      <ScreenWall />
      <div className="container about-content">
        <header className="section-head">
          <span className="kicker">{a.kicker}</span>
          <h2>{a.title}</h2>
          <p className="lead">{a.lead}</p>
        </header>

        <div className="features">
          {a.features.map((f) => (
            <Feature key={f.icon} f={f} a={a} />
          ))}
        </div>

        <div className="compare">
          <h3>{a.compareTitle}</h3>
          <table>
            <thead>
              <tr>
                {a.compareCols.map((c, i) => (
                  <th key={i} scope="col" className={i === 1 ? 'us' : ''}>
                    {c}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {a.compareRows.map(([label, us, them]) => (
                <tr key={label}>
                  <th scope="row">{label}</th>
                  <td className="us">
                    <Check width={18} height={18} className="yes" />
                    {us}
                  </td>
                  <td className="them">
                    <Cross width={18} height={18} className="no" />
                    {them}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  )
}
