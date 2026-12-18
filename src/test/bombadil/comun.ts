// Piezas comunes a las specs de Bombadil por usuario (spec-alumno.ts, spec-administrativo.ts…): login con un usuario fijo, clics en elementos de Axelor, una descripción JSON de la pantalla y acciones genéricas que se ejecutan DENTRO de la página.
// Las acciones personalizadas (`registerCustomAction`) se serializan para ejecutarse en la página: cada una tiene que ser autocontenida (no puede usar otras funciones de este módulo), por eso repiten sus pequeños helpers (`esperarHasta`, `visible`).
// Los datos aleatorios llevan una semilla que elige Bombadil (varias hojas con semillas distintas): así la ejecución se puede reproducir con la traza.
import { always } from "@antithesishq/bombadil";
import { actions, extract, getFingerprint, registerCustomAction } from "@antithesishq/bombadil/browser";

export { noHttpErrorCodes, noUncaughtExceptions, noUnhandledPromiseRejections } from "@antithesishq/bombadil/browser/defaults/properties";
export { inputs, scroll, waitOnce } from "@antithesishq/bombadil/browser/defaults/actions";

// ---------------------------------------------------------------------------------------------------------------------
// Pantalla: lo que cada spec necesita saber para decidir el siguiente paso
// ---------------------------------------------------------------------------------------------------------------------

export type Pantalla = {
    login: boolean;
    // Texto de los diálogos abiertos (vacío si no hay).
    dialogos: string[];
    // Título de las pestañas de Axelor abiertas.
    pestanas: string[];
    // Cabecera del expediente abierto («Entrada», «Verificación»…), o vacío si no hay un expediente en pantalla.
    fase: string;
    // Estado del expediente abierto («Entrada de datos», «Pendiente de verificación»…), o vacío.
    estado: string;
    // Texto de los botones visibles del pie del expediente.
    botonesPie: string[];
    // Está el botón «Crear expediente» del asistente de nuevo trámite.
    asistenteCrear: boolean;
    // Mensajes de error de validación del formulario (campo `errorMessajesField`), vacío si no hay.
    errores: string;
    // Valor de cada campo de formulario visible, por su `data-testid` (`field:nia` → «123»).
    campos: Record<string, string>;
};

export const pantalla = extract((state): Pantalla => {
    const { document, window } = state;
    const visible = (element: Element | null) => {
        if (!element) return false;
        const { width, height } = element.getBoundingClientRect();
        return width > 0 && height > 0;
    };
    const valorDe = (testid: string) => document.querySelector<HTMLInputElement>(`[data-testid='${testid}'] input`)?.value ?? "";
    const campos: Record<string, string> = {};
    for (const campo of Array.from(document.querySelectorAll("[data-testid^='field:']"))) {
        const input = campo.querySelector<HTMLInputElement>("input, textarea");
        if (input && visible(input)) campos[campo.getAttribute("data-testid") ?? ""] = input.value;
    }
    return {
        login: document.querySelector("input[type=password]") !== null,
        dialogos: Array.from(document.querySelectorAll("[role=dialog]")).map((dialogo) => (dialogo.textContent ?? "").trim().slice(0, 200)),
        pestanas: Array.from(document.querySelectorAll("[role=tab]")).map((tab) => (tab.textContent ?? "").trim()),
        fase: valorDe("field:namePhase"),
        estado: valorDe("field:nameState"),
        botonesPie: Array.from(document.querySelectorAll("[data-testid='panel:subsysExpedientes-template-footer-panel'] button")).filter(visible).map((boton) => (boton.textContent ?? "").trim()),
        asistenteCrear: visible(document.querySelector("[data-testid='widget:btnCrear'] button")) || visible(document.querySelector("[data-testid='widget:btnCrear']")),
        errores: (document.querySelector("[data-testid='field:errorMessajesField']")?.textContent ?? "").trim(),
        campos,
    };
});

// ---------------------------------------------------------------------------------------------------------------------
// Login con un usuario fijo
// ---------------------------------------------------------------------------------------------------------------------

// Rellena el formulario de login (React no se entera si solo se cambia `value`: hay que usar el setter nativo y lanzar `input`) y lo envía.
const entrar = registerCustomAction("entrar", async (document, window, usuario: string, contrasena: string) => {
    const password = document.querySelector<HTMLInputElement>("input[type=password]");
    const campoUsuario = password?.form?.querySelector<HTMLInputElement>("input:not([type=password]):not([type=checkbox]):not([type=hidden])");
    if (!password || !campoUsuario) return;
    const poner = (input: HTMLInputElement, valor: string) => {
        Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, "value")?.set?.call(input, valor);
        input.dispatchEvent(new window.Event("input", { bubbles: true }));
    };
    poner(campoUsuario, usuario);
    poner(password, contrasena);
    await new Promise((resolve) => setTimeout(resolve, 200));
    password.form?.querySelector<HTMLButtonElement>("button[type=submit]")?.click();
});

