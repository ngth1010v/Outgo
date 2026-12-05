/// <reference types="vite/client" />

declare module 'virtual:outgo' {
  /** versionName from app/build.gradle.kts */
  export const version: string
  /** The repo's LICENSE file, plain text. */
  export const license: string
  /** docs/privacy.md rendered to HTML, one string per language. */
  export const privacy: { en: string; vi: string }
}
