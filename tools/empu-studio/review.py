"""Proof sheets and motion proof from the native Rive renderer (offline, no APK instrumentation)."""
import argparse
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
from PIL import Image, ImageDraw, ImageFont

root = Path(__file__).resolve().parents[2]
project = root / "assets/empu-rive-fiel"
parser = argparse.ArgumentParser()
parser.add_argument("--rive", required=True)
parser.add_argument("--output", type=Path, required=True)
args = parser.parse_args()
output = args.output.resolve()
output.mkdir(parents=True, exist_ok=True)
raw = (root / "tmp/empu-studio-frames").resolve()
raw.mkdir(parents=True, exist_ok=True)
wardrobe = [
    ("work", "En marcha"), ("business", "Primer empleo"), ("creative", "Creativo"), ("cafe", "Cafetería"),
    ("tech", "Tecnología"), ("learner", "Aprendiz"), ("logistics", "Logística"), ("organizer", "Organización"),
]
expression_names = [
    ("serene","Sereno"), ("attentive","Atento"), ("curious","Curioso"), ("focused","Concentrado"),
    ("thinking","Pensativo"), ("understanding","Comprensivo"), ("happy","Contento"), ("excited","Entusiasmado"),
    ("proud","Orgulloso"), ("reassuring","Cercano"), ("uncertain","Indeciso"), ("surprised","Sorprendido"),
    ("concerned","Preocupado"), ("discouraged","Desanimado"), ("relieved","Aliviado"), ("resting","En reposo"),
]

def render(scene, commands):
    result = subprocess.run([args.rive, str(scene), "--commands"], input="\n".join(commands + ["quit"]),
                            capture_output=True, text=True, encoding="utf-8", errors="replace")
    if result.returncode or re.search(r"^err\b", result.stdout, re.M):
        raise RuntimeError((result.stdout + result.stderr)[-3000:])

def font(size):
    try:
        return ImageFont.truetype(str(Path(os.environ["WINDIR"]) / "Fonts/segoeuib.ttf"),size)
    except (KeyError, OSError):
        return ImageFont.load_default(size=size)

def sheet(items, cols, dest, heading):
    w, h = 260, 270
    board = Image.new("RGB",(w*cols,64 + ((len(items)+cols-1)//cols)*(h+39)),"#1d1d1d")
    text = ImageDraw.Draw(board)
    text.text((20,10),heading,font=font(29),fill="#f0f4ef")
    for index,(filename,label) in enumerate(items):
        x,y = (index%cols)*w, 64+(index//cols)*(h+39)
        with Image.open(filename) as frame:
            board.paste(frame.convert("RGB").resize((w,h), Image.Resampling.LANCZOS),(x,y))
        text.text((x+w//2,y+h),label,font=font(17),fill="#bce3d6",anchor="mt")
    board.save(dest,optimize=True)

all_outfits=[]
with tempfile.TemporaryDirectory(prefix="empu-proof-") as temp:
    work=Path(temp)
    for name in ("artwork.rml","scene.rml","rive.yaml"):
        shutil.copyfile(project/name,work/name)
    (work/"art").mkdir()
    for name in ("eyes","props"):
        shutil.copyfile(project/"art"/(name+".png"),work/"art"/(name+".png"))
    for palette in ["flujo","prisma","horizonte"]:
        # Production injects the same resource via the Rive image binding. Native
        # CLI uses its default image, so substitute only that file in this copy.
        for index,(binding,label) in enumerate(wardrobe):
            shutil.copyfile(root/"android/app/src/main/res/raw"/f"empu_{palette}_{binding}.webp",work/"art/default-work.webp")
            path=raw/f"{palette}-{binding}.png"
            render(work,["viewport 520x540","fit contain","data leftGesture=-.88","data rightGesture=.52",
                         "advance 15",f"screenshot {path.as_posix()}"])
            all_outfits.append((path,label+" · "+palette.capitalize()))

sheet(all_outfits, 8, output/"vestuario-y-paletas.jpg","Empu  /  Vestuario y paletas")
faces = root/"tmp/empu-facial-review"
sheet([(faces/(key+".png"),name) for key,name in expression_names],4,output/"expresiones.jpg","Empu  /  Expresión y postura")

motions=[("Saludo",1,54),("Caminar",2,42),("Celebrar",3,96),("Revisar CV",4,108),("Escribir",6,84),("Consultar",7,48),("Asentir",8,27)]
batch=["viewport 520x540","fit contain"]
frames=[]
for index,(name,action,length) in enumerate(motions):
    batch.extend([f"data action={action}",f"data documentOpacity={int(action==4)}",f"data phoneOpacity={int(action==7)}",f"data notebookOpacity={int(action==6)}",
                  f"data rightGesture={.83 if action==4 else 0}",f"data mouthOpen={int(action==3)}",
                  f"data smileX={0 if action==3 else 1}"])
    for step in range(0,length,3):
        path=raw/f"motion-{index}-{step:03}.png"
        batch += ["advance 3",f"screenshot {path.as_posix()}"]
        frames.append((path,name))
render(project,batch)
movie=[]
for path,label in frames:
    with Image.open(path) as source:
        frame=source.convert("RGB").resize((390,405),Image.Resampling.LANCZOS)
    ImageDraw.Draw(frame).text((16,12),label,font=font(18),fill="#d9e8e2")
    movie.append(frame)
movie[0].save(output/"gestos.webp",format="WEBP",save_all=True,append_images=movie[1:],duration=50,loop=0,quality=86)
print("24 combinaciones, 16 expresiones y secuencia de movimiento exportadas.")
