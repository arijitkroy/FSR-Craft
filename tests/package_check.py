import json, re, sys, zipfile
from pathlib import Path

with zipfile.ZipFile('build/FSRCraft-26.4.jar') as jar:
    assert jar.testzip() is None
    meta=json.loads(jar.read('fabric.mod.json'))
    assert meta['depends']['minecraft']=='=26.4' and meta['environment']=='client'
    assert meta['id']=='fsrcraft' and meta['name']=='FSRCraft'
    labels=json.loads(jar.read('assets/fsrcraft/lang/en_us.json'))
    assert labels['key.category.fsrcraft.fsrcraft']=='FSRCraft'
    assert labels['key.mcupscaler.menu']=='Open FSRCraft Menu'
    assert meta['icon'] in jar.namelist() and not meta.get('breaks')
    assert 'D3D12GpuSurfaceMixin' in json.loads(jar.read(meta['mixins'][0]))['client']
    assert all(not item.startswith('dev/mcupscaler/') for item in jar.namelist())
    assert meta['entrypoints']['client'][0].replace('.','/')+'.class' in jar.namelist()
    for item in jar.namelist():
        assert not item.startswith(('net/minecraft/', 'com/mojang/'))
        if item.endswith('.json'):
            json.loads(jar.read(item))
    mix=json.loads(jar.read(meta['mixins'][0]))
    for name in mix['client']:
        assert mix['package'].replace('.','/')+'/'+name+'.class' in jar.namelist()
    native='natives/windows-x64/'
    assert jar.read(native+'amd_fidelityfx_vk.dll')==Path('.deps/ffx/PrebuiltSignedDLL/amd_fidelityfx_vk.dll').read_bytes()
    bridge=jar.read(native+'dlss_bridge.dll')
    symbols=re.findall(r'findOrThrow\("([^"]+)"',Path('port/main/java/dev/fsrcraft/DlssNative.java').read_text())
    assert symbols and all(n.encode()+b'\0' in bridge for n in symbols)
    if len(sys.argv) > 1:
        exports = Path(sys.argv[1]).read_text(errors="replace")
        for symbol in symbols:
            assert re.search(r"\b" + re.escape(symbol) + r"\b", exports), symbol
        print("Verified PE export table")
    print('Archive checks passed:',len(mix['client']),'mixins and',len(symbols),'bridge symbol names')
