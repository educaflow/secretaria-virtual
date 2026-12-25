import { test, expect, Page } from '@playwright/test';
import { ensureLoggedOut, login, logout } from '../../../../../_support/auth';

// T-021 — Una enfermedad común de un solo día se justifica sin adjuntar justificante
// CREADOR | [*] --GUARDAR_DATOS--> ENTRADA/PENDIENTE_PRESENTACION  |  tipo: happy

const TRAMITE = 'Justificación de falta del profesorado';
const TIPO_TRAMITE = 'Trámites para el profesor';

const PROFESOR = { login: 'director@mislata.es', password: 'demo1234' };

// El footer del expediente (un botón por evento disponible) lo pinta la plantilla común
// del tramitador; es el sitio donde se dispara la transición y donde se comprueba qué
// eventos ofrece el estado.
const FOOTER = 'panel:subsysExpedientes-template-footer-panel';

/** Despliega los grupos del menú principal (de raíz a hoja) que haga falta y abre la entrada. */
async function abrirMenu(page: Page, entrada: string, ...grupos: string[]): Promise<void> {
  const item = page.getByTestId(`item:${entrada}`);
  // Cada grupo se pliega al pulsarlo: solo se despliega si la entrada no se ve ya.
  for (const grupo of grupos) {
    if (await item.isVisible()) {
      break;
    }
    await page.getByTestId(`item:${grupo}`).getByTestId('title').first().click();
  }
  await item.click();
}

/**
 * Abre la lista `entrada` del menú (desplegando sus `grupos`), la filtra por la columna
 * «Num. Exped.» y devuelve la fila del expediente cuyo número se pasa. Nunca «la primera
 * fila»: en una BD compartida que no se resetea, al segundo run hay varios expedientes del
 * mismo trámite y en el mismo estado.
 */
async function filtrarEnBandeja(page: Page, numero: string, entrada: string, ...grupos: string[]) {
  await abrirMenu(page, entrada, ...grupos);
  const filtro = page.getByTestId('column:numeroExpediente').getByPlaceholder('Buscar...');
  await filtro.fill(numero);
  await filtro.press('Enter');
  // El último rowgroup es el de los datos; el primero lleva la cabecera y la fila de filtros
  // (que también contiene el número tecleado y haría ambigua la búsqueda por rol).
  return page.getByRole('rowgroup').last().getByRole('row', { name: new RegExp(numero) });
}

/**
 * Abre desde «Mis trámites» el expediente cuyo número se pasa, esté en la lista que esté:
 * lo usa el teardown, que no sabe en qué estado dejó el expediente el fallo de una aserción.
 */
async function abrirDesdeMisTramites(page: Page, numero: string): Promise<void> {
  const listas = ['misTramites-pendientesDeMi-menuitem', 'misTramites-enTramitacion-menuitem', 'misTramites-finalizados-menuitem'];
  for (const lista of listas) {
    const fila = await filtrarEnBandeja(page, numero, lista, 'misTramites-menuitem');
    const encontrado = await expect(fila).toHaveCount(1, { timeout: 5000 }).then(() => true, () => false);
    if (encontrado) {
      await fila.click();
      await expect(page.getByRole('tab', { name: new RegExp(numero) })).toBeVisible();
      return;
    }
  }
  throw new Error(`El expediente ${numero} no está en ninguna lista de «Mis trámites»`);
}

/**
 * Crea un expediente del trámite desde «Mis trámites» → «Nuevo trámite» (no hay botón
 * «Nuevo» de un grid: el alta la dispara el evento inicial del tipo de expediente) y
 * devuelve el NÚMERO que le ha asignado el servidor, que es lo único que identifica a lo
 * creado en una BD compartida que no se resetea.
 */
async function crearExpediente(page: Page): Promise<string> {
  await abrirMenu(page, 'misTramites-nuevoTramite-menuitem', 'misTramites-menuitem');

  // Árbol de trámites: los tipos de trámite (nivel 1) nacen plegados y sus trámites
  // (nivel 2) no existen en el DOM hasta desplegarlos.
  const arbol = page.getByTestId('panel:tramitesPanel');
  await arbol.locator('[role="row"][aria-level="1"]').filter({ hasText: TIPO_TRAMITE }).click();
  await arbol.locator('[role="row"][aria-level="2"]').filter({ hasText: TRAMITE }).click();

  await page.getByRole('button', { name: 'Crear expediente' }).click();

  // La aplicación abre el expediente en una pestaña titulada
  // «<número>/<año>-<códigoCentro>-<tipo de expediente>» (p. ej. «00136/2026-46019660-…»);
  // el número del expediente son los dos primeros trozos separados por «-».
  const pestana = page.getByRole('tab').last();
  await expect(pestana).toContainText(new RegExp(`\\d{4,}/\\d{4}-\\d+-${TRAMITE}`));
  const numero = (await pestana.textContent())!.split('-').slice(0, 2).join('-').trim();
  expect(numero).toMatch(/^\d{4,}\/\d{4}-\d+$/);
  return numero;
}


/**
 * Fechas de la falta, relativas a hoy. El trámite solo admite faltas de los últimos 7 días, así
 * que una fecha fija caduca y el test empieza a fallar solo por el calendario. Se usa la de hace
 * 3 días, el equivalente al 10/09/2026 que describe el `.desc.md`.
 */
function diasAntes(dias: number): string {
  const fecha = new Date();
  fecha.setDate(fecha.getDate() - dias);
  const dd = String(fecha.getDate()).padStart(2, '0');
  const mm = String(fecha.getMonth() + 1).padStart(2, '0');
  return `${dd}/${mm}/${fecha.getFullYear()}`;
}
const FECHA_INICIO = diasAntes(3);

