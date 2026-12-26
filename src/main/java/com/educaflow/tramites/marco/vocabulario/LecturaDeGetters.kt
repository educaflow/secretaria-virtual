package com.educaflow.tramites.marco.vocabulario

import com.axelor.db.mapper.Mapper
import com.axelor.db.mapper.PropertyType
import kotlin.reflect.KFunction
import kotlin.reflect.jvm.javaMethod

/** De `getHoraFin` a `horaFin`, como hace el validador. */
internal fun KFunction<*>.nombreDelCampo(): String = com.educaflow.base.infrastructure.validation.engine.FieldValidationRules(this, emptyList()).getFieldName()

/** Lo que admite una columna de texto sin `large="true"`. */
internal const val LETRAS_QUE_CABEN = 255

internal fun KFunction<*>.esUnTextoCorto() = tipoJava() == String::class.java && Mapper.of(getter().declaringClass).getProperty(nombreDelCampo())?.type != PropertyType.TEXT

internal fun KFunction<*>.esUnaCasilla() = tipoJava() in setOf(java.lang.Boolean::class.java, java.lang.Boolean.TYPE)

internal fun KFunction<*>.tipoJava(): Class<*> = getter().returnType

private fun KFunction<*>.getter() = checkNotNull(javaMethod) { "$this no es un getter del expediente" }
