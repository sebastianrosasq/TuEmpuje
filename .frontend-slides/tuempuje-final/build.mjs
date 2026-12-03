import fs from 'node:fs/promises';
import path from 'node:path';
import {createRequire} from 'node:module';
import {runtime,helpersModule} from './runtime-config.mjs';
const {Presentation,PresentationFile}=await import(runtime);
const {FontLibrary}=createRequire(runtime)('skia-canvas');
const {makeSpeakerNotesParagraphs}=await import(helpersModule);
const dir=path.resolve('tmp/presentation-final');await fs.mkdir(dir,{recursive:true});
const originalSymbol=await fs.readFile('docs/assets/tuempuje-simbolo.svg','utf8');
const watermark=originalSymbol.replace('<title id="title">Símbolo de TuEmpuje</title>','<title id="title">Símbolo de TuEmpuje</title><defs><linearGradient id="mint-fade" x1="0" y1="1" x2="1" y2="0"><stop offset="0" stop-color="#FFFFFF"/><stop offset=".55" stop-color="#ECF8F4"/><stop offset="1" stop-color="#DFF3ED"/></linearGradient><linearGradient id="silver-fade" x1="0" y1="1" x2="1" y2="0"><stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="#EDF2F5"/></linearGradient></defs>').replaceAll('fill="#20b3a0"','fill="url(#mint-fade)"').replace('fill="#d0dbe7"','fill="url(#silver-fade)"');
await fs.writeFile(path.join(dir,'logo-watermark.svg'),watermark);
const sharp=createRequire(runtime)('sharp');
// Rasterize the real standalone symbol, not the square app icon. PNG alpha is
// preserved by PowerPoint and Google Slides without an SVG fallback rectangle.
const transparentMark=originalSymbol.replace('<title id="title">Símbolo de TuEmpuje</title>','<title id="title">Símbolo de TuEmpuje</title><defs><linearGradient id="fade" x1="0" y1="1" x2="1" y2="0"><stop offset="0" stop-color="#20B3A0" stop-opacity=".045"/><stop offset="1" stop-color="#20B3A0" stop-opacity=".14"/></linearGradient></defs>').replaceAll('fill="#20b3a0"','fill="url(#fade)"').replace('fill="#d0dbe7"','fill="url(#fade)"');
await sharp(Buffer.from(transparentMark),{density:600}).resize(1600,1840).png().toFile(path.join(dir,'logo-watermark.png'));
const F={black:'Barlow Black',body:'Barlow',mono:'IBM Plex Mono'};
for(const [family,file]of [[F.black,'Barlow-Black.ttf'],[F.body,'Barlow-Regular.ttf'],[F.mono,'IBMPlexMono-Regular.ttf']])FontLibrary.use(family,[path.resolve('.frontend-slides/tuempuje-final/fonts',file)]);
const C={dark:'#0B1C20',ink:'#163B3C',deep:'#173F40',mint:'#69E5CF',teal:'#14736B',coral:'#FF806B',muted:'#53696B',pale:'#EFF6F3',white:'#FFFFFF'};
const p=Presentation.create({slideSize:{width:1280,height:720}});
const targets=[];let n=0;
function shape(s,x,y,w,h,fill,kind='rect',stroke='none',radius=0){return s.shapes.add({name:'Visual',geometry:kind,...(kind==='ellipse'?{}:{borderRadius:radius}),position:{left:x,top:y,width:w,height:h},fill,line:{style:'solid',fill:stroke,width:stroke==='none'?0:2}})}
function txt(s,t,x,y,w,h,pt=22,color=C.ink,name='Body',font=F.body){const sh=shape(s,x,y,w,h,'none','textbox');sh.name=name;sh.text=t;sh.text.style={typeface:font,fontSize:pt+'pt',color,insets:0,wrap:'none',bold:false};return sh;}
function heading(s,lines,x,y,w,pt=44,color=C.ink,step=69){for(const [i,line]of lines.entries()){const t=line.replace(/[.]$/u,'');const sh=txt(s,t,x,y+i*step,w,step+13,pt,color,'Title '+(i+1),F.black);targets.push({slide:n,name:sh.name,text:t,order:i});}}
function label(s,t,x,y,w=500,color=C.muted){return txt(s,t,x,y,w,29,12,color,'Label',F.mono);}
async function image(s,file,x,y,w,h){const b=await fs.readFile(file);return s.images.add({blob:b.buffer.slice(b.byteOffset,b.byteOffset+b.byteLength),contentType:file.endsWith('.svg')?'image/svg+xml':'image/png',fit:'contain',position:{left:x,top:y,width:w,height:h}});}
async function slide(section,dark=false){const s=p.slides.add();n++;s.background.fill=dark?C.dark:C.white;if(!dark)await image(s,path.join(dir,'logo-watermark.png'),414,100,452,520);await image(s,'docs/assets/tuempuje-icono.svg',72,35,36,40);txt(s,'TuEmpuje',120,37,300,38,21,dark?C.white:C.ink,'Brand',F.black);label(s,section,768,46,445,dark?C.mint:C.muted);if(n!==1)label(s,String(n).padStart(2,'0')+' / 08',1100,672,120,dark?C.mint:C.muted);return s;}
function notes(s,cues){s.speakerNotes.text=makeSpeakerNotesParagraphs({cues,sources:['AGENTS.md; docs/TAREAS.md; docs/22-evaluacion-ia-empu.md. Empu exportado del código actual drawEmpuCharacter de Empu.kt. Única captura: imagen de la APK enviada por el usuario, codex-clipboard-d743d0aa-dcff-4180-a482-f4f1c80c7115.png.']});}
const pose=x=>'docs/assets/empu/empu-'+x+'.png';
// 1. Studio typography and current app mascot on the editorial cover.
{const s=await slide('Primeras experiencias / Trabajos cortos',true);
 shape(s,828,205,350,350,C.deep,'ellipse');
 heading(s,['Empezar','también','cuenta'],72,142,810,72,C.white,108);
 // A single mint phrase gives the cover a clear focal point.
 s.shapes.items.find(sh=>sh.name==='Title 3').text.color=C.mint;
 txt(s,'Una oportunidad. Un trabajo.\nUn siguiente paso.',78,516,700,91,25,C.white);
 await image(s,pose('saluda'),783,138,442,442);
 label(s,'Empu te acompaña',863,585,360,C.mint);
 label(s,'Primeras experiencias / Nuevas posibilidades',78,654,750,'#A7C0BD');
 notes(s,['Abrir con la misión: acercar primeras experiencias laborales y trabajos cortos.','Empu se reproduce mediante las poses exportadas del mismo código que usa la aplicación.']);}
