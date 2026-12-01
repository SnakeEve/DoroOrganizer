// Usage: node dev/claude/show-id.test.js    (self-test of show-id.js; prints "show-id: N checks passed")
'use strict';
const assert = require('assert');
const path = require('path');
const { find, clauseOf, definitionPatterns } = require('./show-id.js');

let n = 0;
const check = (name, fn) => { fn(); n++; };

const row = '| DEC-9 | (1) First rule. (2) Second refers to DEC-103 (6) and § 4 (7); it stays one clause. (3) Third | Why (1) here | Decided |';
check('clause 1', () => assert.strictEqual(clauseOf(row, 1), '(1) First rule.'));
check('clause 2 keeps references to other clauses', () => assert.strictEqual(clauseOf(row, 2), '(2) Second refers to DEC-103 (6) and § 4 (7); it stays one clause.'));
check('last clause ends at its cell', () => assert.strictEqual(clauseOf(row, 3), '(3) Third'));
check('missing clause', () => assert.strictEqual(clauseOf(row, 4), null));
check('a reference alone is no clause', () => assert.strictEqual(clauseOf('see DEC-103 (6) now', 6), null));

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
check('T49 in SPEC.md', () => one('T49', 'SPEC.md'));
check('V49 in SPEC.md', () => one('V49', 'SPEC.md'));
check('M-37 in testing.md', () => one('M-37', 'docs/testing.md'));
check('I-58 in testing.md', () => one('I-58', 'docs/testing.md'));
check('FF-19 in future-features.md', () => one('FF-19', 'docs/future-features.md'));
check('unknown id', () => assert.strictEqual(find(root, 'NOPE-1', false).length, 0));

console.log(`show-id: ${n} checks passed`);
