import * as T from "./three.module.js";

// Units match the Empu artboard. Coordinates here are relative to the garment's
// centre, with Y up and Z towards the camera. All eight pieces use this last.
const materials = new Map();
function oval(group, x, y, z, rx, ry, rz, color) {
  if (!materials.has(color)) materials.set(color, new T.MeshStandardMaterial({color, roughness:.32}));
  const mesh = new T.Mesh(new T.SphereGeometry(1, 56, 40), materials.get(color));
  mesh.position.set(x,y,z); mesh.scale.set(rx,ry,rz); group.add(mesh); return mesh;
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
      const front=lip[segment]+(lip[segment+1]-lip[segment])*(u*8-segment)+3;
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
  const coat=new T.Mesh(geo,new T.MeshStandardMaterial({map:fabric,transparent:true,alphaTest:.11,roughness:.78,metalness:0}));
  coat.position.z=40; g.add(coat);
  return g;
}

// A rounded front relief traced from the approved staircase, preserving all three
// steps. The cloth uses the same coordinates, lighting and depth buffer as the clay.
function clay(texture) {
  const positions=[], uv=[], indices=[],cols=104,rows=88;
  const src=document.createElement("canvas");src.width=cols+1;src.height=rows+1;
  const ctx=src.getContext("2d");
  const u0=.0239,u1=.3174,v0=.1691,v1=.4083;
  const {width,height}=texture.image;
  ctx.drawImage(texture.image,width*u0,height*v0,width*(u1-u0),height*(v1-v0),0,0,cols+1,rows+1);
  const rgba=ctx.getImageData(0,0,cols+1,rows+1).data;
  const distances=new Float32Array((cols+1)*(rows+1));
  for(let i=0;i<distances.length;i++) distances[i]=rgba[4*i+3]<96 ? 0 : 100;
  for(const step of [1,-1]) {
    for(let yi=0;yi<=rows;yi++) for(let xi=0;xi<=cols;xi++) {
      const x=step===1?xi:cols-xi, y=step===1?yi:rows-yi, i=y*(cols+1)+x;
      if(!x||!y||x===cols||y===rows) {distances[i]=0;continue;}
      distances[i]=Math.min(distances[i],distances[i-step]+1,distances[i-step*(cols+1)]+1,
        distances[i-step*(cols+1)-step]+1.414,distances[i-step*(cols+1)+step]+1.414);
    }
  }
  for(let row=0;row<=rows;row++) for(let col=0;col<=cols;col++) {
    const u=col/cols,v=row/rows,i=row*(cols+1)+col;
    const d=Math.min(1,distances[i]/8);
    positions.push(96+335*u-264,388-(169+272*v),32+18*Math.sqrt(1-(1-d)**2)+2*Math.sin(Math.PI*u));
    uv.push(u0+(u1-u0)*u,1-v0-(v1-v0)*v);
    if(row&&col) indices.push(i-cols-2,i-1,i,i-cols-2,i,i-cols-1);
  }
  const geo=new T.BufferGeometry();
  geo.setAttribute("position",new T.Float32BufferAttribute(positions,3));geo.setAttribute("uv",new T.Float32BufferAttribute(uv,2));geo.setIndex(indices);geo.computeVertexNormals();
  const mesh=new T.Mesh(geo,new T.MeshStandardMaterial({map:texture,roughness:.64,alphaTest:.09,transparent:true}));
  mesh.renderOrder=-1;return mesh;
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
  const images={eyes};
  const load = url => new T.TextureLoader().loadAsync(url);
  const names=["work","business","creative","cafe","tech","learner","logistics","organizer"];
  const clothColors=[null,0xf3dec0,0xe98672,null,0x273b55,0xffe7c6,0x283f52,0x293e54];
  function sleeve(texture,rect,right,color,striped) {
    const [u,v,uw,vh]=rect;
    const g=new T.Group();
    g.add(new T.Mesh(new T.PlaneGeometry(2,2),new T.ShaderMaterial({
      transparent:true,
      uniforms:{skin:{value:texture}, region:{value:new T.Vector4(u,1-v-vh,uw,vh)}, dye:{value:new T.Color(color)},side:{value:right?1:0}, stripe:{value:striped?1:0}},
      vertexShader:"varying vec2 tex; void main(){tex=uv;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}",
      fragmentShader:`varying vec2 tex; uniform sampler2D skin; uniform vec4 region; uniform vec3 dye; uniform float side,stripe;
      void main(){vec4 base=texture2D(skin,region.xy+region.zw*tex);
        float dist=mix(1.-tex.x,.55*tex.x+.45*tex.y,side);
        float shade=.55+.75*dot(base.rgb,vec3(.21,.72,.07));
        vec3 textile=dye*shade;
        textile=mix(textile,vec3(.39,.69,.57)*shade,stripe*(smoothstep(.30,.315,dist)-smoothstep(.335,.35,dist)));
        textile*=1.-.17*(smoothstep(.348,.362,dist)-smoothstep(.365,.375,dist));
        gl_FragColor=vec4(mix(textile,base.rgb,smoothstep(.365,.382,dist)),base.a);
        #include <colorspace_fragment>
      }`
    })));
    return g;
  }
  function footwear(right,formal) {
    const g=new T.Group();
    // Solid ankle runs into the upper. No empty opening is visible from camera.
    oval(g,0,13,0,8,16,8,0x213749);
    oval(g,0,-10,0,22,7.3,16,formal?0x182a35:0xf1ddbb);
    oval(g,0,-6,2,22,9.2,16,0x21364b);
    oval(g,0,-2,1,17.5,12.5,13.5,0x283e50);
    if(!formal) for(let j=0;j<2;j++) {
      const lace=oval(g,0,-j*3+2,13,8.5-j,1.25,1.4,0x7cd8af); lace.rotation.z=.055;
    }
    g.rotation.y=right?.34:-.34;
    return g;
  }
  function photograph(group,w,h,vw,vh,cx=0,cy=0) {
    const camera=new T.OrthographicCamera(cx-vw/2,cx+vw/2,cy+vh/2,cy-vh/2,1,1200);
    camera.position.z=600; r.setSize(w,h,false);scene.add(group);r.render(scene,camera);scene.remove(group);return r.domElement;
  }
  for(const palette of ["flujo","prisma","horizonte"]) {
    const skin=await load("/"+palette+".png"); skin.colorSpace=T.SRGBColorSpace;
    const torso=clay(skin);
    for(let i=0;i<8;i++) {
      const sheet=document.createElement("canvas");sheet.width=960;sheet.height=960;
      const c=sheet.getContext("2d");c.drawImage(skin.image,0,0,960,960);
      const fitted=garment(i,fabric); fitted.add(torso);
      // Body, neckline, hem and all fasteners share one physical pose and one
      // exported sprite. The Android rig has no independent clothing layer.
      c.clearRect(0,0,320,480);
      c.drawImage(photograph(fitted,512,448,360,312,0,87),4,40,312,272);
      fitted.remove(torso);
      // Cloth sleeves follow the shoulder in the arm texture. An apron leaves
      // the arms uncovered. Wrists and palms remain available for the hand prop.
      if(clothColors[i]!==null) for(const right of [false,true]) {
        const rect=right?[.0463,.6053,.2663,.2496]:[.681,.2153,.2719,.126];
        const [u,v,uw,vh]=rect;
        c.clearRect(u*960,v*960,uw*960,vh*960);
        c.drawImage(photograph(sleeve(skin,rect,right,clothColors[i],i===5||i===6),300,220,2,2),u*960,v*960,uw*960,vh*960);
      }
      // Keep both ankles inside their shoes at every point of the gait cycle.
      for(const right of [false,true]) {
        const u=right?.7169:.3724,v=.634,w=right?.2353:.2384,h=.1938;
        c.clearRect(u*960,v*960,w*960,h*960);
        c.drawImage(photograph(footwear(right,i===1||i===3||i===7),140,128,48,48,0,5),u*960,v*960,w*960,h*960);
      }
      images[palette+"_"+names[i]]=sheet.toDataURL("image/webp",.95);
    }
    skin.dispose();
  }
  r.dispose();return images;
}
