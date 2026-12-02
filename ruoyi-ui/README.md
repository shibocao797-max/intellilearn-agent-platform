# IntelliLearn Admin Frontend

The administration frontend extends RuoYi-Vue and uses Vue 2, Vue CLI, Vuex, and Element UI. The student application is maintained separately in `../edu-ai-vue3`.

## Development

From the repository root:

```bash
cd ruoyi-ui
npm ci
npm run dev
```

The default development proxy targets `http://localhost:18081`. See `.env.development` and `vue.config.js` for the API prefix, target, and port configuration. Configure and start the backend using the root [README](../README.md).

## Production Build

```bash
npm run build:prod
```

To build with staging settings:

```bash
npm run build:stage
```

Build output is written to `dist/` and must not be committed. Configure the deployment reverse proxy and API prefix before serving the static files.

## Contributions

Use English for documentation, commit messages, pull requests, and repository examples. Preserve upstream license attribution. Never place real API credentials or private data in frontend environment files; values shipped to a browser are public.
