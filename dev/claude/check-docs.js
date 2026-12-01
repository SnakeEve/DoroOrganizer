// Usage: node check-docs.js <repoRoot>
// Checks every Markdown file git tracks or would track (git ls-files --cached --others --exclude-standard):
//   relative links + anchors (GitHub slug rules), DEC/Q references vs decisions.md, leftover "pending decision" notes,
//   and DEC-121's rules for current docs (every file except dev/claude/HISTORY.md and the owner's stakeholder spec):
//   no git-derived state phrases, no commit hashes, and the size budgets of the always-read files.
const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');
const root = process.argv[2];
if (!root) { console.error('usage: node check-docs.js <repoRoot>'); process.exit(2); }

const HISTORY = 'dev/claude/HISTORY.md';
const OWNER_SPEC = 'stakeholder-notepad-spec.md';
const files = execFileSync('git', ['-C', root, 'ls-files', '--cached', '--others', '--exclude-standard', '*.md'], { encoding: 'utf8' })
  .split('\n').filter(f => f && fs.existsSync(path.join(root, f))).sort();
const current = f => f !== HISTORY && f !== OWNER_SPEC;

function slug(h) {
  return h.trim().toLowerCase()
    .replace(/<[^>]+>/g, '')
    .replace(/[^\p{L}\p{N}\s_-]/gu, '')
    .replace(/\s/g, '-');
}
const anchors = {};
const texts = {};
for (const f of files) {
  const t = fs.readFileSync(path.join(root, f), 'utf8');
  texts[f] = t;
  const seen = {};
  const set = new Set();
  let inFence = false;
  for (const line of t.split(/\r?\n/)) {
    if (/^\s*```/.test(line)) { inFence = !inFence; continue; }
    if (inFence) continue;
    const m = /^(#{1,6})\s+(.*)$/.exec(line);
    if (!m) continue;
    const text = m[2].replace(/`/g, '').replace(/\[([^\]]*)\]\([^)]*\)/g, '$1');
    let s = slug(text);
    if (seen[s] !== undefined) { seen[s]++; s = s + '-' + seen[s]; } else seen[s] = 0;
    set.add(s);
  }
  anchors[f] = set;
}