// Si se cierra la sesión (o caduca), vuelve a entrar con ESTE usuario.
export const loginComo = (usuario: string, contrasena: string) => actions(() => [entrar(usuario, contrasena)]).when(() => pantalla.current.login);

// ---------------------------------------------------------------------------------------------------------------------
// Clics de exploración de Axelor y esperas
// ---------------------------------------------------------------------------------------------------------------------

const MAX_CLICKABLES = 60;

const pointerClickables = extract((state) => {
    const { document, window } = state;
    const found: { fingerprint: ReturnType<typeof getFingerprint>; point: { x: number; y: number } }[] = [];
    for (const element of Array.from(document.querySelectorAll("div, span, li, td, tr"))) {
        if (found.length >= MAX_CLICKABLES) break;
        if (window.getComputedStyle(element).cursor !== "pointer") continue;
        if ((element.textContent ?? "").trim() === "Cerrar sesión") continue;
        const { left, top, width, height } = element.getBoundingClientRect();
        if (width < 4 || height < 4) continue;
        const x = left + width / 2;
        const y = top + height / 2;
        if (x < 0 || y < 0 || x > window.innerWidth || y > window.innerHeight) continue;
        found.push({ fingerprint: getFingerprint(element), point: { x, y } });
    }
    return found;
});

// Clics en los DIV/SPAN de Axelor con `cursor: pointer` (sin «Cerrar sesión»). Son la parte de exploración libre: cada spec decide cuándo permitirlos.
export const axelorClicks = actions(() => pointerClickables.current.map((target) => ({ Click: target })));

// Mientras la SPA no ha pintado nada se espera (el `Wait` por defecto es de ~1 s y la app tarda más: «no actions available»).
export const waitWhileEmpty = actions(() => (pointerClickables.current.length === 0 ? ["Wait" as const] : []));

// ---------------------------------------------------------------------------------------------------------------------
// noConsoleErrors propio: además del mensaje, da la pantalla, la última acción y el stack
// ---------------------------------------------------------------------------------------------------------------------

const consoleErrors = extract((state) =>
    state.console
        .filter((entry) => entry.level === "error")
        .map((entry) => ({
            mensaje: entry.args.map((arg) => (typeof arg === "string" ? arg : JSON.stringify(arg))).join(" "),
            stack: (entry.stackTrace ?? []).slice(0, 6).map((frame) => `${frame.name || "(anónima)"} ${frame.url}:${frame.line + 1}:${frame.column + 1}`),
        })),
);

const contexto = extract((state) => ({
    url: state.navigationHistory.current.url,
    titulo: state.navigationHistory.current.title,
    diálogosAbiertos: Array.from(state.document.querySelectorAll("[role=dialog]")).map((dialog) => (dialog.textContent ?? "").trim().slice(0, 100)),
    últimaAcción: JSON.stringify(state.lastAction),
}));

export const noConsoleErrors = always(() => {
    contexto.current;
    return consoleErrors.current.length === 0;
});

// ---------------------------------------------------------------------------------------------------------------------
// Acciones genéricas dentro de la página
// ---------------------------------------------------------------------------------------------------------------------

// Abre «Mis trámites → Nuevo trámite» (o la entrada de menú que se indique), despliega el tipo de trámite y pulsa el trámite, con lo que se abre el último paso del asistente («Crear expediente»).
// Los manejadores de clic están en los hijos (`title`, `gridcell`), no en el contenedor: `click()` sobre el contenedor no hace nada.
export const abrirNuevoTramite = registerCustomAction("abrirNuevoTramite", async (document, window, grupoMenu: string, entradaMenu: string, tipoTramite: string, tramite: string) => {
    const esperar = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));
    const esperarHasta = async (condicion: () => boolean, ms: number) => {
        const fin = Date.now() + ms;
        while (Date.now() < fin) {
            if (condicion()) return true;
            await esperar(100);
        }
        return false;
    };
    const visible = (element: Element | null) => {
        if (!element) return null;
        const { width, height } = element.getBoundingClientRect();
        return width > 0 && height > 0 ? (element as HTMLElement) : null;
    };
    const entrada = () => visible(document.querySelector(`[data-testid='item:${entradaMenu}']`));
    const fila = (nivel: number, texto: string) => Array.from(document.querySelectorAll<HTMLElement>(`[data-testid='panel:tramitesPanel'] [role=row][aria-level='${nivel}']`)).find((candidata) => visible(candidata) && (candidata.textContent ?? "").includes(texto)) ?? null;
    const clic = (elemento: HTMLElement | null) => (elemento?.querySelector<HTMLElement>("[role=gridcell]") ?? elemento)?.click();

    if (!entrada()) visible(document.querySelector(`[data-testid='item:${grupoMenu}'] [data-testid='title']`))?.click();
    if (!(await esperarHasta(() => entrada() !== null, 3000))) return;
    (entrada()?.querySelector<HTMLElement>("[data-testid=title]") ?? entrada())?.click();

    if (!(await esperarHasta(() => fila(1, tipoTramite) !== null, 5000))) return;
    clic(fila(1, tipoTramite));
    if (!(await esperarHasta(() => fila(2, tramite) !== null, 3000))) return;
    clic(fila(2, tramite));
    await esperarHasta(() => document.querySelector("[data-testid='widget:btnCrear']") !== null, 3000);
});

