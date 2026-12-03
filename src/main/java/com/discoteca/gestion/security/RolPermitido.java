package com.discoteca.gestion.security;

import com.discoteca.gestion.entity.RolNombre;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declara los roles autorizados para un controlador o para un metodo.
 * La validacion la aplica {@link AuthInterceptor}, no solo la vista.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RolPermitido {

    RolNombre[] value();
}
