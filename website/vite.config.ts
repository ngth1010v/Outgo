import { defineConfig, type Plugin } from 'vite'
import react from '@vitejs/plugin-react'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { marked } from 'marked'

const repo = resolve(import.meta.dirname, '..')
const VIRTUAL = 'virtual:outgo'

/**
 * Data read from the rest of the repo at build time, so the site never drifts from the app:
 * the app version (app/build.gradle.kts), the MIT license (LICENSE) and the privacy policy
 * (docs/privacy.md, the same file GitHub Pages serves — read only, never changed).
 */
function outgoData(): Plugin {
  const files = ['app/build.gradle.kts', 'LICENSE', 'docs/privacy.md'].map((f) => resolve(repo, f))
  return {
    name: 'outgo-data',
    resolveId: (id) => (id === VIRTUAL ? '\0' + VIRTUAL : undefined),
    load(id) {
      if (id !== '\0' + VIRTUAL) return
      files.forEach((f) => this.addWatchFile(f))
      const gradle = readFileSync(files[0], 'utf8')
      const version = /versionName\s*=\s*"([^"]+)"/.exec(gradle)?.[1] ?? ''
      const license = readFileSync(files[1], 'utf8').trim()
      const privacy = readFileSync(files[2], 'utf8').replace(/^---[\s\S]*?---\s*/, '')
      const section = (lang: string) => {
        const m = new RegExp(String.raw`<section id="${lang}"[^>]*>([\s\S]*?)</section>`).exec(privacy)
        return m ? (marked.parse(m[1].trim(), { async: false }) as string) : ''
      }
      return `export const version = ${JSON.stringify(version)};
export const license = ${JSON.stringify(license)};
export const privacy = ${JSON.stringify({ en: section('en'), vi: section('vi') })};`
    },
  }
}

export default defineConfig({
  plugins: [react(), outgoData()],
  server: { fs: { allow: [repo] } },
  build: {
    rollupOptions: {
      input: {
        main: resolve(import.meta.dirname, 'index.html'),
        license: resolve(import.meta.dirname, 'license/index.html'),
      },
    },
  },
})
