import random
from PIL import Image
import pathlib; R=str(pathlib.Path(__file__).resolve().parent.parent)+'/'; B=R+'src/main/resources/assets/createfusion/textures/block/'; F=R+'tools/fills/'
AND=[(78,86,84),(104,114,110),(130,141,135),(160,170,162)]
BRA=[(112,66,44),(168,112,56),(214,162,78),(246,206,112),(255,236,158)]
COP=[(104,52,42),(146,76,58),(184,100,76),(212,124,96),(232,152,120)]
STE=[(36,41,46),(46,53,57),(54,62,66),(64,73,76)]
WOO=[(42,26,16),(54,34,20),(66,43,25),(80,53,31)]
ZIN=[(70,84,80),(112,130,120),(148,166,150),(178,194,176)]
def new(f):
    im=Image.new('RGB',(16,16)); [im.putpixel((x,y),f(x,y)) for x in range(16) for y in range(16)]; return im
def save(im,n,d=B): im.convert('RGBA').save(d+n+'.png')
def nz(name): r=random.Random(name); return [[r.random() for _ in range(16)] for _ in range(16)]
def frame(im,p,w=2):
    """Create's casings: a dark outline at the bottom right, light at the top left, and a shadow inside."""
    im=im.copy(); hi,mid,lo=p[-1],p[-2],p[-3]
    for x in range(16):
        for y in range(16):
            d=min(x,y,15-x,15-y)
            if d>=w: continue
            lit=(d==x or d==y) and not (d==15-x or d==15-y)
            if d==0: c=p[1] if lit else p[0]
            else: c=hi if lit else mid
            if d>0 and (x*7+y*3)%9==0: c=mid if lit else lo
            im.putpixel((x,y),c)
    for x,y in((1,1),(14,1),(1,14),(14,14)): im.putpixel((x,y),hi)
    for k in range(w,16-w): # shadow under the frame
        for q in((k,w),(w,k)):
            c=im.getpixel(q); im.putpixel(q,tuple(int(v*.72) for v in c))
    return im
def boards(p,name,horiz=False,h=4):
    n=nz(name)
    def f(x,y):
        a,b=(y,x) if horiz else (x,y); k=a//h
        if a%h==h-1: return p[0]
        s=1+(k*5+3)%2+(1 if n[a][b//3]>.8 else 0)-(1 if n[a][b//2]<.12 else 0)
        return p[max(1,min(3,s))]
    return new(f)
# hull: dark riveted steel, thin andesite frame
steel=boards(STE,'steel',True,8)
for x,y in((3,2),(12,2),(3,10),(12,10)): steel.putpixel((x,y),(88,98,99)); steel.putpixel((x,y+1),STE[0])
save(steel,'reactor_wall',F); save(frame(steel,AND),'reactor_wall')
# magnets
def coil(name,wire,cap,horiz=False):
    n=nz(name); tone=[3,2,1,0] if len(wire)==4 else [4,3,2,0]
    def f(x,y):
        a,b=(y,x) if horiz else (x,y); c=wire[tone[a%4]]; k=1+(n[a][b//4]-.5)*.1
        return tuple(min(255,int(v*k)) for v in c)
    side=new(f); save(side,name,F); t=side.copy()
    for x in range(16):
        for y in range(16):
            d=min(x,15-x) if horiz else min(y,15-y); first=(x if horiz else y)<8
            if d<3:
                c=[cap[-2],cap[-1],cap[0]][d] if first else [cap[0],cap[-2],cap[-1]][d]
                if d==2: c=tuple(int(v*.6) for v in t.getpixel((x,y))) if first else cap[-1]
                if d==1 and (y if horiz else x)%8==3: c=cap[0]
                t.putpixel((x,y),c)
    save(t,name)
    def e(x,y):
        d=int(max(abs(x-7.5),abs(y-7.5)))
        if d<2: return (24,20,20)
        if d==2: return wire[0]
        return wire[-1 if d%2 else -3] if (x+y)%5 else wire[-2]
    end=new(e); save(end,name+'_end',F); save(frame(end,cap,3 if False else 2),name+'_end')
coil('toroidal_coil',COP,BRA); coil('poloidal_coil',ZIN,COP); coil('solenoid',BRA,AND,True)
# machines: brass casing around dark wood
wood=boards(WOO,'wood',True,4)
save(frame(wood,BRA),'reactor_port_side')
save(new(lambda x,y:(20,18,18) if 3<=x<=12 and 3<=y<=12 else (34,30,29)),'reactor_port_inner')
# controller: nixie display, a gauge and two keys
c=frame(wood,BRA)
for x in range(3,13):
    for y in range(3,9): c.putpixel((x,y),BRA[1] if x in(3,12) or y in(3,8) else (30,18,16))
for x,y in((4,6),(5,6),(6,5),(7,4),(8,6),(9,7),(10,5),(11,5)): c.putpixel((x,y),(255,148,64)); 
for x,y in((5,5),(6,6),(8,5),(9,6),(10,6)): c.putpixel((x,y),(176,72,34))
for x,col in((4,(188,62,48)),(7,BRA[3]),(10,(98,142,92))):
    for dx in(0,1):
        for y in(10,11): c.putpixel((x+dx,y),col if y==10 else tuple(int(v*.68) for v in col))
save(c,'reactor_controller')
# materials on the 3D parts
def winding(name,p,step=3):
    n=nz(name); save(new(lambda x,y:p[[-1,-2,0][y%step]] if n[y][x//2]>.12 else p[-3]),name)
winding('copper_winding',COP); 
save(new(lambda x,y:COP[[3,2,4,1][int(max(abs(x-7.5),abs(y-7.5)))%4]]),'copper_winding_top')
winding('injector_ring',[(66,40,62),(104,64,92),(142,92,122),(176,126,150)])
winding('pump_ring',[(48,84,74),(76,122,104),(104,152,128),(142,184,158)])
winding('turbine_blade',[(84,92,92),(126,136,134),(162,172,168),(196,204,198)])
save(boards(STE,'tc',False,4),'turbine_casing')
n=nz('rod'); save(new(lambda x,y:[(255,214,120),(244,156,66),(206,98,42),(150,58,34)][(x+y+(n[y][x]>.85))%4]),'heater_rod')
save(boards([(38,22,20),(52,30,26),(64,37,31),(78,46,38)],'hc',True,4),'heater_casing')
save(frame(Image.new('RGB',(16,16),BRA[2]),BRA),'screw') if False else None
