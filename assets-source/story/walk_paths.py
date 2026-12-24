"""Walks every scene, choice and condition of scenes.json and names each way that leaves the player with nothing to do.
Run from the project root after story.py:  python assets-source/story/walk_paths.py   (exit code 1 on a problem)
shortcut: scene by scene, flags are not carried between scenes; a flag that only another scene can set is assumed either way."""
import sys
import json,re
from itertools import product
R="story-addon/src/main/resources/"
d=json.load(open(R+"data/naruto_shinobi_nations_story/story/scenes.json",encoding="utf-8"))
WHERE={"reach":[3],"night":[1],"nextnight":[1],"day":[1],"clear":[2],"collect":[2],"escort":[4],"lead":[4],"sneak":[4,5],"touch":[2],"touchall":[3],"wait":[2]}
V=["leaf","sand","mist","cloud","stone"]
# actions after which the Java side itself carries the story on (its stage switch, panel hubs, war, union, recruits)
ENGINE=("begin","free","stage:ch0_hana","stage:ch0_exit","stage:ch0_fight","stage:ch1_road","stage:ch1_travel","stage:ch2","stage:ch4_done","objective:fragment","check_crack","met_kage",
 "stage:ch5_red","stage:ch5_white","objective:ch5_red","objective:ch5_white","war_start","war_round:","war_won","raid_start:","raid_ruin:","utask_done","uhelp_done","ureq_done","ucard:","ending:","union_form",
 "rec_join","rec_refuse","rec_after","rec_duel","tale:done","tale:fail")
def neg(a): return ("flag:"+a[7:],False) if a.startswith("noflag:") else (a,True)
EXCL=[{"flag:lan_thief","flag:lan_own"},{"flag:gift_ribbon","flag:gift_story","flag:gift_self"},{"flag:emi_promise","flag:emi_pocket"},{"flag:renzo_digs","flag:rings_left","flag:rings_taken"},{"no_village","has_village"}]
MUST=[{"no_village","has_village"},{"flag:renzo_digs","flag:rings_left","flag:rings_taken"}]   # one of each is always set
# ends here on purpose: "not yet" (asked again from the panel), and roadside scenes while the chapter's own stage goes on
ENDS_OK={"war_declare","war_declare2","ch1_cart_pass","ch1_cart_ask","ch1_cart_fix","ch1_kunai_throw","ch1_kunai_grave","ch1_kunai_keep"}
def atoms(cond): return [neg(x)[0] for x in cond.split("&") if x]
def gather(n,seen=None):   # every condition that running this scene (and what it plays at once) can read
    seen=seen if seen is not None else set()
    if n in seen or n not in d: return set()
    seen.add(n); out=set(); x=d[n]
    for c in x["choices"]: out|=set(atoms(c.get("cond") or ""))
    for a in x["do"]+x["after"]+[q for c in x["choices"] for q in c["do"]]:
        out|=act_atoms(a,seen)
    if x["next"]: out|=gather_do(x["next"],seen)
    for c in x["choices"]:
        if c["next"]: out|=gather_do(c["next"],seen)
    return out
def act_atoms(a,seen):
    k,_,g=a.partition(":")
    if k=="if": c,_,t=g.partition(">"); return set(atoms(c))|act_atoms(t,seen)
    if k=="branch": c,x,y=g.split("|"); return set(atoms(c))|gather_do(x,seen)|gather_do(y,seen)
    if k=="play": return gather_do(g,seen)
    return set()
def gather_do(n,seen):
    if n not in d: return set()
    out=set()
    for a in d[n]["do"]: out|=act_atoms(a,seen)
    return out
