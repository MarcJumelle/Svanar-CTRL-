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

const escapeHtml = (value) =>
  String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');

function renderHtml(data) {
  const statusOk = data.missing.length === 0 && data.packageMismatches.length === 0;
  const fileItems = data.files
    .filter((f) => !f.startsWith('scripts/') && f !== 'package.json' && f !== 'metadata.json')
    .map((f) => `<li><code>${escapeHtml(f)}</code></li>`)
    .join('\n');

  return `<!doctype html>
<html lang="fr">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>Svanar Control — Dépôt Android prêt pour GitHub Actions</title>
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
    .wrap { max-width: 820px; margin: 0 auto; }
    .card {
      background: #16181B;
      border: 1px solid rgba(255,255,255,0.09);
      border-radius: 20px;
      padding: 24px;
      margin-bottom: 16px;
    }
    h1 { margin: 4px 0 8px; font-size: 26px; letter-spacing: -0.02em; }
    h2 { margin: 0 0 12px; font-size: 16px; color: #F4F2EE; }
    .eyebrow { color: #E2BE7D; font-size: 12px; font-weight: 600; margin: 0; }
    .muted { color: #9BA0A8; font-size: 14px; margin: 0; }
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
    ol { margin: 0; padding-left: 20px; color: #D7D9DE; font-size: 14px; }
    ol li { margin-bottom: 6px; }
    .files {
      list-style: none;
      margin: 0;
      padding: 0;
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
      gap: 6px 14px;
      max-height: 360px;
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
      <p class="eyebrow">HIFIMAN Svanar Wireless · 1re génération</p>
      <h1>Svanar Control (Projet Android)</h1>
      <p class="muted">
        Ce dépôt contient l’application Android native <strong>Kotlin + Jetpack Compose</strong>
        (EQ global <strong>Tidal / LDAC</strong> via <code>DynamicsProcessing</code>, détection Bluetooth,
        batterie HFP, tests JUnit, Android Lint et CI GitHub Actions).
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
      <h2>Générer l’APK sur GitHub</h2>
      <ol>
        <li>Poussez ce dépôt sur GitHub (ou utilisez le bouton GitHub d’AI Studio).</li>
        <li>Ouvrez l’onglet <strong>Actions</strong> : le workflow <code>android-ci.yml</code> lance les tests, Android Lint et compile les APK.</li>
        <li>Téléchargez l’artifact <code>svanar-control-debug-apk</code> puis installez <code>app-debug.apk</code> sur votre téléphone Android.</li>
      </ol>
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
  const latest = inspectProject();
  res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
  res.end(renderHtml(latest));
});

server.listen(port, '0.0.0.0', () => {
  console.log(`Svanar Control Android repo preview listening on http://localhost:${port}`);
});
