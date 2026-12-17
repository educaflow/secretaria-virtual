// Entra en la app con el usuario indicado con Playwright y escribe por stdout las cookies de la sesión, una por línea (NAME=VALUE),
// para pasárselas a `bombadil browser test --cookie`. Uso: node login-cookies.mjs <url de la app> [usuario] [contraseña]
// Sin usuario entra con uno de usuarios-demo.xml al azar, descartando admin y los que sus tests prohíben usar fuera de ellos (sincertificado*, autofirma); la regla es la de usuarios-demo.mjs, la misma que usa spec.ts.
import { readFileSync } from 'node:fs';
import { chromium } from '@playwright/test';
import { parsearUsuarios } from './usuarios-demo.mjs';

function usuarioAleatorio() {
  const usuarios = parsearUsuarios(readFileSync(new URL('../../main/resources/data-demo/input/usuarios-demo.xml', import.meta.url), 'utf8'));
  return usuarios[Math.floor(Math.random() * usuarios.length)];
}

const [url, usuarioArg, contrasenaArg] = process.argv.slice(2);
if (!url) {
  console.error('Uso: node login-cookies.mjs <url de la app> [usuario] [contraseña]');
  process.exit(2);
}
if (usuarioArg && !contrasenaArg) {
  console.error('Si se indica el usuario hay que indicar también la contraseña.');
  process.exit(2);
}
const { usuario, contrasena } = usuarioArg ? { usuario: usuarioArg, contrasena: contrasenaArg } : usuarioAleatorio();
console.error(`Entra con: ${usuario}`);

const browser = await chromium.launch();
try {
  const page = await browser.newPage();
  await page.goto(`${url}/#/login`);
  await page.getByLabel(/Usuario|Usuari/).fill(usuario);
  await page.getByLabel(/Contraseña|Contrasenya|Password/).fill(contrasena);
  await page.getByRole('button', { name: /Entrar|Sign in|Iniciar sesión|Iniciar sessió|Login/ }).click();
  await page.waitForURL(/#\/(?!login)/, { timeout: 30_000 });
  for (const { name, value } of await page.context().cookies()) console.log(`${name}=${value}`);
} finally {
  await browser.close();
}
