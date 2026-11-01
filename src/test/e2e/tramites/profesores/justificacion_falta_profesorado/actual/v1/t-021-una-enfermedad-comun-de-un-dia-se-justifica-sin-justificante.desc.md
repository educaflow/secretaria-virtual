---
type: test-e2e
id: T-021
---

# T-021 — Una enfermedad común de un solo día se justifica sin adjuntar justificante

**Perfil:** `CREADOR` (login `director@mislata.es`)
**Desde:** `[*]`
**Evento:** `GUARDAR_DATOS` — botón «Siguiente»
**Hasta:** `ENTRADA` / `PENDIENTE_PRESENTACION`
**Tipo:** happy
**Manual:** no

## Estado inicial de la base de datos

La carga de demo (`data.import.demo-data = true`) con el profesor `director@mislata.es` (contraseña `demo1234`, perfil `CREADOR`) y el trámite «Justificación de falta del profesorado» publicado en el árbol de trámites del centro. Ningún test puede presuponer más estado que este.

## Regla que se prueba

El justificante solo es opcional en una baja por «Enfermedad común» de un único día («Un día completo» o «Unas horas de un único día»). En cualquier otro caso es obligatorio (→ `JustificacionFaltaProfesoradoV1Util.necesitaJustificante`).

## Pasos

- **Given** el profesor `director@mislata.es` ha iniciado sesión, ha creado un expediente nuevo de «Justificación de falta del profesorado» y lo tiene abierto en `ENTRADA` / `ENTRADA_DATOS`.
- **When** elige el tipo de jornada faltada «Un día completo», rellena «Fecha» con un día de la última semana y «Motivo falta» con «Enfermedad común», **no** adjunta ningún «Foto o PDF del justificante» y pulsa «Siguiente».
- **Then** el sistema no muestra el error «Es requerido» y el expediente queda en `ENTRADA` / `PENDIENTE_PRESENTACION`.
- **And** la pantalla muestra la solicitud generada en PDF y ofrece los botones «Atrás» y «Firmar y Presentar la solicitud».
