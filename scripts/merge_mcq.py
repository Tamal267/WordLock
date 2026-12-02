#!/usr/bin/env python3
"""Merge data/mcq_part_*.json into app/src/main/assets/questions.json and validate."""
import json, glob, collections, re, sys
root = '/home/eagle/projects/Weakness'
qs = []
for f in sorted(glob.glob(f'{root}/data/mcq_part_*.json')):
    qs += json.load(open(f, encoding='utf-8'))
errs = []
ids = collections.Counter(q['id'] for q in qs)
errs += [f'dup id {i}' for i, c in ids.items() if c > 1]
for q in qs:
    o = q['options']
    if len(o) != 4 or len(set(x.strip().lower() for x in o)) != 4: errs.append(f"{q['id']} options")
    if not 0 <= q['answerIndex'] <= 3: errs.append(f"{q['id']} answerIndex")
    if len(q['explanation']['why_wrong']) != 3: errs.append(f"{q['id']} why_wrong")
    if q['type'] == 'fill_blank' and '___' not in q['question']: errs.append(f"{q['id']} no blank")
    if re.search(r'[ঀ-৿]', ' '.join(o)): errs.append(f"{q['id']} bangla in options")
vocab = [l.split('=')[0].strip().lower() for l in open(f'{root}/data/vocab_raw.txt', encoding='utf-8') if '=' in l]
have = {q['word'].strip().lower() for q in qs}
missing = [w for w in vocab if w not in have]
print('questions', len(qs), 'words covered', len(have), 'missing', missing[:20], len(missing))
print('answerIndex', dict(collections.Counter(q['answerIndex'] for q in qs)))
print('types', dict(collections.Counter(q['type'] for q in qs)))
print('errors', errs[:20], len(errs))
# global id renumber to be stable & clean
for i, q in enumerate(qs, 1):
    q['id'] = f'q{i:03d}'
json.dump({'version': 1, 'questions': qs}, open(f'{root}/app/src/main/assets/questions.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
sys.exit(1 if errs else 0)
