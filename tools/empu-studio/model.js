import * as T from "./three.module.js";

// Units match the Empu artboard. Coordinates here are relative to the garment's
// centre, with Y up and Z towards the camera. All eight pieces use this last.
const materials = new Map();
function oval(group, x, y, z, rx, ry, rz, color) {
  if (!materials.has(color)) materials.set(color, new T.MeshStandardMaterial({color, roughness:.32}));
  const mesh = new T.Mesh(new T.SphereGeometry(1, 56, 40), materials.get(color));
  mesh.position.set(x,y,z); mesh.scale.set(rx,ry,rz); group.add(mesh);
}

// Landmarks on the FRONT lip of each material, in source atlas pixels. Behind
// that lip sits the mascot's body. Sampling a rectangle exposes the empty neck.
const patterns = [
  [5,313,492,[305,306,325,340,347,340,325,306,305]],
  [318,627,494,[306,310,328,341,347,341,327,309,305]],
  [631,936,494,[308,312,328,341,347,340,325,305,298]],
  [943,1252,493,[309,312,325,336,340,336,325,311,308]],
  [4,313,1037,[829,828,845,868,917,868,845,828,829]],
  [318,626,1037,[837,843,857,870,894,870,857,843,837]],
  [630,937,1037,[836,843,856,866,872,866,856,843,836]],
  [943,1252,1037,[836,842,857,865,872,865,857,842,836]],
];
function garment(index, fabric) {
  const [left,right,hem,lip] = patterns[index];
  const positions=[], uv=[], indices=[], cols=96, rows=32;
  for(let row=0;row<=rows;row++) {
    const v=row/rows;
    for(let col=0;col<=cols;col++) {
      const u=col/cols, a=u*2-1, segment=Math.min(7,Math.floor(u*8));
      const front=lip[segment]+(lip[segment+1]-lip[segment])*(u*8-segment);
      const corner=Math.pow(Math.abs(a),3);
      const yTop=31+25*corner-(index===4?9*(1-corner):0);
      const yBottom=-57+8*corner;
      const x=a*(165+2*Math.sin(Math.PI*v));
      const z=48*Math.pow(Math.max(0,1-Math.pow(Math.abs(a),4)),.25)+3.2*Math.sin(v*Math.PI);
      positions.push(x,yTop*(1-v)+yBottom*v,z);
      uv.push((left+(right-left)*u)/1254,1-(front+(hem-front)*v)/1254);
      if(row && col) {
        const i=row*(cols+1)+col;
        indices.push(i-cols-2,i-1,i, i-cols-2,i,i-cols-1);
      }
    }
  }
  const geo=new T.BufferGeometry();
  geo.setAttribute("position",new T.Float32BufferAttribute(positions,3));
  geo.setAttribute("uv",new T.Float32BufferAttribute(uv,2));
  geo.setIndex(indices); geo.computeVertexNormals();
  const g=new T.Group();
  g.add(new T.Mesh(geo,new T.MeshStandardMaterial({map:fabric,transparent:true,roughness:.72,metalness:0})));
  return g;
}
export async function bake() {
  const fabric=await new T.TextureLoader().loadAsync("/fabric.png");
  fabric.colorSpace=T.SRGBColorSpace;
  const r=new T.WebGLRenderer({alpha:true,antialias:true,preserveDrawingBuffer:true});
  r.setClearColor(0,0);
  const scene=new T.Scene();
  scene.add(new T.HemisphereLight(0xfff6e7,0x9cb4cb,1.65));
  function light(x,y,z,color,power) {
    const l=new T.DirectionalLight(color,power); l.position.set(x,y,z);scene.add(l);
  }
  light(-120,170,190,0xfff2dc,2.45); light(150,90,-70,0xbdffee,1.9); light(75,-15,70,0xc5d9f4,.38);
  function atlas(cols,rows,w,h,viewWidth,viewHeight,builder) {
    const canvas=document.createElement("canvas"); canvas.width=cols*w;canvas.height=rows*h;
    const ctx=canvas.getContext("2d");
    const cam=new T.OrthographicCamera(-viewWidth/2,viewWidth/2,viewHeight/2,-viewHeight/2,1,1200);
    cam.position.z=600; r.setSize(w,h,false);
    for(let i=0;i<cols*rows;i++) {
      const g=builder(i);scene.add(g);r.render(scene,cam);
      ctx.drawImage(r.domElement,(i%cols)*w,Math.floor(i/cols)*h);scene.remove(g);
    }
    return canvas.toDataURL("image/png");
  }
  const tailored=atlas(4,2,640,320,360,180,index=>garment(index,fabric));
  const eyes=atlas(2,1,160,200,48,60,index=>{
    const g=new T.Group();
    if(index===0) oval(g,0,0,0,21.4,28,11,0xf7f6ee);
    else {
      oval(g,0,0,0,12.4,16.5,6.5,0x10283c);
      oval(g,-3.6,6.5,6,2.35,2.7,.9,0xfffcf1);
      oval(g,4,-6,6,.85,1,.45,0xb7d9dc);
    }
    return g;
  });
  r.dispose(); return {tailored,eyes};
}
