import type { CSSProperties } from 'react'
import { usePrefs } from '../prefs'
import { Check, Cross, FeatureIcon } from '../components/Icons'

const SCREENS = ['home', 'add', 'analysis', 'accounts', 'history', 'categories', 'draft', 'analysis-categories']

/** Each row starts at a different screen, scrolls at its own speed, and every other row goes the other way. */
const ROWS = [
  { offset: 0, seconds: 70, reverse: false },
  { offset: 3, seconds: 95, reverse: true },
  { offset: 5, seconds: 60, reverse: false },
  { offset: 2, seconds: 85, reverse: true },
  { offset: 6, seconds: 65, reverse: false },
  { offset: 1, seconds: 100, reverse: true },
  { offset: 4, seconds: 75, reverse: false },
]

function ScreenWall() {
  return (
    <div className="wall" aria-hidden="true">
      <div className="wall-tilt">
        {ROWS.map((row, r) => {
          const once = [...SCREENS.slice(row.offset), ...SCREENS.slice(0, row.offset)]
          // Doubled so one copy is wider than a wide screen even after the tilt.
          const list = [...once, ...once]
          return (
            <div
              key={r}
              className={`wall-row ${row.reverse ? 'reverse' : ''}`}
              style={{ '--dur': `${row.seconds}s` } as CSSProperties}
            >
              {/* Two copies, so translating by -50% loops without a seam. */}
              {[...list, ...list].map((s, i) => (
                <img key={i} src={`/screens/${s}.webp`} alt="" width={540} height={1200} loading="lazy" decoding="async" />
              ))}
            </div>
          )
        })}
      </div>
      <div className="wall-cover" />
    </div>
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
            <article key={f.icon} className="feature">
              <span className="feature-icon">
                <FeatureIcon name={f.icon} />
              </span>
              <h3>{f.title}</h3>
              <p>{f.text}</p>
            </article>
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
