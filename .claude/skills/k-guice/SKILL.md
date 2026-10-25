---
name: k-guice
description: Inyección de dependencias con Guice en la secretaría virtual sobre Axelor — cómo se declaran los módulos (`module/<Subsistema>Module.java`), las formas de binding (`bind`, `.to`, `.toProvider`, `@Provides`), cuándo una clase necesita un `Provider` porque sus dependencias vienen de configuración o de valores de runtime y no de otros beans inyectables, y cómo diagnosticar y resolver el error `Guice/MissingConstructor`. Distinto de `k-sistemas`, que describe la estructura del servicio; este skill describe cómo se cablea con Guice. Cárgalo siempre que diseñes o implementes el cableado DI de un sistema, sobre todo cuando la construcción de un objeto no es trivial.
---

# k-guice

Cubre el cableado DI con **Guice** del `module/` de un sistema/subsistema; lo cargan `k-sistemas` y los `sdd-*` cuando la construcción de un objeto no es trivial.

**CRITICAL**: un objeto cuyas dependencias **no** son otros beans, sino valores de configuración o de runtime, **MUST** cablearse con un `Provider`, nunca con un `bind(...).to(...)` directo (→ §3.3; síntoma `Guice/MissingConstructor`, §4).

## Índice

- §1 Conceptos clave
- §2 Convenciones del proyecto
- §3 Patrones recomendados (`bind`, `.to`, `Provider`/`@Provides`, factory de runtime)
- §4 El error `Guice/MissingConstructor`
- §5 Ejemplos ✅/❌
- §6 Anti-patrones

---

## 1. Conceptos clave

- **Módulo (`AxelorModule`)**: extiende `com.axelor.app.AxelorModule` y declara bindings en `configure()`. Axelor los **descubre automáticamente** escaneando el classpath (`MetaScanner`); **MUST NOT** registrarlos manualmente en `SecretariaVirtualModule` ni en otro módulo.

---

## 2. Convenciones del proyecto

- Cada sistema/subsistema con cableado propio tiene **un** módulo en `…/<subsistema>/module/<Subsistema>Module.java` (p. ej. `NotificacionesModule`, `CriptografiaModule`).
- **`ModelService` NO se cablea con Guice.** Los que extienden `ModelService<T>`/`DefaultModelService<T>` los instancia `ModelServiceFactory` por reflexión a partir de su ubicación en `service.impl`. **MUST NOT** hacer `bind(...)` de un `ModelService` ni inyectarlo con `@Inject` (§3.4, `[[k-sistemas]]` servicios.md §«Obtener otro servicio desde un servicio»).
- **Todo lo que NO es `ModelService`** (infraestructura, clientes de terceros, impls de interfaces como `MailSender`, loaders, observers) usa `@Inject` + binding en el `module/` del subsistema.
- **Secretos y configuración**: la lectura de `AppSettings` (p. ej. `mail.smtp.*`) **MUST** encapsularse en un único `Provider` del `module/`, no esparcirse por los servicios (`[[k-secure-coding]]`, manejo de secretos).

---

## 3. Patrones recomendados

### 3.1 Clase concreta autoconstruible → `bind(Clase.class)`

```java
bind(FirmaEnServidorService.class);   // CriptografiaModule
```

### 3.2 Interfaz cuya impl es autoconstruible → `bind(Iface.class).to(Impl.class)`

Solo si **todas** las dependencias de la `Impl` son inyectables.

```java
bind(MiServicio.class).to(MiServicioImpl.class);
```

### 3.3 Construcción con lógica → `Provider` (o `@Provides`)

**MUST** usar esta forma cuando la instancia se fabrica a partir de valores de **configuración** (`AppSettings.get().get("…")`), de **runtime** (usuario, centro, fecha), de una **elección** entre implementaciones o de un `record`/objeto que **no** es un bean.

Provider en una clase propia del paquete `module/` (ejemplo ilustrativo):

```java
public class MailSenderProvider implements jakarta.inject.Provider<MailSender> {
    @Override
    public MailSender get() {
        AppSettings settings = AppSettings.get();
        SmtpCredentialSimplePassword credential = new SmtpCredentialSimplePassword(
                settings.get("mail.smtp.host"),
                settings.get("mail.smtp.user"),
                settings.get("mail.smtp.password"));
        return new MailSenderImpl(credential);
    }
}
```

```java
// En el módulo:
bind(MailSender.class).toProvider(MailSenderProvider.class);
```

Para lógica muy corta vale un método `@Provides` en el propio módulo (así cablea `NotificacionesModule` su `MailSender`).

### 3.4 Objeto elegido por un parámetro de runtime → inyectar una factory y llamar a `resolve(...)`

Cuando el objeto se elige en tiempo de llamada según un parámetro, no se cablea un binding por variante: se inyecta **una** factory y se le pasa el parámetro.
Caso canónico: `ModelServiceFactory` (un bean normal, se inyecta con `@Inject`).

```java
@Inject
private ModelServiceFactory modelServiceFactory;   // se inyecta la factory, no el servicio

final CorreoService correoService = (CorreoService) modelServiceFactory.resolve(Correo.class);
```

---

## 4. El error `Guice/MissingConstructor` — diagnóstico y solución

```
[Guice/MissingConstructor]: No injectable constructor for type MailSenderImpl.
class MailSenderImpl does not have a @Inject annotated constructor or a no-arg constructor.
… at MiModule.configure(MiModule.java:11)
```

**Causa**: `bind(MailSender.class).to(MailSenderImpl.class)` con un constructor que pide un `SmtpCredentialSimplePassword`, un `record` que viene de configuración, no de otro bean (añadir `@Inject` no lo arregla, §6).

**Regla de diagnóstico**: si la clase que falla necesita un valor que **no** es otro bean (un `String` de config, un `record`, algo de runtime), sustituye el `bind(...).to(...)` por un `Provider` (§3.3) que lea la configuración y llame al constructor a mano; la impl se queda **sin** `@Inject` y sin acoplarse a `AppSettings`.

Otras causas: falta `@Inject` en un constructor cuyos parámetros sí son beans, falta el `bind(...)` de un parámetro, o se intenta bindear un `ModelService` (**MUST NOT**, §2).

---

## 5. Ejemplos ✅/❌

- ✅ `bind(MailSender.class).toProvider(MailSenderProvider.class);` (la impl necesita credenciales de config).
- ❌ `bind(MailSender.class).to(MailSenderImpl.class);` cuando `MailSenderImpl` exige un `SmtpCredentialSimplePassword` (→ `MissingConstructor`).
- ❌ `bind(CorreoService.class).to(CorreoServiceImpl.class);` (es un `ModelService`: lo instancia `ModelServiceFactory`).
- ❌ `AppSettings.get().get("mail.smtp.user")` dentro del servicio de negocio (va en el Provider).

---

## 6. Anti-patrones

- **MUST NOT** poner `@Inject` en un constructor cuyos parámetros no son beans solo para «callar» el error: falla igual al no haber binding. Usa un `Provider`.
- **MUST NOT** crear un binding `toInstance(...)` con un objeto que dependa del usuario/centro/petición actual: es un singleton de arranque y filtra estado entre peticiones. Usa un `Provider` que lo resuelva en cada `get()`.

