# 5. Ejemplo

Recorte del certificado de horario (fichero completo en `src/test/resources/.../documentotexto/certificado/certificado_horario.xml`):

```xml
<documentoTexto ...>
    <titulo>
        <valenciano>Certificat d'horari del professorat</valenciano>
        <castellano>Certificado de horario del profesorado</castellano>
    </titulo>

    <parrafo negrita="true" mayusculas="true" alineamiento="justificado">
        <valenciano>JAVIER ELVIRA SORIA, SECRETARI DEL CENTRE ...</valenciano>
        <castellano>JAVIER ELVIRA SORIA, SECRETARIO DEL CENTRO ...</castellano>
    </parrafo>
    <espacio alto="14.76"/>
    <parrafo negrita="true" mayusculas="true" alineamiento="izquierda">
        <valenciano>CERTIFICA:</valenciano>
        <castellano>CERTIFICA:</castellano>
    </parrafo>

    <espacio alto="29.52"/>
    <parrafo>
        <valenciano>Que Sr. ${self.nombre} amb DNI ${self.dni} és professor definitiu en aquest centre, amb el següent horari:</valenciano>
        <castellano>Que D. ${self.nombre} con DNI ${self.dni} es profesor definitivo en este centro, con el siguiente horario:</castellano>
    </parrafo>

    <espacio alto="14.76"/>
    <lista>
        <item>
            <valenciano>Dilluns: 16.50 - 20.50 hores</valenciano>
            <castellano>Lunes: 16:50 - 20:50 horas</castellano>
        </item>
        <item>
            <valenciano>Dimarts: 9.10 - 14.05 hores</valenciano>
            <castellano>Martes: 9:10 - 14:05 horas</castellano>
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
            <espacio alto="132.84"/>
            <parrafo/>
        </fila>
        <fila>
            <parrafo alineamiento="centrado">
                <valenciano>Signat: José Mariano Monzó del Olmo</valenciano>
                <castellano>Fdo: José Mariano Monzó del Olmo</castellano>
            </parrafo>
            <parrafo alineamiento="centrado">
                <valenciano>Signat: Javier Elvira Soria</valenciano>
                <castellano>Fdo: Javier Elvira Soria</castellano>
            </parrafo>
        </fila>
    </tabla>
</documentoTexto>
```
