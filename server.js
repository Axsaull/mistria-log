import express from 'express';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const app = express();
const port = Number(process.env.PORT) || 8080;
const host = process.env.K_SERVICE ? '0.0.0.0' : '127.0.0.1';
const distDir = path.join(__dirname, 'dist');
const indexPath = path.join(distDir, 'index.html');

app.disable('x-powered-by');

app.get('/healthz', (_req, res) => {
  res.status(200).json({ status: 'ok' });
});

// Serve hashed Vite assets with long-term immutable caching
app.use(
  '/assets',
  express.static(path.join(distDir, 'assets'), {
    maxAge: '1y',
    immutable: true,
  })
);

// Serve static assets (manifest, icons, backdrops) with tuned caching
app.use(
  express.static(distDir, {
    index: false,
    dotfiles: 'allow',
    setHeaders(res, filePath) {
      if (
        filePath.endsWith('.html') ||
        filePath.endsWith('.webmanifest') ||
        filePath.endsWith('sw.js')
      ) {
        res.setHeader('Cache-Control', 'no-cache, must-revalidate');
      } else if (/\.(webp|jpg|jpeg|png|svg|ico)$/i.test(filePath)) {
        res.setHeader(
          'Cache-Control',
          'public, max-age=86400, stale-while-revalidate=604800'
        );
      } else {
        res.setHeader('Cache-Control', 'public, max-age=300');
      }
    },
  })
);

// SPA fallback with revalidation (keeping bfcache intact)
app.get('*', (_req, res) => {
  res.setHeader('Cache-Control', 'no-cache, must-revalidate');
  res.sendFile(indexPath);
});

app.listen(port, host, () => {
  console.log(`Mistria Log listening at http://localhost:${port}`);
});
