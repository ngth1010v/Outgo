import { PLAY_URL, RELEASES_URL } from '../i18n'
import { usePrefs } from '../prefs'
import { GitHub, Play } from './Icons'

export function DownloadButtons({ vertical = false }: { vertical?: boolean }) {
  const { t } = usePrefs()
  return (
    <div className={`dl-buttons ${vertical ? 'vertical' : ''}`}>
      <a className="dl-btn primary" href={PLAY_URL} target="_blank" rel="noopener">
        <Play width={26} height={26} />
        <span>
          <small>{t.hero.playPre}</small>
          <strong>{t.hero.play}</strong>
        </span>
      </a>
      <a className="dl-btn secondary" href={RELEASES_URL} target="_blank" rel="noopener">
        <GitHub width={26} height={26} />
        <span>
          <small>{t.hero.githubSub}</small>
          <strong>{t.hero.github}</strong>
        </span>
      </a>
    </div>
  )
}
