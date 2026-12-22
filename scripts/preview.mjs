import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';

const rootDir = process.cwd();
const isCheckOnly = process.argv.includes('--check');

function walk(dir, results = []) {
  if (!fs.existsSync(dir)) return results;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (entry.name === '.git' || entry.name === 'node_modules') continue;
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      walk(full, results);
    } else {
      results.push(path.relative(rootDir, full).replace(/\\/g, '/'));
    }
  }
  return results;
}

function inspectProject() {
  const files = walk(rootDir).sort();
  const requiredFiles = [
    'settings.gradle.kts',
    'build.gradle.kts',
    'app/build.gradle.kts',
    'app/src/main/AndroidManifest.xml',
    'gradle/libs.versions.toml',
    '.github/workflows/android-ci.yml',
    'README.md',
  ];

  const missing = requiredFiles.filter((f) => !fs.existsSync(path.join(rootDir, f)));
  const kotlinFiles = files.filter((f) => f.endsWith('.kt'));
  const testFiles = kotlinFiles.filter((f) => f.startsWith('app/src/test/'));
  const xmlFiles = files.filter((f) => f.endsWith('.xml'));

  const packageMismatches = [];
  for (const rel of kotlinFiles) {
    const content = fs.readFileSync(path.join(rootDir, rel), 'utf8');
    const match = content.match(/^package\s+([\w.]+)/m);
    if (!match) {
      packageMismatches.push(`${rel} (missing package)`);
      continue;
    }
    const expectedDir = match[1].replace(/\./g, '/');
    const actualDir = path.posix.dirname(rel);
    if (!actualDir.endsWith(expectedDir)) {
      packageMismatches.push(`${rel} (${match[1]})`);
    }
  }

  return {
    files,
    missing,
    kotlinCount: kotlinFiles.length,
    testCount: testFiles.length,
    xmlCount: xmlFiles.length,
    packageMismatches,
  };
}

const report = inspectProject();

if (isCheckOnly) {
  if (report.missing.length > 0 || report.packageMismatches.length > 0) {
    if (report.missing.length > 0) {
      console.error('Missing required Android files:', report.missing.join(', '));
    }
    if (report.packageMismatches.length > 0) {
      console.error('Kotlin package mismatches:', report.packageMismatches.join(', '));
    }
    process.exit(1);
  }
  console.log(
    `Android project check OK: ${report.kotlinCount} Kotlin files (${report.testCount} tests), ${report.xmlCount} XML files.`
  );
  process.exit(0);
}

const port = Number(process.env.PORT) || 3000;
const imagesDir = path.join(rootDir, 'src/assets/images');

function findImage(prefix) {
  if (!fs.existsSync(imagesDir)) return null;
  const match = fs.readdirSync(imagesDir).find((f) => f.startsWith(prefix) && f.endsWith('.jpg'));
  return match || null;
}

const escapeHtml = (value) =>
  String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');

