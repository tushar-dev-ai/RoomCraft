# RoomCraft Website & Web Application

This standalone static bundle (`index.html`, `styles.css`, `app.js`, `fonts/`, `images/`) requires no build step.

## Features
- **Marketing Website** (`#site`) showcasing RoomCraft features and curated interior blueprints
- **Interactive Web Studio** (`#home`, `#studio/<id>`, `#ideas`, `#security`, `#profile`)
- **2D Plan / Styled / Isometric 3D** drag-and-drop floor plan editor
- **Ctrl+K Command Palette**, **3-step New Room Wizard**, **Autosaved Drafts**, **Bulk Actions**, **Search & Filters**, **Tooltips**, and **7 Country/Currency formats**
- **Trust Center** with expiring signed share link generator/verifier, HTTPS-only URL guard, account limits, live event stream, and SHA-256 hash-chained activity log

## Mobile Web App (PWA)
- Includes `manifest.webmanifest`, offline `sw.js`, and a sticky bottom navigation bar on mobile screens (`<= 780px`).
- When hosted over HTTPS, users can tap **Add to Home Screen** on Android Chrome or iOS Safari to install RoomCraft Web like a standalone mobile app.

## Hosting
Deploy the `web/` folder directly to any static host:
- **Firebase Hosting**: Set `"hosting": { "public": "web" }` in `firebase.json`, then run `firebase deploy --only hosting`.
- **Netlify / Vercel / GitHub Pages**: Upload or point the publish directory to `web/`.

