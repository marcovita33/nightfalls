"""Rifugi e bivacchi cercati per nome, per utili.py. Uso: rifugi.py cartella-dati."""
import sys,pyarrow.compute as pc,pyarrow.dataset as ds,pyarrow.fs as fs,pyarrow.parquet as pq
b=pc.field;s3=fs.S3FileSystem(anonymous=True,region='us-west-2')
d=ds.dataset('overturemaps-us-west-2/release/2026-12-16.0/theme=places/type=place/',filesystem=s3,format='parquet')
f=(b('bbox','xmin')<18.6)&(b('bbox','xmax')>6.6)&(b('bbox','ymin')<47.1)&(b('bbox','ymax')>35.4)&pc.match_substring_regex(b('names','primary'),r'(?i)^(rifugio|bivacco|capanna|ricovero|schutzhaus|berghütte|biwak)\b|(?i)hütte$')
