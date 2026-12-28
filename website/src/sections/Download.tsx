import { PLAY_URL } from '../i18n'
import { usePrefs } from '../prefs'
import { DownloadButtons } from '../components/DownloadButtons'
import { GoldRosette, goldTile, usePointerShift } from '../components/GoldPattern'
import { Check, Play, Star } from '../components/Icons'
import { Phone } from '../components/Phone'
import { Footer } from '../components/Footer'

/** Placeholder screen for the phone: invites reviews, and is where real Google Play ones can go later. */
function ReviewsScreen() {
  const { t } = usePrefs()
  return (
    <div className="reviews-screen">
      <div className="rs-app">
        <img src="/icon.svg" width={56} height={56} alt="" />
        <div>
          <strong>{t.download.appName}</strong>
          <span>ngth1010v</span>
        </div>
      </div>
      <div className="rs-badge">
        <Play width={16} height={16} /> {t.download.phoneBadge}
      </div>
      <h4>{t.download.phoneTitle}</h4>
      <div className="rs-stars" aria-hidden="true">
        {[0, 1, 2, 3, 4].map((i) => (
          <Star key={i} width={26} height={26} />
        ))}
      </div>
      {[0, 1, 2].map((i) => (
        <div key={i} className="rs-skeleton" aria-hidden="true">
          <span className="avatar" />
          <span className="lines">
            <i style={{ width: '45%' }} />
            <i />
            <i style={{ width: `${70 - i * 12}%` }} />
          </span>
        </div>
      ))}
      <a className="rs-note" href={PLAY_URL} target="_blank" rel="noopener">
        {t.download.phoneReview}
      </a>
    </div>
  )
}

export function Download() {
  const { t } = usePrefs()
  const d = t.download
  const ref = usePointerShift<HTMLElement>()
  return (
    <section id="download" className="section download" ref={ref}>
      <div className="bg-pattern" aria-hidden="true" style={{ backgroundImage: goldTile }} />
      <div className="container download-grid">
        <div className="download-text">
          <span className="kicker">{d.kicker}</span>
          <h2>{d.title}</h2>
          <p className="lead">{d.text}</p>
          <DownloadButtons vertical />
          <ul className="notes">
            {d.notes.map((n) => (
              <li key={n}>
                <Check width={18} height={18} />
                {n}
              </li>
            ))}
          </ul>
        </div>
        <div className="download-phone">
          <GoldRosette className="rosette" />
          <Phone className="p-solo">
            <ReviewsScreen />
          </Phone>
        </div>
      </div>
      <Footer />
    </section>
  )
}
