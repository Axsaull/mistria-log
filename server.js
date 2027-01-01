import express from 'express';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { registerChatRoutes } from './server-chat.js';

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

registerChatRoutes(app);

app.get('/.well-known/assetlinks.json', (_req, res) => {
  const filePath = path.join(distDir, '.well-known', 'assetlinks.json');
  res.setHeader('Content-Type', 'application/json; charset=utf-8');
  res.setHeader('Cache-Control', 'no-cache');
  res.sendFile(filePath);
});

app.get('/downloads/mistria-log.apk', (_req, res) => {
  const apkPath = path.join(distDir, 'downloads', 'mistria-log.apk');
  if (!fs.existsSync(apkPath)) {
    res.status(404).json({ error: 'APK not found' });
    return;
  }
  res.setHeader('Content-Type', 'application/vnd.android.package-archive');
  res.setHeader(
    'Content-Disposition',
    'attachment; filename="mistria-log.apk"'
  );
  res.setHeader('Cache-Control', 'no-cache');
  res.sendFile(apkPath);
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