test.describe('Justificación de falta del profesorado — ENTRADA', () => {
  test('Una enfermedad común de un solo día se justifica sin adjuntar justificante', async ({ page }) => {
    let numero = '';
    try {
      // CREADOR (director@mislata.es)
      // Given: el profesor `director@mislata.es` (contraseña `demo1234`) ha iniciado sesión,
      // abre la lista de trámites disponibles, elige «Justificación de falta del profesorado»
      // y crea un expediente nuevo;
      await ensureLoggedOut(page);
      await login(page, PROFESOR.login, PROFESOR.password);
      numero = await crearExpediente(page);

      // … el sistema lo abre en la fase ENTRADA, estado ENTRADA_DATOS,
      await expect(page.getByLabel('Fase')).toHaveValue('Entrada');
      await expect(page.getByLabel('Estado', { exact: true })).toHaveValue('Entrada de datos');

      // … con el panel «Datos del profesor interesado» ya relleno con sus apellidos, su
      // nombre y su DNI,
      const panelProfesor = page.getByRole('region', { name: 'Datos del profesor interesado' });
      await expect(panelProfesor.getByLabel('Apellidos')).toHaveValue('CIPFP Mislata');
      await expect(panelProfesor.getByLabel('Nombre')).toHaveValue('Director');
      await expect(panelProfesor.getByLabel('DNI')).toHaveValue('98803877V');

      // … y con el panel «Datos de la falta» sin ningún dato del periodo precargado.
      const panelFalta = page.getByRole('region', { name: 'Datos de la falta' });
      await expect(panelFalta.getByRole('radio', { checked: true })).toHaveCount(0);
      await expect(panelFalta.getByRole('textbox', { name: 'Fecha de Inicio' })).toHaveValue('');

      // When: elige el tipo de jornada faltada «Un día completo», …
      await panelFalta.getByRole('radio', { name: 'Un día completo', exact: true }).click();

      // And: antes de pulsar «Siguiente», el panel «Datos de la falta» muestra el campo
      // titulado «Fecha» y **no** muestra «Fecha de fin», ni «Hora de inicio», ni «Hora de fin».
      await expect(panelFalta.getByRole('textbox', { name: 'Fecha', exact: true })).toBeVisible();
      await expect(panelFalta.getByRole('textbox', { name: 'Fecha de fin' })).toHaveCount(0);
      await expect(panelFalta.getByRole('textbox', { name: 'Hora de inicio' })).toHaveCount(0);
      await expect(panelFalta.getByRole('textbox', { name: 'Hora de fin' })).toHaveCount(0);

      // When (cont.): … rellena «Fecha» con la del periodo y «Motivo falta» con «Enfermedad
      // común», y **no** adjunta ningún justificante (para una baja de un solo día por enfermedad
      // común no hace falta), …
      await panelFalta.getByRole('textbox', { name: 'Fecha', exact: true }).fill(FECHA_INICIO);
      await panelFalta.getByRole('radio', { name: 'Enfermedad común' }).click();
      await expect(page.getByTestId('field:justificante').getByRole('button', { name: /\.(pdf|png|jpe?g|gif)$/i })).toHaveCount(0);

      // … y pulsa «Siguiente» (evento GUARDAR_DATOS, botón del footer).
      await page.getByTestId(FOOTER).getByRole('button', { name: 'Siguiente' }).click();

      // Then: el sistema no pide el justificante y el expediente queda en la fase ENTRADA, estado
      // PENDIENTE_PRESENTACION; la cabecera muestra «Entrada» y «Pendiente de presentación».
      await expect(page.getByLabel('Fase')).toHaveValue('Entrada');
      await expect(page.getByLabel('Estado', { exact: true })).toHaveValue('Pendiente de presentación');

      // And: la nueva pantalla muestra la solicitud generada en PDF (sin justificante detrás) …
      const pdfSolicitud = page.getByTestId('panel:ver-pdfSolicitud').locator('iframe');
      await expect(pdfSolicitud).toBeVisible();
      await expect(pdfSolicitud).toHaveAttribute('src', /MetaFile\/\d+\/content\/download/);
      // … y ofrece los botones «Atrás» y el de firmar y presentar.
      const footerCreador = page.getByTestId(FOOTER);
      await expect(footerCreador.getByRole('button', { name: 'Atrás' })).toBeVisible();
      await expect(footerCreador.getByRole('button', { name: 'Firmar y presentar la solicitud', exact: true })).toBeVisible();
    } finally {
      // Teardown (§5.2): PENDIENTE_PRESENTACION no ofrece DELETE, pero sí BACK, que devuelve
      // el expediente a ENTRADA_DATOS, donde «Borrar el expediente» sí está. El borrado exige
      // SESIÓN ABIERTA, y si el test falló a medias puede no haberla: por eso se reautentica
      // como el profesor y el `logout` va DESPUÉS. DELETE recarga la aplicación entera (refresh-app).
      // El `.catch(() => {})` es intencional: el teardown no debe enmascarar el fallo de una aserción.
      if (numero) {
        await (async () => {
          await ensureLoggedOut(page);
          await login(page, PROFESOR.login, PROFESOR.password);
          await abrirDesdeMisTramites(page, numero);
          await page.getByTestId(FOOTER).getByRole('button', { name: 'Atrás' }).click();
          await page.getByTestId(FOOTER).getByRole('button', { name: 'Borrar el expediente' }).click();
          await page.getByRole('dialog').getByRole('button', { name: 'Aceptar' }).click();
          // Se comprueba por el NÚMERO del expediente que este test creó, nunca por «el primero».
          await expect(page.getByRole('tab', { name: new RegExp(numero) })).toHaveCount(0);
        })().catch(() => {});
      }
      await logout(page).catch(() => {});
    }
  });
});
