import fs from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { spawn } from 'node:child_process';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const input = path.join(root, 'docs', 'TECHNICAL_DOCUMENTATION_AND_DEVELOPER_MANUAL.md');
const htmlOutput = path.join(root, 'docs', 'TECHNICAL_DOCUMENTATION_AND_DEVELOPER_MANUAL.html');
const pdfOutput = path.join(root, 'docs', 'Technical Documentation and Developer Manual.pdf');

function escapeHtml(value) {
  return String(value)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;');
}

function escapeAttribute(value) {
  return escapeHtml(value).replaceAll("'", '&#39;');
}

function slugify(value) {
  return value
    .toLowerCase()
    .replace(/<[^>]+>/g, '')
    .replace(/[`*_]/g, '')
    .replace(/[^a-z0-9\s-]/g, '')
    .trim()
    .replace(/\s+/g, '-');
}

function inlineMarkdown(text) {
  let output = escapeHtml(text);
  output = output.replace(/`([^`]+)`/g, '<code>$1</code>');
  output = output.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>');
  output = output.replace(/\[([^\]]+)\]\(([^)]+)\)/g, (_, label, href) => {
    return `<a href="${escapeAttribute(href)}">${label}</a>`;
  });
  return output;
}

function splitTableRow(line) {
  return line
    .trim()
    .replace(/^\|/, '')
    .replace(/\|$/, '')
    .split('|')
    .map((cell) => inlineMarkdown(cell.trim()));
}

function parseTable(lines, start) {
  const header = lines[start];
  const separator = lines[start + 1] || '';
  const separatorPattern = /^\s*\|?\s*:?-{3,}:?\s*(\|\s*:?-{3,}:?\s*)+\|?\s*$/;

  if (!/^\s*\|.*\|\s*$/.test(header) || !separatorPattern.test(separator)) {
    return null;
  }

  const rows = [];
  let index = start;
  while (index < lines.length && /^\s*\|.*\|\s*$/.test(lines[index])) {
    if (index !== start + 1) {
      rows.push(splitTableRow(lines[index]));
    }
    index += 1;
  }

  const headerCells = rows.shift() || [];
  let html = '<table><thead><tr>';
  html += headerCells.map((cell) => `<th>${cell}</th>`).join('');
  html += '</tr></thead><tbody>';

  for (const row of rows) {
    html += '<tr>' + row.map((cell) => `<td>${cell}</td>`).join('') + '</tr>';
  }

  html += '</tbody></table>';
  return { html, next: index };
}

function markdownToHtml(markdown) {
  const lines = markdown.replace(/\r\n/g, '\n').split('\n');
  const html = [];
  let index = 0;
  let inCode = false;
  let codeLanguage = '';
  let codeBuffer = [];
  let listType = null;

  function closeList() {
    if (listType) {
      html.push(`</${listType}>`);
      listType = null;
    }
  }

  while (index < lines.length) {
    const line = lines[index];
    const fence = line.match(/^```\s*([^\s]*)\s*$/);

    if (fence) {
      if (!inCode) {
        closeList();
        inCode = true;
        codeLanguage = fence[1] || '';
        codeBuffer = [];
      } else {
        const code = codeBuffer.join('\n');
        if (codeLanguage === 'mermaid') {
          html.push(`<div class="diagram-block"><div class="diagram-title">Diagram</div><pre class="mermaid">${escapeHtml(code)}</pre></div>`);
        } else {
          html.push(`<pre><code class="language-${escapeAttribute(codeLanguage)}">${escapeHtml(code)}</code></pre>`);
        }
        inCode = false;
        codeLanguage = '';
        codeBuffer = [];
      }
      index += 1;
      continue;
    }

    if (inCode) {
      codeBuffer.push(line);
      index += 1;
      continue;
    }

    if (!line.trim()) {
      closeList();
      index += 1;
      continue;
    }

    const table = parseTable(lines, index);
    if (table) {
      closeList();
      html.push(table.html);
      index = table.next;
      continue;
    }

    const heading = line.match(/^(#{1,6})\s+(.+)$/);
    if (heading) {
      closeList();
      const level = heading[1].length;
      const text = heading[2].trim();
      html.push(`<h${level} id="${slugify(text)}">${inlineMarkdown(text)}</h${level}>`);
      index += 1;
      continue;
    }

    const unordered = line.match(/^\s*[-*]\s+(.+)$/);
    if (unordered) {
      if (listType !== 'ul') {
        closeList();
        html.push('<ul>');
        listType = 'ul';
      }
      html.push(`<li>${inlineMarkdown(unordered[1])}</li>`);
      index += 1;
      continue;
    }

    const ordered = line.match(/^\s*\d+\.\s+(.+)$/);
    if (ordered) {
      if (listType !== 'ol') {
        closeList();
        html.push('<ol>');
        listType = 'ol';
      }
      html.push(`<li>${inlineMarkdown(ordered[1])}</li>`);
      index += 1;
      continue;
    }

    closeList();
    const paragraph = [line.trim()];
    index += 1;

    while (
      index < lines.length &&
      lines[index].trim() &&
      !/^#{1,6}\s+/.test(lines[index]) &&
      !/^```/.test(lines[index]) &&
      !/^\s*[-*]\s+/.test(lines[index]) &&
      !/^\s*\d+\.\s+/.test(lines[index]) &&
      !parseTable(lines, index)
    ) {
      paragraph.push(lines[index].trim());
      index += 1;
    }

    html.push(`<p>${inlineMarkdown(paragraph.join(' '))}</p>`);
  }

  closeList();
  return html.join('\n');
}

function buildHtml(body) {
  return `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Technical Documentation and Developer User Manual</title>
<style>
:root { color-scheme: light; --ink:#1f2937; --muted:#5b6472; --line:#d8dee8; --soft:#f6f8fb; --accent:#0f766e; --accent-2:#1d4ed8; }
* { box-sizing: border-box; }
body { margin: 0; font-family: "Segoe UI", Arial, sans-serif; color: var(--ink); background: #fff; line-height: 1.48; font-size: 13.5px; }
main { max-width: 1100px; margin: 0 auto; padding: 42px 52px 64px; }
h1 { font-size: 32px; line-height: 1.12; margin: 0 0 18px; padding-bottom: 16px; border-bottom: 4px solid var(--accent); color:#0f172a; }
h2 { font-size: 23px; margin: 34px 0 14px; padding-bottom: 7px; border-bottom: 1px solid var(--line); color:#111827; page-break-after: avoid; }
h3 { font-size: 17px; margin: 24px 0 10px; color:#243147; page-break-after: avoid; }
p { margin: 9px 0; }
a { color: var(--accent-2); text-decoration: none; }
code { font-family: Consolas, "Courier New", monospace; background: #eef2f7; padding: 1px 4px; border-radius: 4px; font-size: 0.92em; }
pre { white-space: pre-wrap; word-break: break-word; overflow-wrap: anywhere; background: #111827; color: #e5e7eb; border-radius: 8px; padding: 14px 16px; font-size: 12px; line-height: 1.45; margin: 12px 0 18px; }
pre code { background: transparent; color: inherit; padding: 0; border-radius: 0; }
table { width: 100%; border-collapse: collapse; margin: 12px 0 20px; font-size: 12.5px; page-break-inside: avoid; }
th, td { border: 1px solid var(--line); padding: 7px 9px; vertical-align: top; }
th { background: #eef5f4; color:#0f172a; text-align: left; }
tr:nth-child(even) td { background: #fbfcfe; }
ul, ol { margin: 8px 0 14px 24px; padding: 0; }
li { margin: 4px 0; }
.diagram-block { border: 1px solid var(--line); border-radius: 8px; padding: 12px; margin: 14px 0 22px; background: #fcfdfd; page-break-inside: avoid; }
.diagram-title { color: var(--muted); font-weight: 700; font-size: 12px; text-transform: uppercase; letter-spacing: .06em; margin-bottom: 8px; }
.diagram-block pre { background: #f8fafc; color: #1f2937; border: 1px dashed #cbd5e1; margin: 0; }
blockquote { border-left: 4px solid var(--accent); margin: 12px 0; padding: 8px 14px; background: var(--soft); color: var(--muted); }
@page { size: A4; margin: 16mm 12mm; }
@media print {
  main { max-width: none; padding: 0; }
  h1 { font-size: 28px; }
  table, pre, .diagram-block { break-inside: avoid; }
  a { color: #111827; }
}
</style>
</head>
<body>
<main>
${body}
</main>
<script type="module">
  try {
    const mermaid = await import('https://cdn.jsdelivr.net/npm/mermaid@10/dist/mermaid.esm.min.mjs');
    mermaid.default.initialize({ startOnLoad: false, theme: 'neutral', securityLevel: 'loose' });
    await mermaid.default.run({ querySelector: '.mermaid' });
  } catch (error) {
    console.warn('Mermaid rendering unavailable; keeping diagram source blocks.', error);
  } finally {
    document.body.dataset.ready = 'true';
  }
</script>
</body>
</html>`;
}

async function findChrome() {
  const candidates = [
    'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
    'C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe',
    'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
    'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  ];

  for (const candidate of candidates) {
    try {
      await fs.access(candidate);
      return candidate;
    } catch {
      // Try the next known browser path.
    }
  }

  throw new Error('Could not find Chrome or Edge. Install one of them or add it to PATH.');
}

async function runChrome(chromePath, htmlFile, pdfFile) {
  const profileDir = path.join(root, '.tmp', 'chrome-pdf-profile');
  await fs.rm(profileDir, { recursive: true, force: true });
  await fs.mkdir(profileDir, { recursive: true });

  const args = [
    '--headless=new',
    '--disable-gpu',
    '--no-sandbox',
    '--disable-dev-shm-usage',
    '--allow-file-access-from-files',
    '--run-all-compositor-stages-before-draw',
    '--virtual-time-budget=12000',
    `--user-data-dir=${profileDir}`,
    `--print-to-pdf=${pdfFile}`,
    pathToFileURL(htmlFile).href,
  ];

  await new Promise((resolve, reject) => {
    const child = spawn(chromePath, args, { stdio: 'inherit' });
    child.on('error', reject);
    child.on('exit', (code) => {
      if (code === 0) resolve();
      else reject(new Error(`Chrome exited with code ${code}`));
    });
  });

  await fs.rm(profileDir, { recursive: true, force: true });
}

const markdown = await fs.readFile(input, 'utf8');
const html = buildHtml(markdownToHtml(markdown));
await fs.writeFile(htmlOutput, html, 'utf8');

const chrome = await findChrome();
await runChrome(chrome, htmlOutput, pdfOutput);

console.log(`Generated HTML: ${htmlOutput}`);
console.log(`Generated PDF: ${pdfOutput}`);
