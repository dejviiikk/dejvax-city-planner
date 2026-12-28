"""Verify exact distributables and write SHA256SUMS.txt; never collect run directories or saves."""
from pathlib import Path
import hashlib
import json
import struct
import zipfile

root = Path(__file__).resolve().parents[1]
properties = dict(line.split('=', 1) for line in (root / 'gradle.properties').read_text().splitlines() if '=' in line and not line.startswith('#'))
version = properties['version']
assert properties['minecraft_version'] == '26.3'
artifacts = []
for stem, mod_id, environment in [('dejvax-city-planner', 'dejvax_city_planner', 'client'), ('dejvax-city-planner-tablet', 'dejvax_city_planner_tablet', '*')]:
    jar = root / 'build/libs' / f'{stem}-{version}.jar'
    with zipfile.ZipFile(jar) as archive:
        assert archive.testzip() is None
        metadata = json.loads(archive.read('fabric.mod.json'))
        assert metadata['id'] == mod_id and metadata['version'] == version
        assert metadata['environment'] == environment
        assert metadata['depends']['minecraft'] == '26.3' and metadata['depends']['java'] == '>=25'
        assert not any('gametest' in name.lower() or name.endswith('Test.class') or '/saves/' in name for name in archive.namelist())
        classes = [name for name in archive.namelist() if name.endswith('.class')]
        assert classes
        for name in classes:
            data = archive.read(name)
            assert data[:4] == b'\xca\xfe\xba\xbe' and struct.unpack('>H', data[6:8])[0] == 69, name
        if environment == 'client':
            assert set(metadata['entrypoints']) == {'client'}
            assert not any('/tablet/' in name for name in classes)
    sources = root / 'build/libs' / f'{stem}-{version}-sources.jar'
    with zipfile.ZipFile(sources) as archive:
        assert archive.testzip() is None
        assert any(name.endswith('.java') for name in archive.namelist())
        assert not any('gametest' in name.lower() or name.endswith('Test.java') for name in archive.namelist())
    artifacts += [jar, sources]

sums = ''.join(f'{hashlib.sha256(path.read_bytes()).hexdigest()}  {path.name}\n' for path in artifacts)
destination = root / 'build/libs/SHA256SUMS.txt'
destination.write_text(sums, encoding='ascii')
print(f'Verified {len(artifacts)} JARs: version {version}, Minecraft 26.3, Java 25; production archives exclude tests.')
print(sums, end='')
