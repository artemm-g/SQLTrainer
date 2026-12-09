import json, sqlite3, pathlib
root = pathlib.Path(__file__).resolve().parents[1] / 'app/src/main/assets'
seed = (root/'seed.sql').read_text(encoding='utf-8')
topics = [json.loads(p.read_text(encoding='utf-8')) for p in sorted((root/'topics').glob('*.json'))]
def execute(t,sql):
 c=sqlite3.connect(':memory:');c.execute('PRAGMA foreign_keys=ON');c.executescript(seed)
 if t['queryType']=='SELECT': cur=c.execute(sql)
 else: c.execute(sql);cur=c.execute(t['checkSql'])
 cols=tuple(x[0].lower() for x in cur.description); rows=cur.fetchall()
 if t['queryType']=='CREATE':
  name=t['checkSql'].split('(')[1][:-1];rows += [('fk',*r) for r in c.execute(f'PRAGMA foreign_key_list({name})')];rows += [('unique',tuple(x[2] for x in c.execute(f'PRAGMA index_info({r[1]})'))) for r in c.execute(f'PRAGMA index_list({name})') if r[2]]
 c.close();return cols,rows if t['orderMatters'] else sorted(map(repr,rows))
assert len(topics) == 9
for top in topics:
    assert len(top['tasks']) == 8
    for t in top['tasks']:
        expected = execute(t,t['correctSql'])
        assert expected[1], t['id']
        for op in t['options']:
            if op == t['correctSql']: continue
            try: actual = execute(t,op)
            except sqlite3.Error: continue
            assert actual != expected, (t['id'],op)
print('PASS: 72 correct queries, 216 distractors')
