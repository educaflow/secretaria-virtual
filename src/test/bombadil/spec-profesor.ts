// Especificación de Bombadil del PROFESOR (profesor1@mislata.es) para `ROLES=profesor VUELTAS=1 MINUTOS=1 just test-online-long-running`.
// Objetivo: crear un expediente de «Justificación de falta del profesorado» y presentarlo (ENTRADA/ENTRADA_DATOS → ENTRADA/PENDIENTE_PRESENTACION → VERIFICACION/PENDIENTE_VERIFICACION).
// Las acciones están dirigidas por el estado de la pantalla (`pantalla` y `radios` de comun.ts): cada una solo se ofrece cuando tiene sentido en ese estado, pero el tipo de jornada, la fecha, las horas y el orden en que se rellenan los campos son aleatorios.
// No se adjunta justificante (sería subir un fichero): solo se usa el motivo «Enfermedad común» con una falta de un solo día (un día completo o unas horas), que es el caso en que el trámite no lo exige.
import { eventually } from "@antithesishq/bombadil";
import { actions } from "@antithesishq/bombadil/browser";
import { abrirNuevoTramite, elegirRadio, pantalla, pulsarBoton, radios, rellenarTexto, loginComo } from "./comun.ts";

export { noConsoleErrors, noHttpErrorCodes, noUncaughtExceptions, noUnhandledPromiseRejections, waitOnce, waitWhileEmpty } from "./comun.ts";

const USUARIO = "profesor1@mislata.es";
const CONTRASENA = "demo1234";

const GRUPO_MENU = "misTramites-menuitem";
const ENTRADA_MENU = "misTramites-nuevoTramite-menuitem";
const TIPO_TRAMITE = "Trámites para el profesor";
const TRAMITE = "Justificación de falta del profesorado";
const PIE = "panel:subsysExpedientes-template-footer-panel";

const ESTADO_ENTRADA = "Entrada de datos";
const ESTADO_PRESENTACION = "Pendiente de presentación";
const ESTADO_OBJETIVO = "Pendiente de verificación";

const CAMPO_TIPO = "field:tipoJornadaFalta";
const CAMPO_MOTIVO = "field:motivoFalta";
const TIPOS = ["UN_DIA_COMPLETO", "UNAS_HORAS_UN_DIA"];
const MOTIVO_SIN_JUSTIFICANTE = "ENFERMEDAD_COMUN";
// Otros motivos para explorar: piden justificante, así que «Siguiente» da un error y la spec vuelve a «Enfermedad común».
const MOTIVOS_EXPLORACION = ["TRASLADO_DOMICILIO", "OTROS"];

const SEMILLAS = [1, 2, 3, 5, 8, 13, 21, 34];

// Generador pseudoaleatorio con semilla: el valor depende solo de la semilla que elige Bombadil, así la traza es reproducible.
const azar = (semilla: number, campo: string) => {
    let h = 2166136261;
    for (const c of `${campo}${semilla}`) h = Math.imul(h ^ c.charCodeAt(0), 16777619);
    return (h >>> 0) % 1_000_000_007;
};

const dosCifras = (numero: number) => String(numero).padStart(2, "0");

// El trámite solo admite faltas de los últimos 7 días y no futuras: se usa entre hace 1 y hace 6 días (así tampoco depende de la zona horaria).
const fecha = (semilla: number) => {
    const dia = new Date(Date.now() - (1 + (azar(semilla, "fecha") % 6)) * 86_400_000);
    return `${dosCifras(dia.getDate())}/${dosCifras(dia.getMonth() + 1)}/${dia.getFullYear()}`;
};
const horaInicio = (semilla: number) => 8 + (azar(semilla, "hora") % 6);
const horaTexto = (hora: number) => `${dosCifras(hora)}:${dosCifras((azar(hora, "min") % 4) * 15)}`;

const valores: Record<string, (semilla: number) => string> = {
    "field:fechaInicio": fecha,
    "field:horaInicio": (s) => horaTexto(horaInicio(s)),
    "field:horaFin": (s) => horaTexto(horaInicio(s) + 2 + (azar(s, "duracion") % 3)),
};

// Al llegar al objetivo la pantalla vuelve a otro sitio (sin expediente abierto): se recuerda que ya se presentó uno para no crear más. Se actualiza al evaluar las condiciones de las acciones, que se evalúan en cada paso.
let objetivoLogrado = false;
const sinObjetivo = () => {
    if (pantalla.current.estado === ESTADO_OBJETIVO) objetivoLogrado = true;
    return !objetivoLogrado;
};