// 2. The pain is a short story, not an invented market statistic.
{const s=await slide('01 / El problema');
 heading(s,['Tiene habilidades.','Le falta cómo demostrarlas'],72,132,1140,44,C.ink,69);
 label(s,'Andrea / Estudiante en Arequipa',78,305,800,C.teal);
 txt(s,'Andrea postuló a una tienda en Arequipa.\nLa rechazaron por falta de experiencia.\nSigue buscando, aunque ya editó videos\ny apoyó en actividades de su instituto.',78,354,785,174,24);
 txt(s,'Tiene habilidades, pero aún no sabe\ncómo mostrarlas en su primer CV.',78,548,825,86,23,C.muted);
 shape(s,935,347,226,226,C.pale,'ellipse');
 await image(s,pose('piensa'),880,307,340,340);
 label(s,'Historia ilustrativa',930,636,280);
 notes(s,['Andrea es una historia ilustrativa y no un testimonio investigado.','Centrar el dolor en describir lo aprendido y saber cómo empezar.']);}
// 3. Flat editorial journey. Big native numbers are the visual exhibit.
{const s=await slide('02 / La solución');
 heading(s,['Una oportunidad hoy.','Experiencia para mañana'],72,132,1140,46,C.ink,72);
 txt(s,'Conectamos a quienes buscan su primera experiencia\ncon personas y empresas que necesitan apoyo.',78,307,1125,86,23);
 const steps=[['01','Encuentra','Busca una oportunidad\ncon condiciones claras.'],['02','Participa','Presenta tu perfil y CV.\nCoordina con quien publica.'],['03','Crece','Registra lo aprendido\ny elige qué añadir al CV.']];
 for(const[i,[num,h,b]]of steps.entries()){const x=78+i*394;txt(s,num,x,421,220,115,68,i===2?C.coral:C.teal,'Key data',F.black);txt(s,h,x,542,350,44,28,C.ink,'Panel heading',F.black);txt(s,b,x,597,360,67,20,C.muted);}
 notes(s,['Relacionar la búsqueda, la coordinación y la bitácora como partes de un mismo recorrido.','Registrar una experiencia no equivale a certificarla.']);}
