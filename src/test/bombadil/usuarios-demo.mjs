// Usuarios de data-demo/input/usuarios-demo.xml con los que se puede entrar en la exploración; lo usan spec.ts (Bombadil) y login-cookies.mjs (Node), que solo difieren en cómo leen el XML.
// Se descartan admin y los usuarios que sus tests prohíben usar fuera de ellos (sincertificado*, autofirma).
const EXCLUIDOS = /^(admin|sincertificado\d*|autofirma)(@|$)/;

/** @param {string} xml contenido de usuarios-demo.xml  @returns {{ usuario: string, contrasena: string }[]} */
export function parsearUsuarios(xml) {
  const usuarios = [];
  for (const [, atributos] of xml.replace(/<!--[\s\S]*?-->/g, '').matchAll(/<usuario\s([^>]*?)\/?>/g)) {
    const email = atributos.match(/\bemail="([^"]*)"/)?.[1];
    const contrasena = atributos.match(/\bpassword="([^"]*)"/)?.[1];
    if (email && contrasena && !EXCLUIDOS.test(email)) usuarios.push({ usuario: email, contrasena });
  }
  return usuarios;
}
