"""Native Rive pose export. The two calibration mattes exist only in a temporary copy."""
import argparse
from pathlib import Path
import re
import shutil
import subprocess
import tempfile

import numpy as np
from PIL import Image
from scipy import ndimage

root = Path(__file__).resolve().parents[2]
project = root / "assets/empu-rive-fiel"
parser = argparse.ArgumentParser()
parser.add_argument("--rive",required=True)
parser.add_argument("--output",type=Path,default=root/"docs/assets/empu")
args=parser.parse_args()
args.output.mkdir(exist_ok=True,parents=True)
source=(root/"android/app/src/main/java/pe/tuempuje/app/ui/components/EmpuRive.kt").read_text(encoding="utf-8-sig")
def values(line):
    return [float(n.strip().removesuffix("f")) for n in line.split(",")]
face=dict((key,values(line)) for key,line in re.findall(r"^    ([A-Z]+)\(listOf\(([^\n]+)\)\)",source,re.M))
stance=dict((key,values(line)) for key,line in re.findall(r"EmpuExpression\.([A-Z]+) -> listOf\(([^\n]+)\)",source))
fields=re.findall(r'"([^"]+)"',re.search(r"faceProperties = listOf\(([^\n]+)\)",source)[1])
poses=[
    ("saluda","HAPPY","work","flujo",1,18,0,0),
    ("piensa","THINKING","tech","flujo",4,33,-3,-4),
    ("cv","FOCUSED","business","flujo",4,45,6,1),
    ("celebra","EXCITED","learner","flujo",3,26,0,-2),
    ("saluda-prisma","HAPPY","work","prisma",1,18,0,0),
    ("saluda-horizonte","HAPPY","work","horizonte",1,18,0,0),
]
with tempfile.TemporaryDirectory(prefix="empu-matte-") as temp:
    work=Path(temp)
    for name in ("artwork.rml","scene.rml","rive.yaml"):
        shutil.copyfile(project/name,work/name)
    (work/"art").mkdir()
    for name in ("eyes.png","props.png"):
        shutil.copyfile(project/"art"/name,work/"art"/name)
    subprocess.run(["git","apply","--recount","--unidiff-zero","-p0",str(Path(__file__).with_name("matte.patch"))],cwd=work,check=True)
    for name,expression,outfit,palette,action,frames,gaze_x,gaze_y in poses:
        shutil.copyfile(root/"android/app/src/main/res/raw"/f"empu_{palette}_{outfit}.webp",work/"art/default-work.webp")
        body=stance[expression].copy()
        if action in (1,3):body[2:4]=[0,0]
        if name=="cv":body[3]=.83
        model=dict(zip(fields,face[expression],strict=True))
        model.update(zip(["lean","height","leftGesture","rightGesture","capTilt"],body,strict=True))
        model.update(eyeOpacity=1-face[expression][1],action=action,gazeX=gaze_x,gazeY=gaze_y,documentOpacity=int(name=="cv"))
        samples=[]
        for matte in (0,1):
            frame=work/f"{name}-{matte}.png"
            commands=["viewport 1040x1080","fit contain",f"data emotion={matte}"]
            commands.extend(f"data {key}={value}" for key,value in model.items())
            commands.extend([f"advance {frames}",f"screenshot {frame.as_posix()}","quit"])
            result=subprocess.run([args.rive,str(work),"--commands"],input="\n".join(commands),text=True,capture_output=True,encoding="utf-8",errors="replace")
            if result.returncode or re.search(r"^err\b",result.stdout,re.M): raise RuntimeError(result.stderr+result.stdout)
            with Image.open(frame) as rgb:samples.append(np.asarray(rgb.convert("RGB"),dtype=np.float32))
        black,white=samples
        if black[0,0].max()>1 or white[0,0].min()<254:raise ValueError("El fondo de calibración no cubre el render")
        alpha=np.clip(255-np.median(white-black,axis=2),0,255)
        rgb=np.clip(black*255/np.maximum(alpha[:,:,None],1),0,255)
        # The native matte has a few isolated one-pixel color fragments.
        # Keep the articulated character and props, discard only components
        # smaller than 36 pixels, preserving the soft edge of each large piece.
        alpha[alpha<12]=0
        labels,count=ndimage.label(alpha>=16)
        areas=np.bincount(labels.ravel())
        keep=np.zeros(count+1,dtype=bool)
        keep[1:]=areas[1:]>=36
        valid=ndimage.binary_dilation(keep[labels],iterations=2)
        alpha[~valid]=0
        rgba=np.dstack([rgb,alpha]).round().astype(np.uint8)
        if np.mean(alpha>=253)<.12 or np.mean(alpha==0)<.15:
            for matte,sample in enumerate(samples): Image.fromarray(sample.astype(np.uint8)).save(root/"tmp"/f"empu-{name}-matte{matte}.png")
            raise ValueError(f"{name}: opaco={np.mean(alpha>=253):.3f}, transparente={np.mean(alpha==0):.3f}")
        Image.fromarray(rgba).save(args.output/f"empu-{name}.png",optimize=True)
        print(f"{name}: 1040 x 1080, RGBA",flush=True)
