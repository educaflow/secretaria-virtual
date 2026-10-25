# 5. Ejemplo

Recorte, adaptado a un tipo de expediente, del certificado de horario (fichero completo en `src/test/resources/.../documentotexto/certificado/certificado_horario.xml`):

```xml
<documentoTexto ...>
    <titulo>
        <valenciano>Certificat d'horari del professorat</valenciano>
        <castellano>Certificado de horario del profesorado</castellano>
    </titulo>

    <parrafo negrita="true" mayusculas="true" alineamiento="justificado">
        <valenciano>Javier Elvira Soria, secretari del centre ...</valenciano>
        <castellano>Javier Elvira Soria, secretario del centro ...</castellano>
    </parrafo>
    <espacio alto="14.76"/>
    <parrafo>
        <valenciano>Que Sr. ${self.personaInteresada.nombre} amb DNI ${self.personaInteresada.dni} és professor definitiu en aquest centre, amb el següent horari:</valenciano>
        <castellano>Que D. ${self.personaInteresada.nombre} con DNI ${self.personaInteresada.dni} es profesor definitivo en este centro, con el siguiente horario:</castellano>
    </parrafo>

    <espacio alto="14.76"/>
    <lista>
        <item>
            <valenciano>Dilluns: 16.50 - 20.50 hores</valenciano>
            <castellano>Lunes: 16:50 - 20:50 horas</castellano>
        </item>
    </lista>

    <espacio alto="44.28"/>
    <tabla columnas="2">
        <fila>
            <parrafo alineamiento="centrado">
                <valenciano>Vistiplau</valenciano>
                <castellano>VºBº</castellano>
            </parrafo>
            <parrafo/>
        </fila>
        <fila>
            <parrafo alineamiento="centrado">
                <valenciano>EL DIRECTOR</valenciano>
                <castellano>EL DIRECTOR</castellano>
            </parrafo>
            <parrafo alineamiento="centrado">
                <valenciano>EL SECRETARI</valenciano>
                <castellano>EL SECRETARIO</castellano>
            </parrafo>
        </fila>
        <fila>
            <espacio alto="132.84" campoFirma="firmaDirector"/>
            <espacio alto="132.84" campoFirma="firmaSecretario"/>
        </fila>
    </tabla>
</documentoTexto>
```
