import { RELEASES_URL } from '../i18n'
import { usePrefs } from '../prefs'
import { GitHub, Play } from './Icons'

export function DownloadButtons({ vertical = false }: { vertical?: boolean }) {
  const { t } = usePrefs()
  return (
    <div className={`dl-buttons ${vertical ? 'vertical' : ''}`}>
      <a className="dl-btn primary" href={RELEASES_URL} target="_blank" rel="noopener">
        <GitHub width={26} height={26} />
        <span>
          <small>{t.hero.githubSub}</small>
          <strong>{t.hero.github}</strong>
        </span>
      </a>
      <span className="dl-btn disabled" aria-disabled="true" title={t.hero.playSub}>
        <Play width={26} height={26} />
        <span>
          <small>{t.hero.playPre}</small>
          <strong>{t.hero.play}</strong>
        </span>
        <em className="soon">{t.hero.playSub}</em>
      </span>
    </div>
  )
}
