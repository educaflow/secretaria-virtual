# Ejemplo de esqueleto de `estados.puml` (`design-contract.md` §5.3)

Las §N citadas sin fichero son de `../design-contract.md`, salvo las de los apartados que este fichero contiene.

> **Ejemplo** ilustrativo, NO normativo: dos fases solo para mostrar el alias cualificado y una transición entre fases; hay un bloque `state` por fase, con una línea `state "<ESTADO…>" as …` por estado:
>
> ```
> @startuml
> state <FASE1> {
>     state "<ESTADO1.1>" as <FASE1>_<ESTADO1.1>
>     state "<ESTADO1.2>" as <FASE1>_<ESTADO1.2>
> }
> ' … un bloque state <FASEn> { … } por cada fase restante, si el tipo tiene más de una
> state <FASEn> {
>     state "<ESTADOn.1>" as <FASEn>_<ESTADOn.1>
> }
>
> [*] --> <FASE1>_<ESTADO INICIAL>
> <FASE1>_<ESTADO1.1> -> [*] : DELETE
> <FASE1>_<ESTADO1.1> --> <FASE1>_<ESTADO1.2> : <EVENTO>
> <FASE1>_<ESTADO1.2> --> <FASEn>_<ESTADOn.1> : <EVENTO>[<campo>=<VALOR>]
> ' … una línea por cada fila de la tabla de transiciones de §5.2
>
> <FASEn>_<ESTADOn.1> : closed
> @enduml
> ```
