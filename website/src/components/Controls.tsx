import { usePrefs } from '../prefs'
import type { Lang } from '../i18n'
import { Moon, Sun } from './Icons'

/** Light/dark toggle and the VI/EN switch, used in the top nav and the Home section's corner. */
export function Controls({ className = '' }: { className?: string }) {
  const { theme, toggleTheme, lang, setLang, t } = usePrefs()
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
      <div className="lang-switch" role="group" aria-label={t.langLabel}>
        {(['vi', 'en'] as Lang[]).map((l) => (
          <button
            key={l}
            type="button"
            className={lang === l ? 'on' : ''}
            aria-pressed={lang === l}
            onClick={() => setLang(l)}
          >
            {l === 'vi' ? 'VI' : 'EN'}
          </button>
        ))}
      </div>
    </div>
  )
}
