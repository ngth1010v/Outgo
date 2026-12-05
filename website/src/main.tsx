import { StrictMode, useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import './styles.css'
import { PrefsProvider } from './prefs'
import { TopNav, type NavKey } from './components/TopNav'
import { Hero } from './sections/Hero'
import { About } from './sections/About'
import { Download } from './sections/Download'

const SECTIONS: NavKey[] = ['home', 'about', 'download']

/** The active nav link follows the section in view. */
function useActiveSection() {
  const [active, setActive] = useState<NavKey>('home')
  useEffect(() => {
    let frame = 0
    const update = () => {
      frame = 0
      const probe = window.innerHeight * 0.4
      let active: NavKey = 'home'
      for (const id of SECTIONS) {
        const el = document.getElementById(id)
        if (el && el.getBoundingClientRect().top <= probe) active = id
      }
      setActive(active)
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
  return active
}

function HomePage() {
  const active = useActiveSection()
  return (
    <>
      <TopNav active={active} onHomePage />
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
