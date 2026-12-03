/* =====================================================================
   Noctua Club - comportamiento de interfaz
   Sin dependencias adicionales: Bootstrap 5 (bundle) ya esta cargado.
   ===================================================================== */

(function () {
    'use strict';

    document.addEventListener('DOMContentLoaded', function () {

        // -----------------------------------------------------------------
        //  1. Modal unico de confirmacion para operaciones destructivas.
        //     El disparador define data-accion (URL del POST) y data-mensaje.
        // -----------------------------------------------------------------
        var modal = document.getElementById('modalConfirmar');
        if (modal) {
            modal.addEventListener('show.bs.modal', function (evento) {
                var disparador = evento.relatedTarget;
                if (!disparador) {
                    return;
                }
                var accion = disparador.getAttribute('data-accion');
                var mensaje = disparador.getAttribute('data-mensaje');
                var texto = modal.querySelector('#mensajeConfirmar');
                var formulario = modal.querySelector('#formConfirmar');

                if (texto && mensaje) {
                    texto.textContent = mensaje;
                }
                if (formulario && accion) {
                    formulario.setAttribute('action', accion);
                }
            });
        }

        // -----------------------------------------------------------------
        //  2. Los avisos desaparecen solos para no tapar el contenido.
        // -----------------------------------------------------------------
        document.querySelectorAll('.aviso').forEach(function (aviso) {
            window.setTimeout(function () {
                aviso.style.transition = 'opacity 400ms ease';
                aviso.style.opacity = '0';
                window.setTimeout(function () {
                    aviso.remove();
                }, 420);
            }, 7000);
        });

        // -----------------------------------------------------------------
        //  3. Validacion en el navegador de la confirmacion de claves.
        // -----------------------------------------------------------------
        var clave = document.getElementById('clave');
        var confirmacion = document.getElementById('claveConfirmacion');
        if (clave && confirmacion) {
            var comparar = function () {
                var distinta = confirmacion.value.length > 0 && clave.value !== confirmacion.value;
                confirmacion.setCustomValidity(distinta ? 'Las claves no coinciden' : '');
            };
            clave.addEventListener('input', comparar);
            confirmacion.addEventListener('input', comparar);
        }

        // -----------------------------------------------------------------
        //  4. Calculo de totales en formularios de venta (modulo de ventas).
        // -----------------------------------------------------------------
        var lineasVenta = document.querySelectorAll('[data-linea-venta]');
        if (lineasVenta.length > 0) {
            var recalcular = function () {
                var total = 0;
                document.querySelectorAll('[data-linea-venta]').forEach(function (linea) {
                    var cantidad = parseFloat(linea.querySelector('[data-cantidad]').value) || 0;
                    var precio = parseFloat(linea.getAttribute('data-precio')) || 0;
                    var subtotal = cantidad * precio;
                    total += subtotal;
                    var celda = linea.querySelector('[data-subtotal]');
                    if (celda) {
                        celda.textContent = subtotal.toFixed(2);
                    }
                });
                var cajaTotal = document.getElementById('totalVenta');
                if (cajaTotal) {
                    cajaTotal.textContent = total.toFixed(2);
                }
            };
            document.querySelectorAll('[data-cantidad]').forEach(function (campo) {
                campo.addEventListener('input', recalcular);
            });
            recalcular();
        }
    });
}());
