from pathlib import Path
from decimal import Decimal, localcontext
import json,struct,sys,hashlib
here=Path(__file__).resolve().parent
with localcontext() as c:
    c.prec=80
    pi=Decimal("3.141592653589793238462643383279502884197169399375105820974944592307816406286208998628")
    v=Decimal.from_float(struct.unpack("<f",struct.pack("<f",680.58))[0])
    floor=Decimal.from_float(struct.unpack("<f",struct.pack("<f",.01))[0])
    unit=Decimal(".45359237")/Decimal(".0254")**2
    cases=[]
    for model in ("G1","G7"):
        path=here/("jbm_mc"+model.lower()+".txt")
        rows=[line.split() for line in path.read_text(encoding="utf-8").splitlines() if line.strip()]
        cd=next(Decimal(row[1]) for row in rows if Decimal(row[0])==2)
        for bc,ratio in [(Decimal(".5"),Decimal(1)),(Decimal(".5"),Decimal(".5")),(floor,Decimal(1))]:
            acceleration=pi*Decimal("1.225")*ratio*cd*v*v/(8*unit*bc)
            cases.append(dict(model=model,mach="2",cd=str(cd),stored_speed_mps=str(v),effective_bc=str(bc),density_ratio=str(ratio),acceleration_mps2=str(acceleration),table_sha256=hashlib.sha256(path.read_bytes()).hexdigest().upper()))
    print(json.dumps(dict(python=sys.version,precision=80,pi=str(pi),bc_unit_kg_m2=str(unit),cases=cases),indent=2))
