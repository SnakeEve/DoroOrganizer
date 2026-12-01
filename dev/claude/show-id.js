// Usage: node dev/claude/show-id.js <id> [clause] [--history]
// Prints where an id is defined and its definition line, or only one numbered clause of it, so that a session
// reads one DEC clause instead of a whole long row (DEC-121). Examples:
//   node dev/claude/show-id.js DEC-120 11     clause (11) of DEC-120
//   node dev/claude/show-id.js T49            SPEC row T49
//   node dev/claude/show-id.js M-37           the M-37 item of testing.md
// Ids: DEC-n, Qn (docs/decisions.md); Tn, Bn, Vn (SPEC.md); I-n, L-n, M-n, P-n (docs/testing.md); FF-n, X-n, S-n, R-n
// (docs/future-features.md); CS-n (docs/db-lifecycle.md); any other "| ID |" table row in a tracked doc.
// dev/claude/HISTORY.md is searched only with --history. Exit 0 found, 1 not found, 2 usage.
'use strict';
const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');

function docs(root, withHistory) {
  const out = execFileSync('git', ['-C', root, 'ls-files', '--cached', '--others', '--exclude-standard', '*.md'], { encoding: 'utf8' });
  return out.split('\n').filter(f => f && fs.existsSync(path.join(root, f)) && (withHistory || f !== 'dev/claude/HISTORY.md'));
}
function esc(s) { return s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'); }
function definitionPatterns(id) {
  const e = esc(id);
  return [
    new RegExp('^\\|\\s*' + e + '\\s*\\|'),            // table row: | DEC-120 |, | I-58 |, | FF-19 |
    new RegExp('^' + e + '\\|'),                       // SPEC section T and B rows: T49|, B11|
    new RegExp('^' + e + ':'),                         // SPEC section V rows: V49:
    new RegExp('^- \\[[ xX]\\] ' + e + '\\b'),          // checklist items: - [ ] M-37
  ];
}
// A top-level clause marker "(n) " starts a cell or follows ". ", ": " or "; "; "DEC-103 (6)" is a reference, not a marker.
function clauseOf(line, n) {
  const re = /(^|\| |[.:;] )\((\d+)\) /g;
  const marks = [];
  let m;
  while ((m = re.exec(line))) marks.push({ n: +m[2], at: m.index + m[1].length });
  const start = marks.find(x => x.n === n);
  if (!start) return null;
  const next = marks.find(x => x.at > start.at && x.n === n + 1);
  let end = next ? next.at : line.length;
  if (!next) { const cell = line.indexOf(' | ', start.at); if (cell >= 0) end = cell; }
  return line.slice(start.at, end).replace(/\s+$/, '');
}
function find(root, id, withHistory) {
  const hits = [];
  const pats = definitionPatterns(id);
  for (const f of docs(root, withHistory)) {
    const lines = fs.readFileSync(path.join(root, f), 'utf8').split('\n');
    lines.forEach((l, i) => { if (pats.some(p => p.test(l))) hits.push({ file: f, line: i + 1, text: l }); });
  }
  return hits;
}
module.exports = { find, clauseOf, definitionPatterns };

if (require.main === module) {
  const args = process.argv.slice(2).filter(a => a !== '--history');
  const withHistory = process.argv.includes('--history');
  const [id, clause] = args;
  if (!id || (clause !== undefined && !/^\d+$/.test(clause))) {
    console.error('usage: node dev/claude/show-id.js <id> [clause] [--history]');
    process.exit(2);
  }
  const root = path.resolve(__dirname, '..', '..');
  const hits = find(root, id, withHistory);
  if (!hits.length) { console.error(`${id}: no definition found`); process.exit(1); }
  for (const h of hits) {
    if (clause === undefined) { console.log(`${h.file}:${h.line}\n${h.text}\n`); continue; }
    const c = clauseOf(h.text, +clause);
    console.log(c ? `${h.file}:${h.line} ${id} (${clause})\n${c}\n` : `${h.file}:${h.line}: ${id} has no clause (${clause})\n`);
  }
}