function renderHtml(data) {
  const statusOk = data.missing.length === 0 && data.packageMismatches.length === 0;
  const finalIcon = findImage('svanar_control_icon_final_v3');
  const fileItems = data.files
    .filter((f) => !f.startsWith('scripts/') && !f.startsWith('src/assets/') && f !== 'package.json' && f !== 'metadata.json')
    .map((f) => `<li><code>${escapeHtml(f)}</code></li>`)
    .join('\n');

  return `<!doctype html>
<html lang="fr">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>Svanar Control — Icône finale intégrée</title>
  <style>
    :root { color-scheme: dark; }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
      background: #0E0F11;
      color: #F4F2EE;
      line-height: 1.55;
      padding: 24px 16px 48px;
    }
    .wrap { max-width: 960px; margin: 0 auto; }
    .card {
      background: #16181B;
      border: 1px solid rgba(255,255,255,0.09);
      border-radius: 22px;
      padding: 24px;
      margin-bottom: 18px;
    }
    h1 { margin: 4px 0 8px; font-size: 26px; letter-spacing: -0.02em; }
    h2 { margin: 0 0 10px; font-size: 18px; color: #F4F2EE; }
    .eyebrow { color: #E2BE7D; font-size: 12px; font-weight: 600; margin: 0; }
    .muted { color: #9BA0A8; font-size: 14px; margin: 0; }
    .showcase {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
      gap: 18px;
    }
    .preview-box {
      background: #0E0F11;
      border: 1px solid rgba(255,255,255,0.08);
      border-radius: 18px;
      padding: 18px;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      text-align: center;
    }
    .icon-frame {
      width: 170px;
      height: 170px;
      overflow: hidden;
      display: flex;
      align-items: center;
      justify-content: center;
      border: 1px solid rgba(255,255,255,0.12);
    }
    .icon-frame.tiny { width: 64px; height: 64px; }
    .icon-frame img {
      width: 120%;
      height: 120%;
      object-fit: cover;
      display: block;
    }
    .master { width: 170px; height: 170px; border-radius: 14px; display: block; border: 1px solid rgba(255,255,255,0.12); }
    .squircle { border-radius: 26%; }
    .circle { border-radius: 50%; }
    .preview-box h3 { margin: 14px 0 4px; font-size: 15px; color: #E2BE7D; }
    .stats {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
      gap: 12px;
      margin-top: 18px;
    }
    .stat {
      background: #0E0F11;
      border: 1px solid rgba(255,255,255,0.07);
      border-radius: 14px;
      padding: 14px;
    }
    .stat-num { font-family: ui-monospace, SFMono-Regular, monospace; font-size: 22px; color: #D4A85C; }
    .stat-label { font-size: 12px; color: #9BA0A8; margin-top: 2px; }
    .files {
      list-style: none;
      margin: 0;
      padding: 0;
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
      gap: 6px 14px;
      max-height: 300px;
      overflow-y: auto;
    }
    code {
      font-family: ui-monospace, SFMono-Regular, monospace;
      font-size: 12px;
      color: #D7D9DE;
    }
    .ok { color: #D4A85C; font-weight: 600; }
    .err { color: #E57A60; font-weight: 600; }
  </style>
</head>
<body>
  <main class="wrap">
    <section class="card">
      <p class="eyebrow">HIFIMAN Svanar Wireless · Icône Android finale intégrée</p>
      <h1>Svanar Control — Typo 2 graissée</h1>
      <p class="muted">
        Intégrée dans <code>ic_launcher_art.jpg</code>, <code>ic_launcher.xml</code>, <code>ic_launcher_round.xml</code>
        et les icônes de secours <code>mipmap-xxxhdpi</code>.
      </p>
      <div class="showcase" style="margin-top: 18px;">
        <div class="preview-box">
          ${finalIcon ? `<img class="master" src="/preview-assets/${encodeURIComponent(finalIcon)}" alt="Master icône Svanar Control" />` : ''}
          <h3>Master 1024×1024</h3>
          <p class="muted">Croquis B + typo bold bicolore.</p>
        </div>
        <div class="preview-box">
          <div class="icon-frame squircle">
            ${finalIcon ? `<img src="/preview-assets/${encodeURIComponent(finalIcon)}" alt="Aperçu squircle Samsung One UI" />` : ''}
          </div>
          <h3>Samsung One UI</h3>
          <p class="muted">Format squircle adaptatif.</p>
        </div>
        <div class="preview-box">
          <div class="icon-frame circle">
            ${finalIcon ? `<img src="/preview-assets/${encodeURIComponent(finalIcon)}" alt="Aperçu rond Android" />` : ''}
          </div>
          <h3>Android rond</h3>
          <p class="muted">Aucune lettre rognée.</p>
        </div>
        <div class="preview-box">
          <div class="icon-frame squircle tiny">
            ${finalIcon ? `<img src="/preview-assets/${encodeURIComponent(finalIcon)}" alt="Test lisibilité 64px" />` : ''}
          </div>
          <h3>Taille réelle (64 px)</h3>
          <p class="muted">Lisibilité sur l’écran d’accueil.</p>
        </div>
      </div>
    </section>

    <section class="card">
      <h2>État du projet Android</h2>
      <p class="muted">
        Inclut désormais les idées <strong>1 (Profil EQ auto par app)</strong>,
        <strong>2 (Tuile rapide Quick Settings & Widget)</strong> et
        <strong>3 (Égaliseur paramétrique PEQ & import AutoEQ .txt)</strong>.
      </p>
      <div class="stats">
        <div class="stat">
          <div class="stat-num">${data.kotlinCount}</div>
          <div class="stat-label">Fichiers Kotlin</div>
        </div>
        <div class="stat">
          <div class="stat-num">${data.testCount}</div>
          <div class="stat-label">Tests unitaires</div>
        </div>
        <div class="stat">
          <div class="stat-num">${data.xmlCount}</div>
          <div class="stat-label">Ressources XML</div>
        </div>
        <div class="stat">
          <div class="stat-num ${statusOk ? 'ok' : 'err'}">${statusOk ? 'OK' : 'Erreur'}</div>
          <div class="stat-label">Structure Gradle</div>
        </div>
      </div>
    </section>

    <section class="card">
      <h2>Fichiers du projet Android</h2>
      <ul class="files">${fileItems}</ul>
    </section>
  </main>
</body>
</html>`;
}

const server = http.createServer((req, res) => {
  if (req.url === '/health') {
    res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify({ ok: true, project: 'svanar-control-android' }));
    return;
  }
  if (req.url && req.url.startsWith('/preview-assets/')) {
    const fileName = path.basename(decodeURIComponent(req.url.replace('/preview-assets/', '')));
    const target = path.join(imagesDir, fileName);
    if (fs.existsSync(target) && fileName.endsWith('.jpg')) {
      res.writeHead(200, { 'Content-Type': 'image/jpeg', 'Cache-Control': 'no-cache' });
      fs.createReadStream(target).pipe(res);
      return;
    }
    res.writeHead(404);
    res.end('Not found');
    return;
  }
  const latest = inspectProject();
  res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
  res.end(renderHtml(latest));
});

server.listen(port, '0.0.0.0', () => {
  console.log(`Svanar Control Android repo preview listening on http://localhost:${port}`);
});
