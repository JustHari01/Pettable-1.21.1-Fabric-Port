from hashlib import sha512
from pathlib import Path
import json
import urllib.request
root = Path(__file__).resolve().parent
dep = json.loads((root / 'dependency.json').read_text())
with urllib.request.urlopen(dep['url'],timeout=60) as response:
    jar = response.read()
if sha512(jar).hexdigest() != dep['sha512']:
    raise ValueError("MidnightLib checksum mismatch")
(root / 'midnightlib.jar').write_bytes(jar)
