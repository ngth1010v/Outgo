import { StrictMode, useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import './styles.css'
import { PrefsProvider } from './prefs'
import { TopNav, type NavKey } from './components/TopNav'
import { Hero } from './sections/Hero'
import { About } from './sections/About'
import { Download } from './sections/Download'

const SECTIONS: NavKey[] = ['home', 'about', 'download']
const NAV_HEIGHT = 64

/** Nav shows once the Home section has scrolled (almost) out; the active link follows the section in view. */
function useScrollState() {
  const [state, setState] = useState<{ navVisible: boolean; active: NavKey }>({ navVisible: false, active: 'home' })
  useEffect(() => {
    let frame = 0
    const update = () => {
      frame = 0
      const home = document.getElementById('home')
      const navVisible = !!home && home.getBoundingClientRect().bottom <= NAV_HEIGHT + 1
      const probe = window.innerHeight * 0.4
      let active: NavKey = 'home'
      for (const id of SECTIONS) {
        const el = document.getElementById(id)
        if (el && el.getBoundingClientRect().top <= probe) active = id
      }
      setState((s) => (s.navVisible === navVisible && s.active === active ? s : { navVisible, active }))
    }
    const onScroll = () => {
      if (!frame) frame = requestAnimationFrame(update)
    }
    update()
    // Scroll restoration and hash jumps can land without a scroll event reaching us; re-check after them.
    const late = window.setTimeout(onScroll, 400)
    const events = ['scroll', 'resize', 'hashchange', 'load', 'pageshow'] as const
    events.forEach((e) => window.addEventListener(e, onScroll, { passive: true }))
    return () => {
      events.forEach((e) => window.removeEventListener(e, onScroll))
      window.clearTimeout(late)
      cancelAnimationFrame(frame)
    }
  }, [])
  return state
}

function HomePage() {
  const { navVisible, active } = useScrollState()
  return (
    <>
      <TopNav visible={navVisible} active={active} onHomePage />
      <main>
        <Hero />
        <About />
        <Download />
      </main>
    </>
  )
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <PrefsProvider>
      <HomePage />
    </PrefsProvider>
  </StrictMode>,
)