def ok(c,A): return all(A.get(neg(x)[0],False)==neg(x)[1] for x in c.split("&") if x)
def run(acts,A):
    A=dict(A); st=dict(played=[],goal=None,engine=False)
    def do(a):
        if a.startswith(ENGINE): st["engine"]=True
        k,_,g=a.partition(":")
        if k=="if":
            c,_,t=g.partition(">")
            if ok(c,A): do(t)
        elif k=="flag": A["flag:"+g]=True
        elif k=="branch": c,x,y=g.split("|"); play(x if ok(c,A) else y)
        elif k=="play": play(g)
        elif k=="vplay":
            p=g.split("|"); st["played"].append([p[0]+v+(p[1] if len(p)>1 else "") for v in V])
            assert all(s in d for s in st["played"][-1]),g
        elif k=="goal":
            p=g.split("|")
            if p[0]=="meet": st["goal"]=["rec_"+p[1]+"_meet"]
            else: st["goal"]=[p[i] for i in WHERE[p[0]]]
        elif k=="nogoal": st["goal"]=None
        elif k=="wave":
            p=g.split("|")
            if len(p)>4 and p[4].startswith("floor:"): st["goal"]=[p[4][6:]]
            elif len(p)>6: st["goal"]=[p[6]]
        elif k=="rec_duel": st["goal"]=[g.split("|")[1]]
    def play(n):
        assert n in d,n
        st["played"].append([n])
        for a in d[n]["do"]: do(a)
    for a in acts: do(a)
    return st,play
engine1=["start_ask","ch0_wake","ch0_hana","ch0_ambush","ch0_raijin_down","ch1_crossroads","leaf_hinata","ch1_dream","ch2_crack","ch3_begin","ch5_night","war_declare","war_round2","war_round3","war_won","war_end","summit_begin"]
engine1+=[v+"_guide" for v in V if v+"_guide" in d]+["kage_"+v for v in V]+["wit_"+v for v in V]+["frag_"+v for v in V]+["raid_"+v for v in V]+["raid_"+v+"_fall" for v in V]
engine1+=[i for i in d if re.match(r"(ut|uh|ureq)_.*_start$|uc_[a-z]+$|rec_.*_start$",i)]
free=["ch2_fire","ch2_lullaby","ch0_hana_saves"]+[i for i in d if re.match(r"tale_[a-z]+_intro$|side_|rom_|ch3b_w_",i)]+[p for p in d if re.match(r"(rom|pair|heart)",p)]
todo=[(n,True) for n in engine1 if n in d]+[(n,False) for n in free]
print("engine scenes missing:",[n for n in engine1 if n not in d])
seen=set(); bad={}; combos=0; ends=set()
while todo:
    st=todo.pop()
    if st in seen: continue
    seen.add(st); n,owes=st; x=d[n]
    at=sorted(gather(n)); 
    if len(at)>14: print("many conditions",n,len(at))
    for vals in product((False,True),repeat=len(at)):
        A=dict(zip(at,vals)); on={k for k,v in A.items() if v}
        if any(len(on&g)>1 for g in EXCL): continue
        if any(g&set(at) and not on&g and g<=set(at) for g in MUST): continue
        combos+=1
        if x["choices"]:
            op=[c for c in x["choices"] if ok(c.get("cond") or "",A)]
            if not op: bad.setdefault((n,"no open choice"),sorted(on))
            ways=[(c["do"],c["next"],c["id"]) for c in op]
        else: ways=[(x["after"],x["next"],"")]
        base,_=run([a for a in x["do"] if not a.startswith(("play:","branch:"))],A)
        for acts,nx,cid in ways:
            r,play=run(acts,A)
            if nx: play(nx)
            if any(a.startswith("ending:") for a in x["do"]+acts): ends.add(n)
            # one scene at a time: a later play replaces an earlier one that nobody has read
            if len(r["played"])>1 : bad.setdefault((n,cid,"several scenes at once",str(r["played"])),sorted(on))
            g=r["goal"] or (base["goal"] if base["goal"] else None)
            nowowes=owes and not g and not r["engine"] and not base["engine"]
            for t in g or []: todo.append((t,True))
            if r["played"]:
                for t in r["played"][-1]: todo.append((t,nowowes))
            elif nowowes and n not in ENDS_OK: bad.setdefault((n,cid,"DEAD END"),sorted(on))
vis={n for n,_ in seen}
print(len(d),"scenes;",len(vis),"walked;",combos,"scene x condition cases; endings:",sorted(ends))
for k,v in bad.items(): print("PROBLEM",k,v)
un=sorted(set(d)-vis); print("never walked:",len(un),un)

sys.exit(1 if bad or un else 0)
