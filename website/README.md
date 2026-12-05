# Outgo website

Static landing page for Outgo (React + TypeScript + Vite, no server). Two pages:

- `/` — Home, About and Download sections
- `/license/` — the MIT license and the privacy policy

Nothing is copied by hand from the rest of the repo: at build time `vite.config.ts` reads the
app version (`app/build.gradle.kts`), `LICENSE` and `docs/privacy.md` (the GitHub Pages policy,
read only). The phone screenshots in `public/screens/` are WebP copies of `docs/*.png`.

```bash
npm install
npm run dev       # http://localhost:5173
npm run build     # -> dist/
npm run preview   # serve dist/ locally
```

## Cloudflare Pages

- Root directory: `website`
- Build command: `npm run build`
- Build output directory: `dist`

The build reads files outside `website/`, so deploy from the whole repo (the default for a Git
connection), not from an upload of this folder alone.
