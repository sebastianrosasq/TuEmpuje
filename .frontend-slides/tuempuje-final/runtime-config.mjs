import path from 'node:path';
import {pathToFileURL} from 'node:url';

function required(name) {
  const value = process.env[name];
  if (!value) throw new Error(`Configura ${name} con la ruta del runtime de presentaciones disponible en este equipo. Consulta README.md.`);
  return value;
}

const artifactModule = required('TUEMPUJE_ARTIFACT_MODULE');
export const runtime = artifactModule.startsWith('file:') ? artifactModule : pathToFileURL(path.resolve(artifactModule)).href;
export const skillDir = path.resolve(required('TUEMPUJE_PRESENTATIONS_SKILL_DIR'));
export const helpersModule = pathToFileURL(path.join(skillDir,'container_tools/artifact_tool_utils.mjs')).href;
export const pythonExecutable = required('TUEMPUJE_PRESENTATION_PYTHON');
