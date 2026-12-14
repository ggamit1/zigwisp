"""Bake the board masks and paths. Only the generated pack is used at runtime."""
from pathlib import Path
import json, math, random
from string import ascii_uppercase, ascii_lowercase

ROOT = Path(__file__).resolve().parents[1]
directions = [(1,0),(-1,0),(0,1),(0,-1)]
names = ["Heart","Triangle","Diamond","Butterfly","Rocket","House","Cat","Tree","Star","Crown","Flower","Hourglass"]
new_shapes = ["Cottage","Rabbit","Fish","Bear","Turtle","Elephant","Owl","Duck",
              "Apple","Castle","Mushroom","Whale"]


def oval(x,y,rx,ry):
    return (x/rx)**2+(y/ry)**2<=1


def inside(name,x,y):
    # Coordinates range from -1..1 and 0..1, top to bottom.
    a=abs(x)
    if name=="Heart":
        return (x*x+(1.05-2.25*y)**2-0.79)**3 <= .85*x*x*(1.05-2.25*y)**3
    if name=="Triangle": return a<=y+.025
    if name=="Diamond": return a<=1.04-abs(2*y-1)
    if name=="Butterfly":
        return a<.105 or ((a-.58)/.48)**2+((y-.30+.16*(a-.5))/.245)**2<=1 or ((a-.46)/.41)**2+((y-.75)/.25)**2<=1
    if name=="Rocket":
        return a<=(.46*min(y/.28,1) if y<.49 else .46+(y-.49)*1.6 if y<.83 else .24)
    if name=="House": return a<=(y*2.2+.03 if y<.46 else .76)
    if name=="Cat": return (a<=.92 and a>=.85-y*2 and y<.34) or (x/.98)**2+((y-.56)/.46)**2<=1
    if name=="Tree": return a<=(.17 if y>.86 else max(.04, y*1.25-(.19 if y>.56 else .11 if y>.30 else 0)))
    if name=="Star":
        b=2*y-1
        angle=abs((math.atan2(x,-b)+math.pi/5)%(2*math.pi/5)-math.pi/5)
        return math.hypot(x,b)*(math.cos(angle)+1.82*math.sin(angle))<=1.045
    if name=="Crown": return y>=min(a*1.06,(1-a)*.92+.06) and a<=1.05-.24*y
    if name=="Flower":
        b=2*y-1
        return math.hypot(x,b)<=.81+.19*math.cos(6*math.atan2(x,b))
    if name=="Hourglass": return a<=.23+.8*abs(2*y-1)
    if name=="Cottage":
        roof=a<=2.2*y+.04 and y<=.46
        chimney=.50<=x<=.72 and .08<=y<=.40
        walls=a<=.79 and y>.46 and not (a<.18 and y>.65)
        return roof or chimney or (walls and not (.35<a<.62 and .58<y<.75))
    if name=="Rabbit":
        ears=oval(a-.53+.35*y,y-.31,.24,.315)
        return ears or oval(x,y-.68,.91,.32)
    if name=="Fish":
        tail=x>.35 and abs(y-.5)<.13+.53*(x-.35)
        return tail or (oval(x+.22,y-.5,.78,.49) and not oval(x+.64,y-.38,.08,.06))
    if name=="Bear":
        return oval(a-.66,y-.20,.34,.20) or oval(x,y-.56,.92,.44)
    if name=="Turtle":
        shell=oval(x+.14,y-.51,.72,.50) and y<.75
        feet=oval(abs(x+.14)-.41,y-.79,.17,.21)
        return shell or feet or oval(x-.70,y-.49,.30,.24) or (x<-.6 and .71>y>.33-.26*x)
    if name=="Elephant":
        body=oval(x+.25,y-.38,.75,.38)
        legs=-.90<x<.37 and abs(x+.27)>.20 and y>.50
        head=oval(x-.46,y-.35,.50,.33)
        trunk=(.69<x<.96 and .35<y<.93) or (.54<x<.96 and .8<y<.98)
        return (body or legs or head or trunk) and not oval(x-.61,y-.28,.08,.06)
    if name=="Owl":
        ears=y<.33 and .84-2.6*y<a<.88
        eyes=oval(a-.36,y-.36,.20,.105)
        return (ears or oval(x,y-.54,.96,.46)) and not eyes
    if name=="Duck":
        head=oval(x+.42,y-.26,.41,.26)
        bill=x<-.65 and .23<y<.37
        tail=x>.45 and .32+.42*(1-x)<y<.66
        return (head or bill or tail or oval(x-.04,y-.65,.89,.35)) and not oval(x+.55,y-.20,.08,.06)
    if name=="Apple":
        leaf=oval(x-.42+1.75*(y-.105),y-.105,.33,.105)
        return leaf or (a<.10 and .10<y<.4) or oval(a-.35+.40*(y-.54),y-.60,.61,.40)
    if name=="Castle":
        tower=(a<.32 or a>.50) and y>=(0 if a<.32 else .18)
        notch=(a<.10 and y<.13) or (.65<a<.85 and y<.31)
        gate=a<.21 and (y>.79 or oval(x,y-.79,.21,.12))
        return (tower or y>.44) and not notch and not gate
    if name=="Mushroom":
        return (oval(x,y-.54,1,.54) and y<.64) or (a<.25+.53*(y-.56) and y>.5)
    if name=="Whale":
        body=oval(x+.31,y-.63,.69,.37) or (.1<x<.78 and .50<y<.92-.38*x)
        flukes=oval(abs(x-.63)-.22,y-.18,.24,.17) or (.51<x<.75 and .25<y<.55)
        return (body or flukes) and not oval(x+.60,y-.52,.08,.06)
    if name=="Maze": return True
    raise ValueError(name)


