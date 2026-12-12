from pathlib import Path
import re, subprocess
files={}
for p in Path('port/main/java/dev/fsrcraft/mixin').glob('*.java'):
 s=p.read_text()
 m=re.search(r'@Mixin\((\w+)\.class',s)
 if m: name=re.search(r'import ([\w.]+\.'+m[1]+');',s)[1]
 elif 'VulkanQueue$Submission' in s: name='com.mojang.renderpearl.backend.vulkan.VulkanQueue$Submission'
 else: continue
 files[name]=s
out=subprocess.check_output(['javap','-p','-s','-c','-cp','.deps/client.jar',*files],encoding='utf8',errors='replace')
Path('.deps/targets').write_text(out,encoding='utf8')
errors=[]
for name,s in files.items():
 code=next(t for t in out.split('Compiled from ')[1:] if ' '+name+' ' in t.splitlines()[1])
 for field in re.findall(r'@Shadow\s+(?:@Final\s+)?private [\w<>]+ (\w+);',s):
  if ' '+field+';' not in code: errors.append((name,field))
 for target in re.findall(r'target = "L([^"]+)"',s):
  owner,method=target.split(';',1)
  sig=owner+'.'+method.replace('(',':(',1)
  if sig not in code and not (owner==name.replace('.','/') and sig[len(owner)+1:] in code): errors.append((name,sig))
 for method in re.findall(r'(?:method = |@Accessor\(|@Invoker\()"([\w$]+)',s):
  if not re.search(r' '+re.escape(method)+r'[;(]',code): errors.append((name,method))
print(len(files),'vanilla mixin classes checked', errors)
assert not errors

