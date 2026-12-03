"""Render art-review frames from the Rive source and the actual Android facial presets.

This does not generate RML or alter raster images. CLI captures have the viewer's
background; transparent production pose export uses the Android render buffer.
"""
import argparse
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
parser = argparse.ArgumentParser()
parser.add_argument("--rive", type=Path, required=True)
parser.add_argument("--output", type=Path, default=ROOT / "tmp/empu-facial-review")
args = parser.parse_args()
source = (ROOT / "android/app/src/main/java/pe/tuempuje/app/ui/components/EmpuRive.kt").read_text(encoding="utf-8-sig")
properties_match = re.search(r'faceProperties = listOf\(([^\n]+)\)', source)
properties = re.findall(r'"([^\"]+)"', properties_match.group(1))
poses = re.findall(r'^    ([A-Z]+)\(listOf\(([^\n]+)\)\)', source, re.M)
if len(poses) != 16:
    raise SystemExit("Se esperaban las 16 expresiones de la aplicación")
output = args.output.resolve()
output.mkdir(parents=True, exist_ok=True)
commands = ["viewport 1040x1080", "fit contain", "data workOpacity=1", "data shoesOpacity=1"]
postures = dict(re.findall(r'EmpuExpression\.([A-Z]+) -> listOf\(([^\n]+)\)', source))
body_properties = ["lean", "height", "leftGesture", "rightGesture", "capTilt"]
for name, numbers in poses:
    values = [float(value.strip().removesuffix("f")) for value in numbers.split(",")]
    if len(values) != len(properties):
        raise SystemExit(f"Contrato facial incompatible: {name}")
    commands.extend(f"data {prop}={value}" for prop, value in zip(properties, values))
    body = [float(v.strip().removesuffix("f")) for v in postures[name].split(",")]
    commands.extend(f"data {prop}={value}" for prop, value in zip(body_properties, body, strict=True))
    commands += [f"data eyeOpacity={1-values[1]}", "advance 20", f"screenshot {(output / (name.lower()+'.png')).as_posix()}"]
commands.append("quit")
result = subprocess.run([str(args.rive), str(ROOT / "assets/empu-rive-fiel"), "--commands"], input="\n".join(commands), text=True, capture_output=True, encoding="utf-8", errors="replace")
(output / "render.log").write_text(result.stdout + result.stderr, encoding="utf-8")
if result.returncode or "err " in result.stdout:
    raise SystemExit(f"Falló el render; revisar {output / 'render.log'}")
from PIL import Image
for name, _ in poses:
    path = output / (name.lower() + ".png")
    with Image.open(path) as image:
        if image.size != (1040, 1080):
            raise SystemExit(f"Tamaño inesperado: {path}")
print(f"16 renders de revisión creados en {output}. No son PNG transparentes de entrega.")