// Pulsa el botón visible con ese texto exacto (dentro del elemento con ese `data-testid`, o en todo el documento si `ambito` es ""); si hay un diálogo abierto, solo busca en él.
export const pulsarBoton = registerCustomAction("pulsarBoton", async (document, window, texto: string, ambito: string) => {
    const visible = (element: Element) => {
        const { width, height } = element.getBoundingClientRect();
        return width > 0 && height > 0;
    };
    const dialogo = Array.from(document.querySelectorAll("[role=dialog]")).find(visible);
    const raiz: ParentNode = dialogo ?? (ambito ? document.querySelector(`[data-testid='${ambito}']`) ?? document : document);
    const boton = Array.from(raiz.querySelectorAll<HTMLButtonElement>("button")).find((candidato) => visible(candidato) && (candidato.textContent ?? "").trim() === texto);
    boton?.click();
    await new Promise((resolve) => setTimeout(resolve, 500));
});

// Escribe `valor` en el campo de texto con ese `data-testid` (`field:nia`): foco, setter nativo (React ignora un `value =` a secas), evento `input` y salida del campo para que Axelor lo registre.
export const rellenarTexto = registerCustomAction("rellenarTexto", async (document, window, campo: string, valor: string) => {
    const input = document.querySelector<HTMLInputElement>(`[data-testid='${campo}'] input, [data-testid='${campo}'] textarea`);
    if (!input) return;
    input.focus();
    const prototipo = input instanceof window.HTMLTextAreaElement ? window.HTMLTextAreaElement.prototype : window.HTMLInputElement.prototype;
    Object.getOwnPropertyDescriptor(prototipo, "value")?.set?.call(input, valor);
    input.dispatchEvent(new window.Event("input", { bubbles: true }));
    await new Promise((resolve) => setTimeout(resolve, 150));
    input.blur();
    await new Promise((resolve) => setTimeout(resolve, 300));
});

// Abre el desplegable (many-to-one o selección) del campo y elige la opción número `semilla` (módulo las que haya, ignorando la primera si es una opción vacía).
export const elegirOpcion = registerCustomAction("elegirOpcion", async (document, window, campo: string, semilla: number) => {
    const esperar = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));
    const input = document.querySelector<HTMLInputElement>(`[data-testid='${campo}'] [data-testid=input]`) ?? document.querySelector<HTMLInputElement>(`[data-testid='${campo}'] input`);
    if (!input) return;
    input.click();
    input.focus();
    const fin = Date.now() + 3000;
    let opciones: HTMLElement[] = [];
    while (Date.now() < fin) {
        opciones = Array.from(document.querySelectorAll<HTMLElement>("[role=option]")).filter((opcion) => (opcion.textContent ?? "").trim() !== "");
        if (opciones.length > 0) break;
        await esperar(100);
    }
    opciones[semilla % opciones.length]?.click();
    await esperar(500);
});

// Abre una entrada de menú de primer nivel de grupo (`grupoMenu` → `entradaMenu`, sus `data-testid` sin el prefijo `item:`), desplegando el grupo si hace falta.
export const abrirEntradaMenu = registerCustomAction("abrirEntradaMenu", async (document, window, grupoMenu: string, entradaMenu: string) => {
    const esperar = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));
    const visible = (element: Element | null) => {
        if (!element) return null;
        const { width, height } = element.getBoundingClientRect();
        return width > 0 && height > 0 ? (element as HTMLElement) : null;
    };
    const entrada = () => visible(document.querySelector(`[data-testid='item:${entradaMenu}']`));
    if (!entrada()) visible(document.querySelector(`[data-testid='item:${grupoMenu}'] [data-testid='title']`))?.click();
    const fin = Date.now() + 3000;
    while (Date.now() < fin && !entrada()) await esperar(100);
    (entrada()?.querySelector<HTMLElement>("[data-testid=title]") ?? entrada())?.click();
    await esperar(1000);
});

