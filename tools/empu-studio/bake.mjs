// Offline orthographic studio. Only the baked transparent textures ship on Android.
import { chromium } from "playwright-core";
import { createServer } from "node:http";
import { readFile, writeFile } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import path from "node:path";

const root = path.dirname(fileURLToPath(import.meta.url));
const files = new Map([
  ["/model.js", "model.js"],
  ["/three.module.js", "node_modules/three/build/three.module.js"],
  ["/three.core.js", "node_modules/three/build/three.core.js"],
  ["/fabric.png", "../../assets/empu-rive-fiel/art/garments.png"],
  ["/props.png", "../../assets/empu-rive-fiel/art/props.png"],
]);
for (const palette of ["flujo","prisma","horizonte"]) files.set("/"+palette+".png","../../assets/empu-rive-fiel/art/parts-"+palette+".png");
const server = createServer(async (request, response) => {
  if (request.url === "/") {
    response.end('<script type="module">import { bake } from "/model.js"; window.bake = bake;</script>');
    return;
  }
  const file = files.get(request.url);
  if (!file) { response.writeHead(404).end(); return; }
  response.setHeader("Content-Type", file.endsWith(".png") ? "image/png" : "application/javascript");
  response.end(await readFile(path.join(root, file)));
});
await new Promise(resolve => server.listen(0, "127.0.0.1", resolve));
let browser;
try {
  browser = await chromium.launch({ channel: process.env.CHROME_CHANNEL || "chrome", args: ["--enable-unsafe-swiftshader", "--use-angle=swiftshader"] });
  const page = await browser.newPage();
  await page.goto("http://127.0.0.1:" + server.address().port);
  await page.waitForFunction(() => typeof window.bake === "function");
  const images = await page.evaluate(() => window.bake());
  for (const [name, data] of Object.entries(images)) {
    const file=name==="eyes" ? "../../assets/empu-rive-fiel/art/eyes.png" : "../../android/app/src/main/res/raw/empu_"+name+".webp";
    await writeFile(path.join(root, file), Buffer.from(data.split(",")[1], "base64"));
    if (name==="flujo_work") await writeFile(path.join(root, "../../assets/empu-rive-fiel/art/default-work.webp"),Buffer.from(data.split(",")[1],"base64"));
  }
} finally {
  await browser?.close();
  server.close();
}