let problems = 0;
const report = msg => { console.log(msg); problems++; };
for (const f of files) {
  const t = texts[f];
  const noCode = t.replace(/```[\s\S]*?```/g, '').replace(/`[^`\n]*`/g, '');
  const re = /\[[^\]]*\]\(([^)\s]+)\)/g;
  let m;
  while ((m = re.exec(noCode))) {
    const target = m[1];
    if (/^(https?:|mailto:)/.test(target)) continue;
    const [p, a] = target.split('#');
    const resolved = p ? path.posix.normalize(path.posix.join(path.posix.dirname(f), p)) : f;
    if (!anchors[resolved]) {
      if (!fs.existsSync(path.join(root, resolved))) report(`BROKEN FILE  ${f} -> ${target}`);
      continue;
    }
    if (a && !anchors[resolved].has(a.toLowerCase())) report(`BROKEN ANCHOR ${f} -> ${target}`);
  }
}

const dec = texts['docs/decisions.md'];
const decDefined = new Set([...dec.matchAll(/^\|\s*(DEC-\d+)\s*\|/gm)].map(x => x[1]));
const qDefined = new Set([...dec.matchAll(/^\|\s*(Q\d+)\s*\|/gm)].map(x => x[1]));
for (const f of files) {
  if (f === OWNER_SPEC) continue;
  const refs = new Set([...texts[f].matchAll(/\bDEC-(\d+)\b/g)].map(x => 'DEC-' + x[1]));
  for (const r of refs) if (!decDefined.has(r)) report(`UNDEFINED ${r} in ${f}`);
  const qrefs = new Set([...texts[f].matchAll(/\bQ(\d{1,2})\b/g)].map(x => 'Q' + x[1]));
  for (const r of qrefs) if (!qDefined.has(r)) report(`UNDEFINED ${r} in ${f}`);
}

const pending = /(not yet recorded|needs this one added|needs the matching amendment|needs a decision entry|does not yet name|decisions\.md needs|amendment (requested|needed|pending))/i;
// DEC-121 (3): git already knows these; current docs never state them.
// Git-specific wording only: "push" alone also means a navigation push (architecture.md, Navigator.open).
const gitState = /\b(unpushed|commits? ahead|ahead of origin|local only until|last updated|pushed to (github|origin|the remote)|main is pushed)\b/i;
const commitHash = /\b(?=[0-9a-f]*[a-f])(?=[0-9a-f]*[0-9])[0-9a-f]{7}\b/;
for (const f of files) {
  if (f === HISTORY) continue;
  texts[f].split(/\r?\n/).forEach((line, i) => {
    if (pending.test(line)) report(`PENDING NOTE ${f}:${i + 1}: ${line.slice(0, 160)}`);
    if (!current(f)) return;
    const g = gitState.exec(line);
    if (g) report(`GIT STATE ${f}:${i + 1}: "${g[0]}" (DEC-121: ask git, do not write it)`);
    const h = commitHash.exec(line);
    if (h) report(`COMMIT HASH ${f}:${i + 1}: ${h[0]} (DEC-121: name the task or decision; commits belong in ${HISTORY})`);
  });
}

// Every doc must stay plain LF text: a NUL, CR or other control byte makes grep treat the file as binary or hides
// matches from the documented reading procedure (CLAUDE.md, "Reading the docs").
for (const f of files) {
  const m = /[\x00-\x08\x0B-\x1F\x7F]/.exec(texts[f]);
  if (m) report(`CONTROL BYTE ${f}:${texts[f].slice(0, m.index).split('\n').length}: 0x${m[0].charCodeAt(0).toString(16).padStart(2, '0')} (docs are plain LF text)`);
}

// DEC-121 (6): budgets of the files every session reads at start-up.
const bytes = s => Buffer.byteLength(s, 'utf8');
const budget = (what, n, max) => { if (n > max) report(`BUDGET ${what}: ${n} B > ${max} B (DEC-121)`); return n; };
const sizes = [];
if (texts['CLAUDE.md'] !== undefined) sizes.push('CLAUDE.md ' + budget('CLAUDE.md', bytes(texts['CLAUDE.md']), 8000) + ' B');
const handoff = texts['dev/claude/HANDOFF.md'];
if (handoff !== undefined) {
  const lines = handoff.split('\n');
  const at = n => lines.findIndex(l => new RegExp('^## ' + n + '\\.').test(l));
  const upto = idx => bytes(lines.slice(0, idx).join('\n'));
  const s1 = at(1), s2 = at(2), s3 = at(3);
  if (s1 < 0 || s2 < 0 || s3 < 0) report('BUDGET dev/claude/HANDOFF.md: sections 1, 2 and 3 must exist (## 1., ## 2., ## 3.)');
  else {
    sizes.push('HANDOFF § 0–§ 2 ' + budget('dev/claude/HANDOFF.md § 0 to § 2 (the start-up read)', upto(s3), 20000) + ' B');
    sizes.push('§ 1 ' + budget('dev/claude/HANDOFF.md § 1', upto(s2) - upto(s1), 12000) + ' B');
  }
}

console.log(`files checked: ${files.length}`);
console.log(`decisions defined: ${decDefined.size} (${[...decDefined].sort((x, y) => +x.slice(4) - +y.slice(4)).join(' ')})`);
console.log(`owner questions defined: ${qDefined.size}`);
console.log(`start-up budgets: ${sizes.join(', ')}`);
console.log(problems ? `PROBLEMS: ${problems}` : 'ALL CHECKS PASSED');
process.exitCode = problems ? 1 : 0;