def mask(name,w,h):
    cells={(i,j) for j in range(h) for i in range(w)
           if inside(name,2*i/(w-1)-1,j/(h-1))}
    x0,y0=min(x for x,y in cells),min(y for x,y in cells)
    cells={(x-x0,y-y0) for x,y in cells}
    return cells,max(x for x,y in cells)+1,max(y for x,y in cells)+1


def peel(cells,w,h,kid,rng):
    # Choose a free tip. Grow a winding path backwards into remaining cells.
    # Prefer exits that only became possible after the previous removal.
    left=cells.copy()
    arrows=[]
    ranks={}
    while left:
        edges=[]
        for axis in range(2):
            rows={}
            for p in left: rows.setdefault(p[axis],[]).append(p[1-axis])
            for k,values in sorted(rows.items()):
                for q,d in [(min(values),-1),(max(values),1)]:
                    if q-d not in values: continue
                    x,y=(k,q) if axis==0 else (q,k)
                    dx,dy=(0,d) if axis==0 else (d,0)
                    depth=max((ranks.get((x+dx*j,y+dy*j),0)
                               for j in range(1, max(w,h))),default=0)
                    edges.append((depth,x,y,dx,dy))
        if not edges: break
        if kid and rng.random()<.55: rank,x,y,dx,dy=rng.choice(edges)
        else:
            high=max(t[0] for t in edges)
            rank,x,y,dx,dy=rng.choice([t for t in edges if t[0]==high])
        start=[(x,y),(x-dx,y-dy)]
        length=rng.randint(4,9) if kid else rng.randint(5,14)
        def grow():
            p=start.copy()
            for _ in range(length-2):
                a,b=p[-1]
                opts=[(a+u,b+v) for u,v in directions if (a+u,b+v) in left and (a+u,b+v) not in p]
                if not opts: break
                straight=(2*a-p[-2][0],2*b-p[-2][1])
                p.append(straight if straight in opts and rng.random()<.43 else rng.choice(opts))
            return p
        def score(p):
            neighbors={(a+u,b+v) for a,b in p for u,v in directions}
            remaining=left.difference(p)
            stranded=sum(not any((x+u,y+v) in remaining for u,v in directions)
                         for x,y in neighbors&remaining)
            return len(p)-5*stranded+rng.random()
        path=max((grow() for _ in range(4)),key=score)
        left.difference_update(path)
        for p in path:ranks[p]=rank+1
        path.reverse()
        corners=[path[0]]
        for prev,mid,nxt in zip(path,path[1:],path[2:]):
            if prev[0]!=nxt[0] and prev[1]!=nxt[1]:corners.append(mid)
        arrows.append((corners+[path[-1]],rank+1))
    return arrows,len(left)