// Marca la opción `opcion` (la de `data-testid='option-<opcion>'`, p. ej. `CORRECTO`) del campo de selección con radios `campo` (`field:resultadoVerificacion`).
export const elegirRadio = registerCustomAction("elegirRadio", async (document, window, campo: string, opcion: string) => {
    const radio = document.querySelector<HTMLElement>(`[data-testid='${campo}'] [data-testid='option-${opcion}']`);
    (radio?.querySelector<HTMLElement>("span:last-child") ?? radio)?.click();
    await new Promise((resolve) => setTimeout(resolve, 500));
});

// Campos de selección con radios visibles: para cada `field:*`, la opción marcada (`CORRECTO`) o vacío si no hay ninguna.
export const radios = extract((state) => {
    const resultado: Record<string, string> = {};
    for (const campo of Array.from(state.document.querySelectorAll("[data-testid^='field:']"))) {
        const marcada = campo.querySelector("[role=radio]");
        if (!marcada) continue;
        const { width, height } = marcada.getBoundingClientRect();
        if (width === 0 || height === 0) continue;
        const elegida = campo.querySelector("[role=radio][aria-checked='true']");
        resultado[campo.getAttribute("data-testid") ?? ""] = (elegida?.getAttribute("data-testid") ?? "").replace("option-", "");
    }
    return resultado;
});

// Bandeja (grid) en pantalla: si se ve su cabecera y las filas visibles con su id, número de expediente, tipo, estado y perfil.
export type FilaBandeja = { id: string; numero: string; tipo: string; estado: string; perfil: string };

export const bandeja = extract((state): { cabecera: boolean; filas: FilaBandeja[] } => {
    const visible = (element: Element | null) => {
        if (!element) return false;
        const { width, height } = element.getBoundingClientRect();
        return width > 0 && height > 0;
    };
    const texto = (fila: Element, columna: string) => (fila.querySelector(`[data-testid='column:${columna}']`)?.textContent ?? "").trim();
    const cabecera = Array.from(state.document.querySelectorAll("[data-testid='column:numeroExpediente']")).some(visible);
    const filas = Array.from(state.document.querySelectorAll("[data-testid^='row:']"))
        .filter(visible)
        .map((fila) => ({ id: (fila.getAttribute("data-testid") ?? "").replace("row:", ""), numero: texto(fila, "numeroExpediente"), tipo: texto(fila, "tipoExpediente.name"), estado: texto(fila, "nameState"), perfil: texto(fila, "perfilEstado") }));
    return { cabecera, filas };
});

// Abre (clic en su primera celda) la fila de la bandeja con ese id de registro.
export const abrirFilaBandeja = registerCustomAction("abrirFilaBandeja", async (document, window, id: string) => {
    const fila = document.querySelector<HTMLElement>(`[data-testid='row:${id}']`);
    (fila?.querySelector<HTMLElement>("[role=gridcell]") ?? fila)?.click();
    await new Promise((resolve) => setTimeout(resolve, 1500));
});

// Pulsa el primer elemento visible con ese `data-testid` (o su primer `button` interior): dentro del diálogo abierto si lo hay, o en todo el documento.
export const pulsarTestid = registerCustomAction("pulsarTestid", async (document, window, testid: string) => {
    const visible = (element: Element) => {
        const { width, height } = element.getBoundingClientRect();
        return width > 0 && height > 0;
    };
    const dialogo = Array.from(document.querySelectorAll("[role=dialog]")).find(visible);
    const raiz: ParentNode = dialogo ?? document;
    const elemento = Array.from(raiz.querySelectorAll<HTMLElement>(`[data-testid='${testid}']`)).find(visible);
    (elemento?.querySelector<HTMLElement>("button") ?? elemento)?.click();
    await new Promise((resolve) => setTimeout(resolve, 800));
});

// Pulsa la primera celda visible de la primera fila del grid (o campo grid) con ese `data-testid` (`field:documentosFirma`), lo que abre el registro (p. ej. el visor de un documento).
export const abrirPrimeraFila = registerCustomAction("abrirPrimeraFila", async (document, window, ambito: string) => {
    const visible = (element: Element) => {
        const { width, height } = element.getBoundingClientRect();
        return width > 0 && height > 0;
    };
    const celda = Array.from(document.querySelectorAll<HTMLElement>(`[data-testid='${ambito}'] [data-testid^='row:'] [role=gridcell]`)).find(visible);
    celda?.click();
    await new Promise((resolve) => setTimeout(resolve, 1500));
});