// 4. The only product screenshot is the recent one supplied by the user.
{const s=await slide('03 / Demostración en vivo');
 heading(s,['Del primer vistazo','a tu siguiente paso'],72,132,825,44,C.ink,69);
 const steps=[['01','Explora','Revisa tareas, modalidad y pago.'],['02','Prepara','Elige el CV y revisa tu postulación.'],['03','Coordina','Conversa desde Mensajes.'],['04','Conserva','Lleva lo aprendido a Mi impulso.']];
 for(const[i,[num,h,b]]of steps.entries()){const y=323+i*79;label(s,num,79,y+5,65,i===0?C.teal:C.muted);txt(s,h,143,y,250,40,24,C.ink,'Panel heading',F.black);txt(s,b,143,y+38,690,38,20,C.muted);}
 shape(s,915,130,265,518,C.dark,'roundRect','#335255',28);
 await image(s,'.frontend-slides/tuempuje-final/assets/explorar-actual.png',928,140,239,496);
 label(s,'TuEmpuje / APK actual',919,654,320,C.teal);
 notes(s,['Abrir la app en el teléfono y recorrer los pasos con cuentas de presentación.','La única imagen utilizada como evidencia de producto es la captura reciente que envió el usuario.','No se añadieron pantallas antiguas ni conceptos como si fueran capturas actuales.']);}
// 5. Current AI behavior with the current CV pose.
{const s=await slide('04 / Qué hace la IA por ti');
 heading(s,['Empu te ayuda','a ponerlo en palabras'],72,132,1120,46,C.ink,72);
 txt(s,'Cuando buscas trabajo',78,337,790,46,27,C.teal,'Panel heading',F.black);
 txt(s,'Analiza tu PDF y propone información para el CV.\nTe ayuda a redactar experiencia y habilidades.',78,395,810,83,23);
 txt(s,'Cuando necesitas apoyo',78,515,790,46,27,C.teal,'Panel heading',F.black);
 txt(s,'Convierte tu necesidad en un borrador con tareas,\nrequisitos y preguntas por completar.',78,573,810,83,23);
 shape(s,953,357,213,213,C.pale,'ellipse');
 await image(s,pose('cv'),886,307,338,338);
 notes(s,['Operaciones actuales: draftOpportunity, draftResume y reviewResumePdf.','El PDF devuelve bloques de texto. La extracción estructurada con citas y la evaluación por requisito son próximas fases sujetas al modelo aprobado.','La persona revisa y corrige antes de utilizar el contenido.']);}
