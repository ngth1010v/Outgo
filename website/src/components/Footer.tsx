import { GITHUB_URL } from '../i18n'
import { usePrefs } from '../prefs'

export function Footer() {
  const { t } = usePrefs()
  return (
    <footer className="site-footer">
      <div className="container footer-inner">
        <span>© 2026 Outgo · {t.footer.made}</span>
        <nav aria-label="Footer">
          <a href={GITHUB_URL} target="_blank" rel="noopener">
            {t.footer.source}
          </a>
          <a href="/license/">{t.nav.license}</a>
          <a href="/license/#privacy">{t.footer.privacy}</a>
        </nav>
      </div>
    </footer>
  )
}
