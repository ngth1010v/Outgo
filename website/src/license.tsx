import { StrictMode, useEffect } from 'react'
import { createRoot } from 'react-dom/client'
import './styles.css'
import { license, privacy } from 'virtual:outgo'
import { PrefsProvider, usePrefs } from './prefs'
import { TopNav } from './components/TopNav'
import { Footer } from './components/Footer'

function LicensePage() {
  const { t, lang } = usePrefs()
  const l = t.legal

  useEffect(() => {
    document.title = `${l.title} — Outgo`
  }, [l.title])

  return (
    <>
      <TopNav visible active="license" onHomePage={false} />
      <main className="legal">
        <div className="container legal-inner">
          <header className="legal-head">
            <h1>{l.title}</h1>
            <p className="lead">{l.lead}</p>
            <nav className="legal-toc">
              <a href="#license">{l.licenseTitle}</a>
              <a href="#privacy">{l.privacyTitle}</a>
            </nav>
          </header>

          <section id="license" className="legal-card">
            <h2>{l.licenseTitle}</h2>
            <pre className="license-text">{license}</pre>
          </section>

          <section id="privacy" className="legal-card">
            {/* docs/privacy.md (the GitHub Pages policy), rendered at build time; repo-owned, trusted HTML. */}
            <div className="prose" lang={lang} dangerouslySetInnerHTML={{ __html: privacy[lang] }} />
          </section>
        </div>
      </main>
      <Footer />
    </>
  )
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <PrefsProvider>
      <LicensePage />
    </PrefsProvider>
  </StrictMode>,
)
