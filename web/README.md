# GOBLE Website

Single-file website (`index.html`) for the GOBLE app, made by **Mido**.

- Landing screen with two choices: **تحميل التطبيق** (Download) and **استخدام أونلاين** (Use online).
- Download button always points to the latest APK: it reads `GET https://goble.mido11mb.workers.dev/version` (`updateUrl`) and falls back to `https://github.com/mido-mb/goble-downloads/releases/latest/download/GOBLE.apk`.
- Online chat uses the **same server as the app**: `POST https://goble.mido11mb.workers.dev/v1/chat/stream` (SSE streaming, optional web search). No API keys or secrets in the page; the Gemini key stays server-side in the Cloudflare Worker.
- Arabic RTL interface matching the app: home, chat, tools, settings; HTML artifact preview included.

## Publishing

This repo is private, so the public copy is hosted with GitHub Pages from the public `mido-mb/goble-downloads` repo (root `index.html`):

**https://mido-mb.github.io/goble-downloads/**

Keep that copy in sync with `web/index.html` when the site changes.