const enEntradaDeDatos = () => pantalla.current.estado === ESTADO_ENTRADA && pantalla.current.dialogos.length === 0;
const vacio = (campo: string) => campo in pantalla.current.campos && pantalla.current.campos[campo].trim() === "";

export const iniciarSesion = loginComo(USUARIO, CONTRASENA);

// Sin expediente en pantalla ni asistente abierto: «Mis trámites → Nuevo trámite → Trámites para el profesor → Justificación de falta del profesorado».
export const elegirTramite = actions(() => [abrirNuevoTramite(GRUPO_MENU, ENTRADA_MENU, TIPO_TRAMITE, TRAMITE)]).when(() => sinObjetivo() && !pantalla.current.login && pantalla.current.estado === "" && !pantalla.current.asistenteCrear && pantalla.current.dialogos.length === 0);

export const crearElExpediente = actions(() => [pulsarBoton("Crear expediente", "")]).when(() => !pantalla.current.login && pantalla.current.asistenteCrear && pantalla.current.estado === "");

// ENTRADA_DATOS: primero el tipo de jornada (los demás campos dependen de él); después, en el orden que salga, la fecha, las horas (si el tipo las pide) y el motivo; con todo relleno, pulsa «Siguiente».
export const rellenarEntrada = actions(() => {
    const elegidos = radios.current;
    const tipo = elegidos[CAMPO_TIPO] ?? "";
    if (tipo === "") return TIPOS.map((opcion) => elegirRadio(CAMPO_TIPO, opcion));
    const pendientes = ["field:fechaInicio", ...(tipo === "UNAS_HORAS_UN_DIA" ? ["field:horaInicio", "field:horaFin"] : [])].filter(vacio);
    const motivo = elegidos[CAMPO_MOTIVO] ?? "";
    if (pendientes.length > 0 || motivo === "") {
        return [
            ...pendientes.flatMap((campo) => SEMILLAS.map((semilla) => rellenarTexto(campo, valores[campo](semilla)))),
            ...(motivo === "" ? [MOTIVO_SIN_JUSTIFICANTE, MOTIVO_SIN_JUSTIFICANTE, MOTIVO_SIN_JUSTIFICANTE, ...MOTIVOS_EXPLORACION.slice(0, 1)].map((opcion) => elegirRadio(CAMPO_MOTIVO, opcion)) : []),
        ];
    }
    // Un motivo que pide justificante (que no se adjunta) o cualquier error de validación: se vuelve a «Enfermedad común», se cambia el tipo de jornada o se reintentan las fechas.
    if (motivo !== MOTIVO_SIN_JUSTIFICANTE || pantalla.current.errores !== "") {
        return [
            elegirRadio(CAMPO_MOTIVO, MOTIVO_SIN_JUSTIFICANTE),
            elegirRadio(CAMPO_MOTIVO, MOTIVO_SIN_JUSTIFICANTE),
            ...(pantalla.current.errores !== "" ? SEMILLAS.slice(0, 3).map((semilla) => rellenarTexto("field:fechaInicio", valores["field:fechaInicio"](semilla + 200))) : []),
        ];
    }
    return [
        ...Array.from({ length: SEMILLAS.length * 2 }, () => pulsarBoton("Siguiente", PIE)),
        ...SEMILLAS.slice(0, 2).map((semilla) => rellenarTexto("field:fechaInicio", valores["field:fechaInicio"](semilla + 100))),
        ...MOTIVOS_EXPLORACION.map((opcion) => elegirRadio(CAMPO_MOTIVO, opcion)),
    ];
}).when(enEntradaDeDatos);

// PENDIENTE_PRESENTACION: el servidor tiene el certificado del profesor, así que firma él sin AutoFirma.
export const firmarYPresentar = actions(() => [pulsarBoton("Firmar y Presentar la solicitud", PIE)]).when(() => pantalla.current.estado === ESTADO_PRESENTACION && pantalla.current.dialogos.length === 0);

// El diálogo de confirmación de la firma.
export const aceptarDialogo = actions(() => [pulsarBoton("Aceptar", "")]).when(() => !pantalla.current.login && pantalla.current.dialogos.length > 0);

// Objetivo: el expediente presentado queda en PENDIENTE_VERIFICACION. Si la ejecución acaba sin llegar, Bombadil lo da como violación.
export const expedientePresentado = eventually(() => pantalla.current.estado === ESTADO_OBJETIVO);

// Una vez presentado no hay nada más que hacer: se espera (para no crear más expedientes). Va la última porque `sinObjetivo` es la que activa la marca.
export const objetivoAlcanzado = actions(() => ["Wait" as const]).when(() => !sinObjetivo());
