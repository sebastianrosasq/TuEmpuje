import path from 'node:path';
import {helpersModule,skillDir,pythonExecutable} from './runtime-config.mjs';
const {finalizePresentation}=await import(helpersModule);
const skill=skillDir;
const result=await finalizePresentation({
 workspaceDir:process.cwd(),
 candidatePath:path.resolve('tmp/presentation-final/animated-embedded.pptx'),
 finalPath:path.resolve(process.env.TUEMPUJE_PRESENTATION_OUTPUT || 'entregables/diapositivas/TuEmpuje-reconstruida.pptx'),
 pythonExecutable,
 integrityValidatorPath:path.join(skill,'container_tools/inspect_presentation_package_integrity.py'),
 layoutValidatorPath:path.join(skill,'container_tools/inspect_presentation_layout_geometry.py'),
 explicitTotalSlideCount:8,
 fontPolicy:{basis:'user_request',families:['Barlow','Barlow Black','IBM Plex Mono'],requestQuote:'Títulos: Barlow Black. Texto: Barlow Regular/Medium, mínimo 18 pt. Etiquetas pequeñas: IBM Plex Mono, mínimo 12 pt. No uses Georgia ni Calibri.'},
 layoutArgs:['--expected-slide-size-emu','12192000,6858000'],
 verifyArtifactToolImport:true,
 receiptPath:path.resolve('tmp/presentation-final/validation-mensaje-final.json'),
});console.log(JSON.stringify(result));
