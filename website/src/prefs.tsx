import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react'
import { LANGS, strings, type Lang, type Strings } from './i18n'

export type Theme = 'light' | 'dark'

interface Prefs {
  theme: Theme
  lang: Lang
  t: Strings
  toggleTheme: () => void
  setLang: (l: Lang) => void
}

const Ctx = createContext<Prefs | null>(null)

// The inline script in index.html already picked both before the first paint; start from it.
const root = document.documentElement

export function PrefsProvider({ children }: { children: ReactNode }) {
  const [theme, setTheme] = useState<Theme>(root.dataset.theme === 'dark' ? 'dark' : 'light')
  const [lang, setLangState] = useState<Lang>(LANGS.find((l) => l.code === root.lang)?.code ?? 'en')

  useEffect(() => {
    root.dataset.theme = theme
  }, [theme])
  useEffect(() => {
    root.lang = lang
  }, [lang])

  const toggleTheme = useCallback(() => {
    setTheme((cur) => {
      const next = cur === 'dark' ? 'light' : 'dark'
      localStorage.setItem('outgo-theme', next)
      return next
    })
  }, [])
  const setLang = useCallback((l: Lang) => {
    localStorage.setItem('outgo-lang', l)
    setLangState(l)
  }, [])

  return (
    <Ctx.Provider value={{ theme, lang, t: strings[lang], toggleTheme, setLang }}>{children}</Ctx.Provider>
  )
}

export function usePrefs(): Prefs {
  const v = useContext(Ctx)
  if (!v) throw new Error('usePrefs outside PrefsProvider')
  return v
}