def bake(idx,name,w,h,minimum,depth,difficulty):
    kid=difficulty=="Kids"
    cells,w,h=mask(name,w,h)
    rng=random.Random(74291+idx)
    best=None
    for _ in range(36):
        paths,gaps=peel(cells,w,h,kid,rng)
        n=len(paths)
        chain=max(rank for _,rank in paths)
        free=sum(rank==1 for _,rank in paths)
        if n<minimum or chain<depth or (not kid and free>max(4,n//9)):continue
        score=(1-gaps/len(cells))*150 + min(chain,depth+6) - free*1.5
        if best is None or score>best[0]:best=(score,paths,gaps,chain,free)
        if gaps<.05*len(cells) and (kid or free<=3 or idx>=400 and free<=5):break
    if not best:raise ValueError((idx,name,w,h,n,chain,free))
    _,paths,gaps,chain,free=best
    rng.shuffle(paths)
    letters=ascii_uppercase+ascii_lowercase
    arrows={letters[i] if i<len(letters) else str(i):path for i,(path,_) in enumerate(paths)}
    print(idx,name,w,h,len(paths),'arrows',chain,'deep',free,'open',gaps,'gaps',flush=True)
    return dict(id=idx,width=w,height=h,shape=name,
                mask=[''.join('#' if (x,y) in cells else '.' for x in range(w)) for y in range(h)],
                difficulty=difficulty,paths=arrows)


def dimensions(name,area):
    # Match the amount of playable space even for narrow or hollow silhouettes.
    aspect={"Fish":.72,"Turtle":.72,"Whale":.78,"Elephant":.84,"Duck":.84,
            "Rabbit":1.18,"Tree":1.15,"Rocket":1.20}.get(name,1)
    def sizes():
        for side in range(17,48):
            w=min(40,round(side/max(1,aspect)))
            h=min(40,round(side*min(1,aspect)))
            yield abs(len(mask(name,w,h)[0])-area),w,h
    _,w,h=min(sizes())
    return w,h


def shaped_challenges():
    # Each pass has a different layout seed and longer chains of blocked exits.
    shapes=["Cottage","Rabbit","Tree","Fish","Castle","Cat","Turtle","Flower",
            "Bear","Rocket","Duck","House","Whale","Butterfly","Mushroom",
            "Elephant","Crown","Owl","Heart","Apple"]
    def shuffled(seed):
        return random.Random(seed).sample(shapes,len(shapes))
    chapters=[
        ("Hard",401,shapes,230,355,12),
        ("Expert",501,shuffled(501)+shuffled(521),380,540,18),
        ("Master",601,shuffled(601)+shuffled(621)+["House","Castle","Cottage","Rabbit","Cat",
                               "Mushroom","Bear","Elephant","Owl","Apple"],560,870,25),
    ]
    for difficulty,start,order,low,high,depth in chapters:
        for i,name in enumerate(order):
            fraction=i/(len(order)-1)
            w,h=dimensions(name,round(low+(high-low)*fraction))
            yield bake(start+i,name,w,h,int(low/8),depth+round(5*fraction),difficulty)


def learning_levels():
    # Fixed seeds add one arrow per level and gradually lengthen blocker chains.
    layouts = [
        (4,4,30009), (5,5,40004), (5,6,50018), (6,6,60028), (6,7,70020),
        (6,8,80022), (7,7,90002), (7,8,100001), (7,9,110002), (8,8,120030),
        (8,9,130012), (8,10,140090), (9,9,150025), (9,10,160005), (9,11,170026),
        (10,10,180036), (10,11,190022), (10,11,200010), (10,12,210049), (11,11,220000),
    ]
    for index,(w,h,seed) in enumerate(layouts):
        rng=random.Random(seed)
        paths,_=peel(mask('Maze',w,h)[0],w,h,True,rng)
        assert len(paths)==index+3
        rng.shuffle(paths)
        yield dict(id=301+index,width=w,height=h,
                   difficulty='Beginner' if index<10 else 'Medium',
                   paths={ascii_uppercase[i]:path for i,(path,_) in enumerate(paths)})


if __name__=="__main__":
    pack=[]
    for i in range(1,31):
        name={1:'Heart',2:'Triangle',5:'Diamond',8:'Cat',10:'Heart',12:'Butterfly',15:'Rocket',
              17:'Hourglass',19:'Crown',21:'Tree',24:'Diamond',26:'Triangle',28:'Flower',30:'Heart'}.get(i,'Maze')
        w=13+(i-1)//2
        h=w+4
        if name!='Maze':
            w+=4 if name not in ['Triangle','Diamond','Tree','Butterfly'] else 8
            h=w if name!='Rocket' else min(w+6,40)
        if i==30: w=h=39
        pack.append(bake(i,name,w,h,20+i,9+i//2,"Hard"))
    # Keep the introductory shapes and order the rest by work to clear.
    pack[2:] = sorted(pack[2:], key=lambda b: len(b['paths']))
    for i,b in enumerate(pack,1):
        b.update(id=i,difficulty='Hard' if i<=10 else 'Expert' if i<=20 else 'Master')
    for i,name in enumerate(names,1):
        side=9 if name in ['Heart','Cat','House','Crown','Flower'] else 11
        pack.append(bake(100+i,name,side,side,5,1,"Kids"))
    for i,name in enumerate(names[:8],1):
        side=23 if name in ['Heart','Cat','House'] else 27
        pack.append(bake(200+i,name,side,side,28,13,"Expert"))
    starter=json.loads((ROOT/'starter-levels.json').read_text())['levels']
    for i,b in enumerate(starter[:4],1):
        pack.append(dict(id=-i,width=b['width'],height=b['height'],difficulty='Practice',paths=b['paths']))
    pack.extend(learning_levels())
    for i,name in enumerate(names[8:]+new_shapes,209):
        pack.append(bake(i,name,*dimensions(name,350),28,13,"Expert"))
    pack.extend(shaped_challenges())
    (ROOT/'app/src/main/assets/levels.json').write_text('[\n'+',\n'.join(json.dumps(b) for b in pack)+'\n]\n')
