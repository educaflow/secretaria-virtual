# Pantalla: Solicitudes del centro (secretaría)

## Identidad

- **Quién la usa:** cargos Secretario y Vicesecretario (resuelven en el detalle); Supervisor y cargos Director, Jefes de estudio, Administrativas y Conserjes en solo lectura; Administrador en solo lectura sobre todos los centros.
- **Qué muestra:** el listado de las solicitudes de los centros del usuario conectado, filtrables por estado, y, al entrar en una, el formulario con su detalle y las acciones de resolución.

## Menú

- Secretaría → Solicitudes de certificado — lo ven los cargos Secretario, Vicesecretario, Director, Jefes de estudio, Administrativas y Conserjes, el Supervisor y el Administrador; lleva a esta pantalla.

## Estructura jerárquica de las vistas

```
Listado de solicitudes del centro
└── Formulario de resolución   (se abre al pulsar una fila)
```

---

## Vista: Listado de solicitudes del centro

- **Slug:** listado
- **Tipo:** listado
- **Qué muestra:** las solicitudes de los centros del usuario conectado, filtrables por estado, en lectura.
- **Se abre desde:** es la vista de entrada de la pantalla.

### Propiedades

- **Columnas (en orden):** centro, alumno solicitante, tipo de certificado, fecha de solicitud, estado
- **Ordenación por defecto:** por fecha de solicitud, descendente (las más recientes primero)
- **Búsqueda / filtros:** sí, por estado
- **Al pulsar una fila abre:** el formulario de resolución

### Botones

*(sin botones)*

---

## Vista: Formulario de resolución

- **Slug:** formulario
- **Tipo:** formulario
- **Qué muestra:** el detalle de una solicitud con sus datos y las acciones Emitir y Rechazar.
- **Se abre desde:** el listado de solicitudes del centro, al pulsar una fila.

### Propiedades

- **Modo:** solo lectura sobre los datos de la solicitud, salvo el motivo de rechazo mientras está PENDIENTE; la resolución se hace con los botones Emitir y Rechazar.

### Paneles

- **Solicitud** (normal) — centro, alumno solicitante, tipo de certificado, fecha de solicitud, estado
- **Resolución** (normal) — motivo de rechazo, fecha de resolución, documento emitido

### Botones

- **Emitir** — Emite el certificado; pasa la solicitud a EMITIDA. Visible solo si está PENDIENTE.
- **Rechazar** — Rechaza la solicitud indicando un motivo; pasa a RECHAZADA. Visible solo si está PENDIENTE.
- **Sin Guardar ni Borrar** — solo se resuelve con Emitir/Rechazar.

### Reglas de UI

- RUI-solicitudes-centro-formulario-001 — El campo motivo de rechazo solo se muestra cuando el estado es PENDIENTE o RECHAZADA
  - disparador: continuo
  - condición: el estado es PENDIENTE o RECHAZADA
