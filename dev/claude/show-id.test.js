// Usage: node dev/claude/show-id.test.js    (self-test of show-id.js; prints "show-id: N checks passed")
'use strict';
const assert = require('assert');
const path = require('path');
const fs = require('fs');
const { find, findQA, clauseOf, clausesOf, subItemOf, definitionPatterns, tableHeader, tocOf, notFoundHint } = require('./show-id.js');

let n = 0;
const check = (name, fn) => { fn(); n++; };

const row = '| DEC-9 | (1) First rule. (2) Second refers to DEC-103 (6) and § 4 (7); it stays one clause. (3) Third | Why (1) here | Decided |';
check('clause 1', () => assert.strictEqual(clauseOf(row, 1), '(1) First rule.'));
check('clause 2 keeps references to other clauses', () => assert.strictEqual(clauseOf(row, 2), '(2) Second refers to DEC-103 (6) and § 4 (7); it stays one clause.'));
check('last clause ends at its cell', () => assert.strictEqual(clauseOf(row, 3), '(3) Third'));
check('missing clause', () => assert.strictEqual(clauseOf(row, 4), null));
check('a reference alone is no clause', () => assert.strictEqual(clauseOf('see DEC-103 (6) now', 6), null));
check('clause list, each cut to the width', () => assert.deepStrictEqual(clausesOf(row, 12), ['(1) First ru…', '(2) Second r…', '(3) Third']));
check('a stray number inside a clause is no clause', () =>
  assert.deepStrictEqual(clausesOf('| D | (1) One. (2) Two; (4) is cited here. (3) Three | w | s |', 40).map(c => c.slice(0, 3)), ['(1)', '(2)', '(3)']));

const dup = '| D | (1) One. (2) Two. (3) Three alone fails. (5) is the fix. (4) Four alone fails. (5) is the fix. (5) Five is the rule. (6) Six | w | s |';
check('a lowercase mention of a later clause is not that clause', () => assert.ok(clauseOf(dup, 5).startsWith('(5) Five is the rule.')));
check('the clause before keeps its mention', () => assert.strictEqual(clauseOf(dup, 4), '(4) Four alone fails. (5) is the fix.'));
const nine = '(9) Defaults: (i) one; (ii) two; (v) five, kept; (vi) six.';
check('item (v) of a clause', () => assert.strictEqual(subItemOf(nine, 'v'), '(v) five, kept'));
check('last item runs to the clause end', () => assert.strictEqual(subItemOf(nine, 'vi'), '(vi) six'));
check('missing item', () => assert.strictEqual(subItemOf(nine, 'iv'), null));
check('hint for an old request id', () => assert.ok(/--history/.test(notFoundHint('R-3', false)) && /data-layer\.md/.test(notFoundHint('R-3', false))));
check('hint for a Q-A id names the guide', () => assert.ok(/MANUAL-GUIDE\.md/.test(notFoundHint('Q-A12', false))));

const table = ['text', '| ID | Answer | Applied in |', '|---|---|---|', '| Q1 | yes | DEC-1 |', '| Q2 | no | DEC-2 |', ''];
check('table header of a row', () => assert.strictEqual(tableHeader(table, 4), '| ID | Answer | Applied in |'));
check('no header for a non-table line', () => assert.strictEqual(tableHeader(table, 0), null));
const md = ['# Title', '## One', '```bash', '# a shell comment, not a heading', '```', '### One.one', '#### deep', '## Two'].join('\n');
check('heading list skips code fences', () => assert.deepStrictEqual(tocOf(md, 3).map(h => h.text), ['# Title', '## One', '### One.one', '## Two']));
check('heading list depth', () => assert.deepStrictEqual(tocOf(md, 2).map(h => h.line), [1, 2, 8]));

const def = (id, line) => definitionPatterns(id).some(p => p.test(line));
check('table row', () => assert.ok(def('DEC-120', '| DEC-120 | text | why | Decided |')));
check('table row is exact', () => assert.ok(!def('DEC-12', '| DEC-120 | text |')));
check('SPEC T row', () => assert.ok(def('T49', 'T49|.|wave A phone session')));
check('SPEC T row is exact', () => assert.ok(!def('T4', 'T49|.|x')));
check('SPEC V row', () => assert.ok(def('V49', 'V49: app icon')));
check('checklist item', () => assert.ok(def('M-37', '- [ ] M-37 App icon on HyperOS')));
check('checklist item is exact', () => assert.ok(!def('M-3', '- [ ] M-37 App icon')));
check('a mention is no definition', () => assert.ok(!def('DEC-120', 'This follows DEC-120 (11).')));

const root = path.resolve(__dirname, '..', '..');
// Ids can repeat across namespaces (architecture.md's SessionGate transitions are T1, T2, ... too), so a lookup may
// print several definitions, each with its file; the test checks the one in the expected file.
const one = (id, file) => {
  const h = find(root, id, false).filter(x => x.file === file);
  assert.strictEqual(h.length, 1, `${id}: expected one definition in ${file}, found ${h.length}`);
  return h[0];
};
check('DEC-120 in decisions.md', () => one('DEC-120', 'docs/decisions.md'));
check('DEC-120 (11) exists', () => assert.ok(clauseOf(one('DEC-120', 'docs/decisions.md').text, 11)));
check('Q27 in decisions.md', () => one('Q27', 'docs/decisions.md'));
check('Q27 prints under its table header', () => assert.ok(/^\| Q \|/.test(one('Q27', 'docs/decisions.md').header || '')));
check('DEC-119 lists clause 12', () => assert.ok(clausesOf(one('DEC-119', 'docs/decisions.md').text).some(c => c.startsWith('(12) '))));
check('DEC-103 (5) is the keep-rules clause, not a mention', () => assert.ok(clauseOf(one('DEC-103', 'docs/decisions.md').text, 5).startsWith('(5) Test-APK keep rules')));
check('DEC-120 (9) (v) exists', () => assert.ok(subItemOf(clauseOf(one('DEC-120', 'docs/decisions.md').text, 9), 'v')));
check('Q-A12 resolves where the guide exists', () => {
  const qa = findQA(root, 'Q-A12');
  if (fs.existsSync(path.join(root, 'build/t23/MANUAL-GUIDE.md'))) assert.strictEqual(qa.length, 1);
  else assert.strictEqual(qa, null);
});
check('T49 in SPEC.md', () => one('T49', 'SPEC.md'));
check('V49 in SPEC.md', () => one('V49', 'SPEC.md'));
check('M-37 in testing.md', () => one('M-37', 'docs/testing.md'));
check('I-58 in testing.md', () => one('I-58', 'docs/testing.md'));
check('FF-19 in future-features.md', () => one('FF-19', 'docs/future-features.md'));
check('unknown id', () => assert.strictEqual(find(root, 'NOPE-1', false).length, 0));

console.log(`show-id: ${n} checks passed`);
