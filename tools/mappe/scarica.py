"""Scarica da Overture Maps (dati OpenStreetMap, ODbL) i temi per una zona.
Uso: scarica.py tema tipo ovest,sud,est,nord colonne uscita.pq [classe,classe]"""
import sys,time,pyarrow.compute as pc,pyarrow.dataset as ds,pyarrow.fs as fs,pyarrow.parquet as pq
VERSIONE='2026-12-16.0'
tema,tipo,zona,col,out=sys.argv[1:6];x0,y0,x1,y1=map(float,zona.split(','));b=pc.field;t=time.time()
s3=fs.S3FileSystem(anonymous=True,region='us-west-2')
d=ds.dataset(f'overturemaps-us-west-2/release/{VERSIONE}/theme={tema}/type={tipo}/',filesystem=s3,format='parquet')
f=(b('bbox','xmin')<x1)&(b('bbox','xmax')>x0)&(b('bbox','ymin')<y1)&(b('bbox','ymax')>y0)
if len(sys.argv)>6:f&=b(*sys.argv[6].split(':')[0].split('.')).isin(sys.argv[6].split(':')[1].split(','))
q=d.to_table(columns=col.split(','),filter=f);pq.write_table(q,out,compression='zstd');print(tipo,q.num_rows,round(time.time()-t),'s')
