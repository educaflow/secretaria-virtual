import { test, expect, APIRequestContext, Page, Route } from '@playwright/test';
import { ensureLoggedOut, login, logout } from '../../_support/auth';

// T-024 — Petición manipulada con un trámite que el usuario no puede iniciar en su centro
// origen: ESC-023  |  verifica: V-AsistenteNuevoExpediente-004, U-nuevo-expediente-015
// fuente: .sdd/drafts/2026-09-21_17-51_ventanilla-nuevo-expediente/test-e2e-desc/t-024-peticion-manipulada-con-un-tramite-que-el-usuario-no-puede-iniciar-en-su-centro.desc.md

/**
 * IDEMPOTENCIA (§4 del contrato de generación) — este test es de SOLO LECTURA: manipula
 * la petición de red para que "Crear expediente" pida un trámite que el listado no le
 * ofrece al alumno y comprueba que el servidor la rechaza SIN crear ningún expediente. No
 * hay ningún registro que crear (esa es justo la aserción: que no se cree ninguno), así
 * que no hace falta ni sufijo `Date.now()` ni borrado en el `finally`. Tampoco hace falta
 * pre-limpieza defensiva: un run anterior que abortara no puede haber dejado un expediente
 * a medio crear, porque el servidor rechaza la petición manipulada antes de persistir nada.
 */

// Credenciales del usuario de la precondición (tabla «Usuarios de acceso» del .desc.md).
const USUARIO = 'alumno1@mislata.es';
const CONTRASENA = 'demo1234';

// Datos del estado inicial de la BD que el test da por sentados.
const CENTRO = 'CIPFP Mislata';
const TRAMITE = 'Anulación de matrícula en ciclo formativo';

// El trámite que el listado NO le ofrece al alumno (es del tipo «Trámites para el
// profesor») y que la petición manipulada intenta pedir. Su `id` lo asigna la BD al cargar
// los datos iniciales y cambia al añadir trámites: MUST NOT escribirse aquí, se busca por
// este código en cada ejecución (`buscarTramiteAjeno`).
const CODIGO_TRAMITE_AJENO = 'JustificacionFaltaProfesorado';
const NOMBRE_TRAMITE_AJENO = 'Justificación de falta del profesorado';

// Quien sí puede leer ese trámite. El alumno no tiene permiso para verlo, así que su `id`
// no se puede averiguar con la sesión del navegador.
const PROFESOR = 'profesor1@mislata.es';

interface TramiteEnPeticion {
  id: number;
  version: number;
  code: string;
  name: string;
}

// Fragmento de la acción que dispara "Crear expediente"
// (`sysVentanilla.ElegirFormaPresentacion@AsistenteNuevoExpediente-btnCrear-action`, a
// veces con un sufijo `[2]` cuando Axelor encadena una segunda invocación del mismo
// botón): basta con esta subcadena para identificar la petición a manipular sin
// depender de si lleva sufijo.
const ACCION_CREAR = 'AsistenteNuevoExpediente-btnCrear-action';

// Título y mensajes del diálogo de error que debe mostrar el servidor al rechazar la
// petición manipulada.
const TITULO_ERROR = 'No es posible crear el expediente';
const MENSAJE_TRAMITE_NO_PERMITIDO = 'No puede crear expedientes de este trámite en el centro indicado';
const MENSAJE_FORMA_PRESENTACION_AJENA =
  'No puede presentar el expediente de esa forma en el centro indicado';

/**
 * Abre el asistente desde el menú «Mis trámites» → «Nuevo trámite». El grupo se pliega
 * y despliega al pulsarlo, así que solo se despliega si la entrada no se ve: pulsarlo a
 * ciegas lo cerraría cuando ya venía abierto.
 */
async function abrirNuevoExpediente(page: Page): Promise<void> {
  const entrada = page.getByTestId('item:misTramites-nuevoTramite-menuitem');
  if (!(await entrada.isVisible())) {
    await page.getByTestId('item:misTramites-menuitem').getByTestId('title').first().click();
  }
  await entrada.click();
}

