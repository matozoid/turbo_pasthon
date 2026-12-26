import sys,re
src,out,n=sys.argv[1:4]
L=open(src).read().split('\n')
i=next(k for k,l in enumerate(L) if re.match(r'(var|let) g\d',l))
name=out.split('/')[-1][:-4]
L[0]='program '+name
u=next(k for k,l in enumerate(L) if l.startswith('uses '))
L[u]=L[u].replace('uses ','uses Calm, ')
body=['    '+l if l else l for l in L[i:]]
t='\n'.join(L[:i])+'\n\nfunction everything(): Integer\n'+'\n'.join(body).rstrip()+'\n    return 0\n\nvar caught := 0\nfor n := 1 to %s do\n    if calmed(() => everything()) is Err(_) then caught := caught + 1\nwritelnError("caught {caught} of %s")\n'%(n,n)
open(out,'w').write(t)
