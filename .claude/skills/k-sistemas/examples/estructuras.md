# Ejemplos de estructura de subsistemas reales

### `subsystem/firmas`

```
firmas/
├── domains/
│   ├── TareaFirma.xml
│   └── DocumentoFirma.xml
├── service/
│   ├── TareaFirmaService.java          ← interfaz
│   ├── DatosFirma.java            ← record DTO de entrada
│   ├── FirmaNotifier.java         ← interfaz de callback
│   └── impl/
│       └── TareaFirmaServiceImpl.java
├── db/                            ← (vacío, repos generados por Axelor)
├── module/
│   └── FirmasModule.java
├── controller/
│   └── TareaFirmaController.java
└── views/
    ├── firma-pendiente.xml
    ├── firma-firmado.xml
    ├── firma-rechazado.xml
    └── firma-todos.xml
```

### `subsystem/registroentradasalida`

```
registroentradasalida/
├── domains/
│   ├── RegistroEntrada.xml
│   └── RegistroSalida.xml
├── service/
│   ├── RegistroEntradaService.java
│   ├── RegistroEntradaInsertDTO.java
│   ├── RegistroSalidaService.java
│   ├── RegistroSalidaInsertDTO.java
│   ├── PersonaRegistro.java       ← record DTO
│   └── impl/
│       ├── RegistroEntradaServiceImpl.java
│       └── RegistroSalidaServiceImpl.java
├── db/
│   └── repo/
│       ├── RegistroEntradaRepository.java
│       ├── RegistroEntradaListener.java   ← EXCEPCIÓN: auditoría hacia sistema externo (no es el patrón habitual)
│       ├── RegistroSalidaRepository.java
│       └── RegistroSalidaListener.java    ← EXCEPCIÓN: auditoría hacia sistema externo (no es el patrón habitual)
├── documentospdf/
│   └── registro_entrada_plantilla.pdf
└── views/
    ├── registro_entrada.xml
    └── registro_salida.xml
```

### `subsystem/sistemaeducativo`

```
sistemaeducativo/
├── domains/
│   ├── LeyEducativa.xml
│   ├── Nivel.xml
│   ├── Grado.xml
│   ├── FamiliaProfesional.xml
│   ├── Ciclo.xml
│   ├── Curso.xml
│   ├── CursoModulo.xml
│   └── Modulo.xml
├── service/
│   ├── LeyEducativaService.java
│   └── impl/
│       └── LeyEducativaServiceImpl.java
├── controller/
│   └── LeyEducativaController.java
└── views/
    ├── LeyEducativa.xml
    ├── Nivel.xml
    ├── Grado.xml
    ├── FamiliaProfesional.xml
    ├── Ciclo.xml
    ├── Curso.xml
    ├── CursoModulo.xml
    └── Modulo.xml
```
