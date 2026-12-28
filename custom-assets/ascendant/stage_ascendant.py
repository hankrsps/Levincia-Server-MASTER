#!/usr/bin/env python3
"""Stage all confirmed Reforged and Ascendant identities in a disposable cache overlay."""
import argparse,sys
from pathlib import Path
here=Path(__file__).resolve().parent
for d in (here,here.parent/"reforged",here.parent/"reforged_work"):
 if (d/"stage_reforged.py").is_file():sys.path.insert(0,str(d));break
from ascendant_catalog import audit
from stage_reforged import stage
if __name__=="__main__":
 p=argparse.ArgumentParser(description=__doc__)
 p.add_argument("--items",type=Path,required=True);p.add_argument("--models",type=Path,nargs="+",required=True);p.add_argument("--client-raw",type=Path,required=True);p.add_argument("--inventory",type=Path,required=True);p.add_argument("--out",type=Path,required=True)
 a=p.parse_args();stage(a.items,a.models,a.client_raw,a.inventory,a.out,audit_fn=audit)
