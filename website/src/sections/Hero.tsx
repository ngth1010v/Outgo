import { version } from 'virtual:outgo'
import { usePrefs } from '../prefs'
import { Controls } from '../components/Controls'
import { DownloadButtons } from '../components/DownloadButtons'
import { GoldRosette, goldTile } from '../components/GoldPattern'
import { ArrowDown } from '../components/Icons'
import { Phone } from '../components/Phone'

export function Hero() {
  const { t } = usePrefs()
  return (
    <section id="home" className="section hero">
      <div className="hero-pattern" aria-hidden="true" style={{ backgroundImage: goldTile }} />
      <Controls className="hero-controls" />

      <div className="container hero-grid">
        <div className="hero-text">
          <div className="app-id">
            <img src="/icon.svg" width={64} height={64} alt="" />
            <div>
              <h1>Outgo</h1>
              <span className="version-chip">
                {t.hero.version} {version} · {t.hero.android}
              </span>
            </div>
          </div>
          <p className="tagline">{t.hero.tagline}</p>
          <p className="hero-desc">{t.hero.desc}</p>
          <DownloadButtons />
        </div>

        <div className="hero-phones">
          <GoldRosette className="rosette" />
          <Phone className="p1" src="/screens/add.webp" alt={t.phones.add} />
          <Phone className="p2" src="/screens/analysis.webp" alt={t.phones.analysis} />
          <Phone className="p3" src="/screens/home.webp" alt={t.phones.home} />
        </div>
      </div>

      <a className="scroll-cue" href="#about">
        <span>{t.hero.scroll}</span>
        <ArrowDown width={18} height={18} />
      </a>
    </section>
  )
}
