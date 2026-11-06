from pathlib import Path
import json, os, re, yaml, tiktoken
root=Path(r"C:/Users/ikwos/AndroidStudioProjects/BallisticSpec")
out=Path(r"C:/Users/ikwos/AppData/Local/Temp/BallisticSpec-context-audit-e7a75891764f482492aced6c8b03ea14")
os.environ["TIKTOKEN_CACHE_DIR"]=r"C:/Users/ikwos/AppData/Local/Temp/BallisticSpec-skill-optimization-20261106/token-cache"
encs={k:tiktoken.get_encoding(k) for k in ("o200k_base","cl100k_base")}
def measure(text):
 return {"chars":len(text),"utf8_bytes":len(text.encode()),**{k:len(e.encode(text)) for k,e in encs.items()}}
paths=["AGENTS.md","CLAUDE.md","GEMINI.md",".github/copilot-instructions.md","llms.txt","docs/index.md","docs/okf-profile.md","docs/agent-workflows.md"]
stats={p:measure((root/p).read_text(encoding="utf-8-sig")) for p in paths}
skills=[]
for scope,p in [("global",Path(r"C:/Users/ikwos/.agents/skills")),("repo",root/".agents/skills"),("system",Path(r"C:/Users/ikwos/.codex/skills/.system"))]:
 for d in sorted(p.iterdir()):
  f=d/"SKILL.md"
  if not f.is_file():continue
  raw=f.read_text(encoding="utf-8-sig")
  fm=yaml.safe_load(raw.split("---",2)[1])
  n=fm.get("name","")
  desc=fm.get("description","")
  skills.append({"scope":scope,"name":n,"path":str(f),"description":desc,"file":measure(raw),"description_only":measure(desc)})
catalog="\n".join(f"- {s['name']}: {s['description']} (file: {s['path']})" for s in skills)
counts={}
for s in skills:counts.setdefault(s["name"],[]).append(s["path"])
report={"method":"Local tiktoken 0.14 existing installation; static text counts, no model/API calls; not actual host Turn-0 totals.","files":stats,"skills":skills,"duplicate_names":{k:v for k,v in counts.items() if len(v)>1},"modeled_local_catalog":measure(catalog),"global_description_individual_sum":{k:sum(s["description_only"][k] for s in skills if s["scope"]=="global") for k in encs},"top_skill_files":sorted([{"name":s["name"],"path":s["path"],**s["file"]} for s in skills if s["scope"]=="global"],key=lambda x:x["o200k_base"],reverse=True)[:12]}
(out/"static-metrics.json").write_text(json.dumps(report,indent=2),encoding="utf-8")
print(json.dumps({"files":stats,"duplicate_names":report["duplicate_names"],"modeled_local_catalog":report["modeled_local_catalog"],"global_description_sum":report["global_description_individual_sum"],"top_skill_files":report["top_skill_files"][:5]}))