// 6. Native editable diagram, explained as a user action and response.
{const s=await slide('05 / Cómo funciona');
 heading(s,['Tú haces una acción.','La app organiza la respuesta'],72,132,1140,42,C.ink,67);
 const cols=[['Interfaz','Lo que ves y tocas.','Kotlin\nJetpack Compose'],['Estado','Carga, éxito y error.','ViewModel\nStateFlow'],['Servicios','Conservan datos y ayudan.','Firebase / Room\nSupabase / Gemini']];
 for(const[i,[h,b,c]]of cols.entries()){const x=78+i*394;
  if(i===0){shape(s,x+7,336,41,65,'none','roundRect',C.teal,8);shape(s,x+18,389,20,3,C.teal);}
  else if(i===1){[0,1,2].forEach(j=>shape(s,x,337+j*19,65,9,j===1?C.mint:C.teal,'roundRect','none',3));}
  else{shape(s,x,345,64,48,C.teal,'roundRect','none',8);shape(s,x,336,64,20,C.mint,'ellipse');shape(s,x,377,64,20,C.teal,'ellipse');}
  txt(s,h,x,427,350,52,31,C.ink,'Panel heading',F.black);txt(s,b,x,493,360,60,20,C.muted);txt(s,c,x,575,350,73,20,C.teal);
  if(i<2)txt(s,'→',x+280,347,65,50,32,C.teal,'Connector',F.body);
 }
 notes(s,['En el asistente: la pantalla envía eventos al AssistantViewModel, observa StateFlow y recibe una respuesta del gateway.','No afirmar que toda la aplicación terminó la migración.','Firebase AI Logic conecta con Gemini. Auth y Firestore gestionan identidad y datos, Room persistencia local y Supabase archivos privados.']);}
// 7. Every learning is tied to a concrete completed change.
{const s=await slide('06 / Aprendizajes');
 heading(s,['La calidad está','en cómo conectamos las piezas'],72,132,1140,42,C.ink,67);
 const lessons=[['Separar','Las llamadas de IA salen de la pantalla.\nEl ViewModel gestiona su estado.'],['Revisar','La persona mantiene el control\nsobre el texto que propone Empu.'],['Comprobar','Probamos carga, éxito, error y cancelación\ncon un asistente falso.']];
 for(const[i,[h,b]]of lessons.entries()){const y=338+i*110;txt(s,h,78,y,270,46,27,C.ink,'Panel heading',F.black);txt(s,b,330,y+2,710,84,22,C.muted);}
 // A quiet product illustration reinforces the human review lesson.
 await image(s,pose('saluda'),1040,433,171,171);
 notes(s,['La tarea T1 separó llamadas de IA de Composables conservando el comportamiento y el contrato anti-invención.','Las pruebas usan un asistente falso para controlar éxito, errores y cancelación.','El próximo diseño de IA necesita datos estructurados antes de ampliar operaciones.']);}
// 8. Large scan-ready QR codes and a native editable team list.
{const s=await slide('Equipo / Proyecto / Código',true);
 heading(s,['Empezar también','cuenta'],72,130,865,60,C.white,90);
 txt(s,'Gracias. ¿Preguntas?',79,346,760,60,30,C.mint,'Closing',F.black);
 txt(s,'Sebastián Rosas Quispe\nDaniela Grecia Apaza Cano\nTomás Gabriel Cary Bernal\nHeidi Nicole Zela Contreras',79,454,730,172,23,C.white);
 await image(s,pose('celebra'),933,111,260,260);
 for(const[name,x,labelText,url]of [['github',818,'GitHub','https://github.com/sebastianrosasq/TuEmpuje'],['vitrina',1020,'Vitrina','https://vitrina.xrlabs.lat/proyectos/tuempuje']]){
  await image(s,'.frontend-slides/tuempuje-final/assets/'+name+'.png',x,432,174,174);
  const t=label(s,labelText,x+2,624,195,C.white);t.hyperlink={uri:url,isExternal:true};
 }
 notes(s,['Cerrar con la misión de impulsar el primer paso y construir trayectoria.','Los dos QR codifican los enlaces directos al repositorio y al proyecto en Vitrina.','Cada QR mide más de 4 cm en la diapositiva de 16:9 y conserva zona blanca de seguridad.']);}
await (await PresentationFile.exportPptx(p)).save(path.join(dir,'candidate.pptx'));
await fs.writeFile(path.join(dir,'animation-targets.json'),JSON.stringify(targets,null,2));
for(const[i,s]of p.slides.items.entries()){const b=await p.export({slide:s,format:'png',scale:1});await fs.writeFile(path.join(dir,`draft-${i+1}.png`),new Uint8Array(await b.arrayBuffer()));}
console.log('Created eight editable slides; ready for PowerPoint font embedding and motion.');
