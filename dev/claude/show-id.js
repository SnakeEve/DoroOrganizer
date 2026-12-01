// Usage: node dev/claude/show-id.js <id> [clause [item]] [--clauses] [--history]
//        node dev/claude/show-id.js --toc <file> [depth 1-6]
// Prints where an id is defined and its definition line, or only one numbered clause of it, so that a session
// reads one DEC clause instead of a whole long row (DEC-121). Examples:
//   node dev/claude/show-id.js DEC-120 11          clause (11) of DEC-120
//   node dev/claude/show-id.js DEC-120 9 v         item (v) of clause (9)
//   node dev/claude/show-id.js Q-A12               a T23 owner question (git-ignored guide, main laptop only)
//   node dev/claude/show-id.js DEC-119 --clauses   the clause numbers of DEC-119 with their first words
//   node dev/claude/show-id.js T49                 SPEC row T49
//   node dev/claude/show-id.js R-3 --history       an id of the old request list (it lives in dev/claude/HISTORY.md)
//   node dev/claude/show-id.js --toc docs/ui.md 3  the headings of ui.md down to ###, without code-fence comments
// Ids: DEC-n, Qn (docs/decisions.md); Tn, Bn, Vn (SPEC.md); I-n, L-n, M-n, P-n (docs/testing.md); FF-n, X-n, S-n, R-n
// (docs/future-features.md); CS-n (docs/db-lifecycle.md); any other "| ID |" table row in a tracked doc. A table row
// is printed under its table's header row. dev/claude/HISTORY.md is searched only with --history.
// Exit 0 found, 1 not found, 2 usage.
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
function clauseMarks(line) {
  const re = /(^|\| |[.:;] )\((\d+)\) /g;
  const marks = [];
  let m;
  while ((m = re.exec(line))) marks.push({ n: +m[2], at: m.index + m[1].length });
  // Keep the increasing chain 1, 2, 3, ... so that a stray "(4)" inside a clause is not taken for clause 4. When a
  // number occurs more than once after the previous clause, a clause starts with a capital, a backtick, a quote or a
  // digit, while a mention such as "(5) is the fix" does not: take the first such candidate, else the first one.
  const starts = k => /^[A-Z`"'“(0-9]/.test(line.slice(k.at + String(k.n).length + 3));
  const chain = [];
  for (;;) {
    const n = chain.length + 1, after = chain.length ? chain[chain.length - 1].at : -1;
    const cands = marks.filter(k => k.n === n && k.at > after);
    if (!cands.length) break;
    chain.push(cands.find(starts) || cands[0]);
  }
  return chain;
}
// Item (v), (b), ... inside a clause, up to its next sibling (roman numerals or letters).
const ROMAN = ['i', 'ii', 'iii', 'iv', 'v', 'vi', 'vii', 'viii', 'ix', 'x', 'xi', 'xii', 'xiii', 'xiv', 'xv'];
function subItemOf(clause, sub) {
  const at = clause.indexOf('(' + sub + ') ');
  if (at < 0) return null;
  const r = ROMAN.indexOf(sub);
  const next = r >= 0 ? ROMAN[r + 1] : (sub.length === 1 ? String.fromCharCode(sub.charCodeAt(0) + 1) : null);
  const end = next ? clause.indexOf('(' + next + ') ', at + 1) : -1;
  return clause.slice(at, end > at ? end : clause.length).replace(/[\s;,.]+$/, '');
}
// Q-A ids are T23's owner questions, kept in the git-ignored guide on the main laptop only.
const GUIDE = 'build/t23/MANUAL-GUIDE.md';
function findQA(root, id) {
  const abs = path.join(root, GUIDE);
  if (!fs.existsSync(abs)) return null;
  const pat = new RegExp('^- \\*\\*' + esc(id) + '\\*\\*');
  const hits = [];
  fs.readFileSync(abs, 'utf8').split('\n').forEach((l, i) => { if (pat.test(l)) hits.push({ file: GUIDE, line: i + 1, text: l, header: null }); });
  return hits;
}
function notFoundHint(id, withHistory) {
  if (/^Q-A\d+$/.test(id)) return ` (Q-A ids are T23's owner questions in the git-ignored ${GUIDE}, which exists only on the main laptop; HANDOFF § 1)`;
  if (/^[RS]-\d+/.test(id)) return (withHistory ? '' : ' (R-n and S-n of the old request list are in dev/claude/HISTORY.md: add --history;') +
    (withHistory ? ' (' : ' ') + 'the restore checks R-1 to R-6 are in docs/data-layer.md: grep -n \'' + id + '\' docs/data-layer.md)';
  return withHistory ? '' : ' (ids of past records need --history)';
}
function clauseOf(line, n) {
  const marks = clauseMarks(line);
  const start = marks.find(x => x.n === n);
  if (!start) return null;
  const next = marks.find(x => x.n === n + 1);
  let end = next ? next.at : line.length;
  if (!next) { const cell = line.indexOf(' | ', start.at); if (cell >= 0) end = cell; }
  return line.slice(start.at, end).replace(/\s+$/, '');
}
function clausesOf(line, width = 100) {
  return clauseMarks(line).map(k => {
    const text = clauseOf(line, k.n);
    return text.length > width ? text.slice(0, width) + '…' : text;
  });
}
// The header row of the Markdown table that holds lines[i], or null.
function tableHeader(lines, i) {
  if (!lines[i] || !lines[i].startsWith('|')) return null;
  let j = i;
  while (j > 0 && lines[j - 1].startsWith('|')) j--;
  return j < i && /^\|[\s:|-]+\|\s*$/.test(lines[j + 1] || '') ? lines[j] : null;
}
// Headings outside code fences, up to `depth` (# = 1).
function tocOf(text, depth = 3) {
  const out = [];
  let fence = false;
  text.split('\n').forEach((l, i) => {
    if (/^\s*```/.test(l)) { fence = !fence; return; }
    if (fence) return;
    const m = /^(#{1,6})\s+\S/.exec(l);
    if (m && m[1].length <= depth) out.push({ line: i + 1, text: l });
  });
  return out;
}
function find(root, id, withHistory) {
  const hits = [];
  const pats = definitionPatterns(id);
  for (const f of docs(root, withHistory)) {
    const lines = fs.readFileSync(path.join(root, f), 'utf8').split('\n');
    lines.forEach((l, i) => { if (pats.some(p => p.test(l))) hits.push({ file: f, line: i + 1, text: l, header: tableHeader(lines, i) }); });
  }
  return hits;
}
module.exports = { find, findQA, clauseOf, clausesOf, subItemOf, definitionPatterns, tableHeader, tocOf, notFoundHint };

if (require.main === module) {
  const argv = process.argv.slice(2);
  const usage = () => {
    console.error('usage: node dev/claude/show-id.js <id> [clause [item]] [--clauses] [--history]\n       node dev/claude/show-id.js --toc <file> [depth 1-6]');
    process.exit(2);
  };
  const root = path.resolve(__dirname, '..', '..');
  if (argv[0] === '--toc') {
    const file = argv[1];
    const depth = argv[2] === undefined ? 3 : +argv[2];
    if (!file || !Number.isInteger(depth) || depth < 1 || depth > 6) usage();
    const abs = path.isAbsolute(file) ? file : path.join(process.cwd(), file);
    if (!fs.existsSync(abs)) { console.error(`${file}: no such file`); process.exit(1); }
    for (const h of tocOf(fs.readFileSync(abs, 'utf8'), depth)) console.log(`${h.line}: ${h.text}`);
    process.exit(0);
  }
  const withHistory = argv.includes('--history');
  const listClauses = argv.includes('--clauses');
  const args = argv.filter(a => a !== '--history' && a !== '--clauses');
  const [id, clause, sub] = args;
  if (!id || args.length > 3 || (clause !== undefined && !/^\d+$/.test(clause)) || (sub !== undefined && !/^[a-z]{1,5}$/.test(sub)) ||
    (listClauses && clause !== undefined)) usage();
  const hits = /^Q-A\d+$/.test(id) ? (findQA(root, id) || []) : find(root, id, withHistory);
  if (!hits.length) {
    console.error(`${id}: no definition found` + notFoundHint(id, withHistory));
    process.exit(1);
  }
  for (const h of hits) {
    const head = h.header ? `${h.header}\n` : '';
    if (listClauses) {
      const cs = clausesOf(h.text);
      console.log(`${h.file}:${h.line} ${id}: ${cs.length ? cs.length + ' clauses' : 'no numbered clauses'}\n${cs.join('\n')}\n`);
    } else if (clause === undefined) {
      console.log(`${h.file}:${h.line}\n${head}${h.text}\n`);
    } else {
      const c = clauseOf(h.text, +clause);
      const s = c && sub !== undefined ? subItemOf(c, sub) : c;
      const label = sub !== undefined ? `(${clause}) (${sub})` : `(${clause})`;
      console.log(s ? `${h.file}:${h.line} ${id} ${label}\n${s}\n` : `${h.file}:${h.line}: ${id} has no clause ${label}\n`);
    }
  }
}
