import { version } from 'virtual:outgo'
import { usePrefs } from '../prefs'
import { DownloadButtons } from '../components/DownloadButtons'
import { GoldRosette, goldTile, usePointerShift } from '../components/GoldPattern'
import { ArrowDown } from '../components/Icons'
import { Phone } from '../components/Phone'

export function Hero() {
  const { t, lang } = usePrefs()
  // Screens taken in the page's language (screens/vi/ holds the Vietnamese ones).
  const screen = (name: string) => `/screens/${lang === 'vi' ? 'vi/' : ''}${name}.webp`
  const ref = usePointerShift<HTMLElement>()
  return (
    <section id="home" className="section hero" ref={ref}>
      <div className="bg-pattern" aria-hidden="true" style={{ backgroundImage: goldTile }} />

      <div className="container hero-grid">
        <div className="hero-text">
          <div className="app-id">
            <span className="app-icon">
              <img src="/icon.svg" width={84} height={84} alt="" />
            </span>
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
          <Phone className="p1" src={screen('add')} alt={t.phones.add} />
          <Phone className="p2" src={screen('analysis')} alt={t.phones.analysis} />
          <Phone className="p3" src={screen('home')} alt={t.phones.home} />
        </div>
      </div>

      <a className="scroll-cue" href="#about">
        <span>{t.hero.scroll}</span>
        <ArrowDown width={18} height={18} />
      </a>
    </section>
  )
}