/** Filas de datos del árbol de trámites (excluye cabecera y filas de agrupación). */
function filasDeTramites(page: Page) {
  return page.getByTestId('panel:tramitesPanel').locator('[role="row"][aria-level="2"]');
}

/** La fila del trámite que se llama exactamente `nombre`. */
function filaDelTramite(page: Page, nombre: string) {
  return filasDeTramites(page).filter({ has: page.getByText(nombre, { exact: true }) });
}

/** Filas de agrupación por tipo de trámite del árbol de trámites. */
function gruposDeTipoTramite(page: Page) {
  return page.getByTestId('panel:tramitesPanel').locator('[role="row"][aria-level="1"]');
}

/** Despliega todos los grupos de tipo de trámite del árbol (nace con los grupos plegados). */
async function desplegarGruposDeTramites(page: Page): Promise<void> {
  const grupos = gruposDeTipoTramite(page);
  await grupos.first().waitFor();
  const total = await grupos.count();
  for (let i = 0; i < total; i++) {
    const grupo = grupos.nth(i);
    if ((await grupo.getAttribute('aria-expanded')) !== 'true') {
      await grupo.click();
    }
  }
}

/**
 * Lee del servidor el trámite ajeno con la sesión de un profesor. `request` tiene sus
 * propias cookies: no toca la sesión del alumno que lleva el navegador.
 */
async function buscarTramiteAjeno(request: APIRequestContext): Promise<TramiteEnPeticion> {
  const acceso = await request.post('/callback', { data: { username: PROFESOR, password: CONTRASENA } });
  expect(acceso.ok(), `${PROFESOR} tiene que poder iniciar sesión`).toBe(true);
  const { cookies } = await request.storageState();
  const csrf = cookies.find((cookie) => cookie.name === 'CSRF-TOKEN')?.value ?? '';

  const respuesta = await request.post('/ws/rest/com.educaflow.subsystem.expedientes.db.Tramite/search', {
    headers: { 'X-CSRF-Token': csrf },
    data: {
      offset: 0,
      limit: 2,
      fields: ['code', 'name'],
      data: { operator: 'and', criteria: [{ fieldName: 'code', operator: '=', value: CODIGO_TRAMITE_AJENO }] },
    },
  });
  const { data } = (await respuesta.json()) as { data?: TramiteEnPeticion[] };
  expect(data, `el trámite ${CODIGO_TRAMITE_AJENO} tiene que existir en la BD`).toHaveLength(1);
  const { id, version, code, name } = data![0];
  expect(name).toBe(NOMBRE_TRAMITE_AJENO);
  return { id, version, code, name };
}

/**
 * Intercepta la petición que dispara "Crear expediente" (`POST /ws/action`) y sustituye,
 * en el `context` que viaja en el cuerpo, el `tramite` que fijó la pantalla por uno que el
 * listado NO le ofrece al alumno — dejando el resto de la petición tal cual la construyó
 * el cliente (centro, presentado por el propio alumno, para él mismo). Es la manipulación
 * que describe el paso 3 del `.desc.md`: "la petición manipulada para que el trámite
 * enviado sea Justificación de falta del profesorado, que el listado no le ofrece,
 * dejando el resto como lo fijó la pantalla". Las demás peticiones a `/ws/action` (login,
 * menús, otras acciones del asistente) siguen intactas.
 */
async function manipularTramiteEnPeticionDeCrear(page: Page, tramiteAjeno: TramiteEnPeticion): Promise<void> {
  await page.route('**/ws/action', async (route: Route) => {
    const request = route.request();
    const body = request.postDataJSON() as
      | { data?: { context?: Record<string, unknown> } }
      | undefined;
    const context = body?.data?.context;
    if (context && typeof context['tramite'] === 'object' && String(body?.['action'] ?? '').includes(ACCION_CREAR)) {
      context['tramite'] = tramiteAjeno;
      await route.continue({ postData: JSON.stringify(body) });
    } else {
      await route.continue();
    }
  });
}

