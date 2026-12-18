"""Run in Blender after the gallery builds. Keep the editable scenes at full resolution."""
from pathlib import Path
for name in ('trial_forge','wilds','eclipse','armory','nightveil','paragons'):
    code=Path('tools',name+'.py').read_text().split('bpy.ops.wm.save_as_mainfile')[0]
    exec(compile(code,name+'.py','exec'),{'game_detail':True})
