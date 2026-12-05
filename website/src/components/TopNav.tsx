import { useEffect } from 'react'
import { usePrefs } from '../prefs'
import { Controls } from './Controls'

export type NavKey = 'home' | 'about' | 'download' | 'license'

interface Props {
  active: NavKey | null
  /** On the home page, section links scroll in place; elsewhere they go back to "/". */
  onHomePage: boolean
}

export function TopNav({ active, onHomePage }: Props) {
  const { t } = usePrefs()
  // The sections render after the browser's own jump to #hash, so a deep link (/#about) would stay at the top.
  useEffect(() => {
    const id = decodeURIComponent(location.hash.slice(1))
    if (!id) return
    const frame = requestAnimationFrame(() => document.getElementById(id)?.scrollIntoView({ behavior: 'instant' }))
    return () => cancelAnimationFrame(frame)
  }, [])
  const href = (k: NavKey) => (k === 'license' ? '/license/' : onHomePage ? `#${k}` : `/#${k}`)

  return (
    <header className="topnav">
      <div className="topnav-inner">
        <a className="brand" href={onHomePage ? '#home' : '/'}>
          <span className="app-icon">
            <img src="/icon.svg" width={34} height={34} alt="" />
          </span>
          <span>Outgo</span>
        </a>
        <nav aria-label="Main">
          {(['home', 'about', 'download', 'license'] as NavKey[]).map((k) => (
            <a key={k} href={href(k)} className={active === k ? 'active' : ''} aria-current={active === k ? 'true' : undefined}>
              {t.nav[k]}
            </a>
          ))}
        </nav>
        <Controls />
      </div>
    </header>
  )
}