test.describe('Ventanilla — Nuevo expediente', () => {
  test('Petición manipulada con un trámite que el usuario no puede iniciar en su centro', async ({ page, request }) => {
    const tramiteAjeno = await buscarTramiteAjeno(request);

    await ensureLoggedOut(page);

    // Paso 1: Dado que el alumno `alumno1@mislata.es` ha iniciado sesión con la
    // contraseña `demo1234`.
    await login(page, USUARIO, CONTRASENA);

    try {
      // Paso 2: Y ha llegado a "Nuevo expediente" para el trámite "Anulación de
      // matrícula en ciclo formativo" en el centro "CIPFP Mislata" (menú "Mis trámites" →
      // "Nuevo trámite" → fila del trámite).
      await abrirNuevoExpediente(page);
      await desplegarGruposDeTramites(page);
      await filaDelTramite(page, TRAMITE).click();

      const pantallaContexto = page.getByRole('tab', { name: 'Nuevo expediente', exact: true });
      await expect(pantallaContexto).toBeVisible();
      const campoTramite = page.getByTestId('field:nombreTramite').getByRole('textbox');
      await expect(campoTramite).toHaveValue(TRAMITE);
      const campoCentro = page.getByTestId('field:centro').getByRole('textbox');
      await expect(campoCentro).toHaveValue(CENTRO);

      // Paso 3: Cuando pulsa "Crear expediente" con la petición manipulada para que el
      // trámite enviado sea "Justificación de falta del profesorado", que el listado no
      // le ofrece, dejando el resto como lo fijó la pantalla: el centro "CIPFP Mislata",
      // presentado por el propio alumno y para él mismo.
      await manipularTramiteEnPeticionDeCrear(page, tramiteAjeno);
      await page.getByRole('button', { name: 'Crear expediente' }).click();

      // Resultado esperado: bajo el título "No es posible crear el expediente" muestra
      // ÚNICAMENTE el mensaje "No puede crear expedientes de este trámite en el centro
      // indicado"; no muestra además "No puede presentar el expediente de esa forma en
      // el centro indicado".
      const aviso = page.getByRole('dialog');
      await expect(aviso).toBeVisible();
      await expect(aviso).toContainText(TITULO_ERROR);
      await expect(aviso).toContainText(MENSAJE_TRAMITE_NO_PERMITIDO);
      await expect(aviso).not.toContainText(MENSAJE_FORMA_PRESENTACION_AJENA);

      // El aviso es modal: la comprobación de que la pantalla "Nuevo expediente" sigue
      // abierta (y que no se ha creado ningún expediente) solo es observable tras
      // aceptarlo, que es además la única salida que el diálogo ofrece al usuario.
      await aviso.getByRole('button', { name: 'Aceptar' }).click();
      await expect(aviso).toHaveCount(0);

      // Resultado esperado: el sistema no crea ningún expediente. La pantalla "Nuevo
      // expediente" sigue abierta y sigue mostrando el trámite que el alumno eligió,
      // "Anulación de matrícula en ciclo formativo", y el centro "CIPFP Mislata"; no se
      // abre ningún expediente (su pestaña llevaría el patrón "<nº>/<año>-<trámite>",
      // nunca el título fijo "Nuevo expediente").
      await expect(pantallaContexto).toBeVisible();
      await expect(campoTramite).toHaveValue(TRAMITE);
      await expect(campoCentro).toHaveValue(CENTRO);
      await expect(page.getByRole('tab', { name: new RegExp(`^\\d+/\\d{4}-${TRAMITE}`) })).toHaveCount(0);
      await expect(page.getByRole('button', { name: 'Crear expediente' })).toBeVisible();
    } finally {
      // Teardown: si una aserción falló con el aviso todavía en pantalla, aceptarlo para
      // no dejar el modal abierto al siguiente run. Si ya se aceptó (camino verde) el
      // botón no existe: el `.catch` es intencional, no un error tapado.
      await page
        .getByRole('dialog')
        .getByRole('button', { name: 'Aceptar' })
        .click({ timeout: 5000 })
        .catch(() => {});
      await page.unroute('**/ws/action');

      await logout(page);
    }
  });
});
