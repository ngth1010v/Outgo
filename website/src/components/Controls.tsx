import { useEffect, useRef, useState, type KeyboardEvent } from 'react'
import { usePrefs } from '../prefs'
import { LANGS } from '../i18n'
import { Caret, Check, Flag, Globe, Moon, Sun } from './Icons'

/** Light/dark toggle and the language menu, in the top nav. */
export function Controls({ className = '' }: { className?: string }) {
  const { theme, toggleTheme, t } = usePrefs()
  const dark = theme === 'dark'
  return (
    <div className={`controls ${className}`}>
      <button
        type="button"
        className="icon-btn"
        onClick={toggleTheme}
        aria-label={dark ? t.themeLight : t.themeDark}
        title={dark ? t.themeLight : t.themeDark}
      >
        {dark ? <Sun /> : <Moon />}
      </button>
      <LangMenu />
    </div>
  )
}

/** Globe + code button; opens a themed list of languages (flag, own name, check on the current one). */
function LangMenu() {
  const { lang, setLang, t } = usePrefs()
  const [open, setOpen] = useState(false)
  const root = useRef<HTMLDivElement>(null)
  const button = useRef<HTMLButtonElement>(null)

  // Close on a click outside or Escape; focus the current language when it opens.
  useEffect(() => {
    if (!open) return
    root.current?.querySelector<HTMLElement>('[aria-checked="true"]')?.focus()
    const onDown = (e: PointerEvent) => {
      if (!root.current?.contains(e.target as Node)) setOpen(false)
    }
    document.addEventListener('pointerdown', onDown)
    return () => document.removeEventListener('pointerdown', onDown)
  }, [open])

  const onKey = (e: KeyboardEvent) => {
    if (e.key === 'Escape') {
      setOpen(false)
      button.current?.focus()
    } else if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      e.preventDefault()
      const items = [...(root.current?.querySelectorAll<HTMLElement>('[role="menuitemradio"]') ?? [])]
      const i = items.indexOf(document.activeElement as HTMLElement)
      items[(i + (e.key === 'ArrowDown' ? 1 : -1) + items.length) % items.length]?.focus()
    }
  }

  return (
    <div className="lang-menu" ref={root} onKeyDown={onKey}>
      <button
        ref={button}
        type="button"
        className="lang-btn"
        aria-haspopup="menu"
        aria-expanded={open}
        aria-label={t.langLabel}
        title={t.langLabel}
        onClick={() => setOpen((o) => !o)}
      >
        <Globe width={18} height={18} />
        <span>{lang.toUpperCase()}</span>
        <Caret width={14} height={14} className="caret" />
      </button>
      {open && (
        <div className="lang-pop" role="menu" aria-label={t.langLabel}>
          {LANGS.map((l) => (
            <button
              key={l.code}
              type="button"
              role="menuitemradio"
              aria-checked={l.code === lang}
              lang={l.code}
              onClick={() => {
                setLang(l.code)
                setOpen(false)
                button.current?.focus()
              }}
            >
              <Flag code={l.code} />
              <span>{l.name}</span>
              {l.code === lang && <Check width={16} height={16} className="tick" />}
            </button>
          ))}
        </div>
      )}
    </div>
  )
}
