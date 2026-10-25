# Ejemplos de estructura de subsistemas reales

Árboles resumidos de tres subsistemas; la estructura actual se lee en tiempo real en `src/main/java/com/educaflow/subsystem/{firmas,registroentradasalida,sistemaeducativo}/`.
Se omiten los `i18n_*.csv`, que genera el build.

## `subsystem/firmas`

```
firmas/
├── domains/                       ← TareaFirma.xml, DocumentoFirma.xml
├── service/
│   ├── TareaFirmaService.java          ← interfaz
│   ├── TareaFirmaInsertDTO.java        ← record DTO de inserción
│   ├── TareaFirmaNotifier.java         ← interfaz de callback
│   └── impl/                           ← TareaFirmaServiceImpl.java, DocumentoFirmaServiceImpl.java
├── db/                            ← solo .gitkeep: repos generados por Axelor
├── controller/
│   └── TareaFirmaController.java
├── views/                         ← Pendiente-TareaFirma.xml, Firmado-TareaFirma.xml, Rechazado-TareaFirma.xml, Todos-TareaFirma.xml, Centro-TareaFirma.xml
└── data-init/                     ← input-config.xml, input/auth-firmas.xml
```

## `subsystem/registroentradasalida`

```
registroentradasalida/
├── domains/                       ← RegistroEntrada.xml, RegistroSalida.xml
├── service/                       ← RegistroEntradaService.java, RegistroEntradaInsertDTO.java, RegistroSalidaService.java, RegistroSalidaInsertDTO.java, PersonaRegistro.java (record DTO)
│   └── impl/                      ← RegistroEntradaServiceImpl.java, RegistroSalidaServiceImpl.java
├── db/
│   └── repo/                      ← RegistroEntradaRepository.java, RegistroSalidaRepository.java (repositorios personalizados)
├── controller/
│   └── RegistroSalidaController.java
├── documentospdf/
│   └── registro_entrada_plantilla.xml
└── views/                         ← Main-RegistroEntrada.xml, Main-RegistroSalida.xml, Ref-Anexos.xml
```

## `subsystem/sistemaeducativo`

```
sistemaeducativo/
├── domains/                       ← un XML por entidad (LeyEducativa, Nivel, Grado, Ciclo, Curso, CursoModulo, Modulo, FamiliaProfesional) + tablas.plantuml
├── service/                       ← <Entidad>Service.java de las entidades que lo necesitan (LeyEducativa, Nivel, Grado, Ciclo)
│   └── impl/                      ← sus <Entidad>ServiceImpl.java
├── views/                         ← Main-<Entidad>.xml y Ref-<Entidad>.xml por entidad, sin controller/
└── data-init/                     ← input-config.xml, input/<Entidad>.xml, input/auth-sistemaeducativo.xml
```
