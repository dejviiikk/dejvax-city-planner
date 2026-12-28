"""Copy only explicitly selected rendered PNGs; never include disposable worlds or user data."""
from pathlib import Path
import shutil

root = Path(__file__).resolve().parents[1]
source = root / 'build/run/clientGameTest/screenshots'
target = root / 'docs/screenshots/0.4.2'
target.mkdir(parents=True, exist_ok=True)
for suffix, name in {
    '42-better-world-analysis.png': 'better-world-analysis.png',
    '43-unknown-world-no-recommendations.png': 'unknown-world.png',
    '31-map-czech-scale-4.png': 'map-czech-scale-4.png',
    '33-one-click-world-highlight.png': 'world-highlight.png',
}.items():
    matches = list(source.glob('*' + suffix))
    assert len(matches) == 1, (suffix, matches)
    shutil.copyfile(matches[0], target / name)
print(f'Collected 4 rendered PNGs in {target}')
