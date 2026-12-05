import { usePrefs } from '../prefs'
import { Controls } from './Controls'

export type NavKey = 'home' | 'about' | 'download' | 'license'

interface Props {
  /** Hidden (faded up) while the Home section fills the screen. */
  visible: boolean
  active: NavKey | null
  /** On the home page, section links scroll in place; elsewhere they go back to "/". */
  onHomePage: boolean
}

export function TopNav({ visible, active, onHomePage }: Props) {
  const { t } = usePrefs()
  const href = (k: NavKey) => (k === 'license' ? '/license/' : onHomePage ? `#${k}` : `/#${k}`)

  return (
    <header className={`topnav ${visible ? 'show' : ''}`} inert={!visible}>
      <div className="topnav-inner">
        <a className="brand" href={onHomePage ? '#home' : '/'}>
          <img src="/icon.svg" width={30} height={30} alt="" />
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
