# 08 - Guion de sustentacion del Sprint 2

Duracion objetivo: 8 a 10 minutos con demo en vivo.
Version corta: 3 minutos (al final).
Audiencia: docente y companeros del curso.

> Los textos entre comillas son para leer o parafrasear. Los bloques marcados
> **Demo** indican que hacer en pantalla. El proyecto usa texto sin tildes por
> convencion del repositorio; al hablar, pronuncialas normalmente.

## Antes de empezar (checklist de 1 minuto)

- MySQLNoctua corriendo en 3307 y la aplicacion en `http://localhost:8090`.
- Dos navegadores (o una ventana normal y una incognita): uno con
  `propietario` y otro con `taquilla1` o `seguridad1`.
- Si la base esta vacia, preparar antes: un evento con aforo 200 y precio de
  entrada, y un cliente.
- Tener a mano `docs/07-pruebas-sprint2.md` por si piden evidencia.

---

## 1. Apertura (1 min)

> "En el Sprint 1 construimos la base del sistema: autenticacion con sesion, los
> cinco roles, la gestion de usuarios y el CRUD de eventos con su aforo. El
> Sprint 2 convierte esa base en la operacion real de la discoteca. Responde
> cuatro preguntas: quien es el cliente, como reserva, como paga y como se
> controla que no entre mas gente de la permitida."

> "Son cuatro modulos nuevos: Clientes, Reservas, Taquilla e Ingresos, mas una
> pieza tecnica central: un DAO transaccional que garantiza que el aforo nunca
> se sobrepase, incluso si dos taquilleros venden al mismo tiempo."

**Idea que debe quedar clara:** el Sprint 2 no es solo CRUD; el valor esta en
las reglas de negocio y en la integridad del aforo.

---

## 2. Clientes (1.5 min)

**Demo:** `Clientes -> Nuevo cliente`.

> "Empiezo por el cliente porque es la raiz de todo el flujo. Aqui registro
> nombre, apellido, documento, telefono y correo. El documento es unico: si
> intento repetirlo, el formulario me lo rechaza con 'Ya existe un cliente con
> ese documento'."

**Muestra la busqueda** escribiendo un apellido o un documento.

> "La busqueda cubre nombre, apellido y documento, y el listado esta ordenado
> por apellido. La baja es logica, no fisica: el cliente queda inactivo y deja
> de aparecer en los formularios, pero sus reservas e ingresos historicos no se
> rompen."

**Muestra el boton de estado**, que abre el modal de confirmacion.

> "Las acciones destructivas siempre piden confirmacion en un modal, como exige
> el enunciado."

**Permisos:** propietario, administrador de turno y taquilla gestionan;
seguridad solo consulta.

---

## 3. Reservas (2 min)

**Demo:** `Reservas -> Nueva reserva`, elegir el evento.

> "La reserva se crea en estado Pendiente y el sistema me muestra en el
> selector cuantos cupos quedan realmente: no el aforo total, sino el aforo
> menos lo ya ocupado."

**Crear una reserva de 2 personas.**

> "Al guardar obtengo un codigo como RES-00001. Ese codigo es la llave que
> seguridad usara en la puerta. La reserva no permite entrar todavia: debe
> confirmarse primero, y ese es un control deliberado para que la puerta no deje
> pasar reservas sin validar."

**Intentar repetir la misma reserva (mismo cliente, mismo evento).**

> "El sistema la rechaza: 'El cliente ya tiene una reserva vigente para este
> evento'. La regla es una reserva activa por cliente y evento; si necesita
> otra, primero se cancela la anterior."

**Intentar reservar mas personas que cupos disponibles.**

> "Y aqui aparece la regla de aforo: 'No hay aforo suficiente: solo quedan N
> cupos para este evento'. El numero es real porque se calcula en el momento."

**Confirmar la reserva.**

> "Confirmar habilita el ingreso. Y si intento confirmarla dos veces: 'La
> reserva ya estaba confirmada'. No hay transiciones de estado ambiguas."

**Mostrar el detalle** (`/reservas/1`): evento, cliente, personas, estado, quien
la registro, y las tarjetas de operacion.

> "El detalle concentra el contexto y desde ahi se puede cancelar o registrar el
> ingreso. La cancelacion tambien pide confirmacion y libera el cupo de
> inmediato; una reserva ya ingresada no se puede cancelar."

**Mostrar la busqueda** con `RES-00001`, con un apellido y con un documento.

> "La busqueda acepta codigo, nombre o documento. Encontre y corregi un caso
> real: un documento numerico se confundia con un id de reserva; ahora, si no
> existe esa reserva, el sistema busca por cliente."

---

## 4. Taquilla (2 min)

**Demo:** entrar como `propietario` o `taquilla1` -> `Taquilla`.

> "Taquilla trabaja por evento y muestra tres datos en vivo: aforo ocupado,
> cupos disponibles y recaudado. El recaudado excluye las entradas anuladas."

**Vender 3 entradas.**

> "La venta toma el precio del evento. Para 3 entradas a $50.000 genera
> ENT-00001 con total $150.000. El sistema no cobra de verdad -el enunciado
> prohibe pasarelas reales-, solo registra la venta simulada con su valor."

**Vender una cortesia.**

> "La cortesia se emite sin cobro, con total cero y tipo Cortesia, pero si ocupa
> aforo, porque la persona entra igual."

**Intentar vender mas de lo disponible.**

> "Mismo control que en reservas: 'No hay aforo suficiente: solo quedan N
> cupos'. Y hay un tope de 1000 entradas por venta para evitar errores de
> digitacion."

**Anular una entrada vigente desde el modal.**

> "Al anular, el cupo vuelve a estar disponible y el recaudado se recalcula.
> Pero una entrada ya utilizada no se puede anular: 'La entrada ya fue
> utilizada'."

**Cambiar a `taquilla1` e intentar abrir Reservas -> Nueva.**

> "Taquilla puede vender y consultar, pero no puede crear reservas. No es solo
> un boton oculto: el controlador responde con acceso denegado. La autorizacion
> se aplica en el servidor con la anotacion @RolPermitido."

---

## 5. Ingresos (1.5 min)

**Demo:** `Ingresos`.

> "La puerta trabaja con dos formularios: uno para reservas y otro para entradas
> sueltas. El codigo se puede escribir completo o solo el numero; el sistema
> normaliza 5, res-1 o RES-00001."

**Ingresar `ENT-00001`.**

> "Autoriza el ingreso de 3 personas, crea el registro de ingreso y marca la
> entrada como Utilizada. Si lo repito: 'Esta entrada ya fue utilizada'."

**Ingresar `RES-00001`.**

> "Con la reserva pasa lo mismo: se registra el ingreso, la reserva pasa a
> Ingresada y no admite un segundo registro. Ademas, una reserva pendiente no
> deja entrar: hay que confirmarla primero."

**Probar un codigo invalido y uno inexistente.**

> "abc da 'Codigo de reserva invalido' y RES-99999 da 'La reserva no existe'.
> Ningun error termina en una pantalla tecnica."

**Mostrar el historial** y el filtro por evento.

> "El historial muestra quien registro cada ingreso y a que hora. Seguridad
> puede consultar y registrar ingresos, pero no vender ni reservar."

**Punto clave para decir:**

> "El check-in no libera ni ocupa cupo nuevo: la persona ya estaba contada desde
> la reserva o la entrada. Por eso el aforo ocupado no cambia al ingresar."

---

## 6. La parte tecnica que sostiene todo (1.5 min)

> "Todo lo anterior se apoya en OperacionDao, una pieza transaccional. No es una
> capa service: es un DAO, y los controladores lo llaman directamente, como
> exige el diseno del curso."

> "Cada operacion abre una transaccion y bloquea el registro critico con bloqueo
> pesimista (PESSIMISTIC_WRITE): el evento cuando se valida aforo, y la reserva
> o la entrada cuando se registra un ingreso. Si dos taquilleros venden a la
> vez, el segundo espera, vuelve a leer el cupo actualizado y no puede pasar la
> validacion dos veces. A eso se suman indices unicos que impiden fisicamente un
> segundo ingreso del mismo documento."

> "Cualquier OperacionException hace rollback: no queda una entrada emitida sin
> actualizar su estado, ni un ingreso sin marcar el documento."

**Formula de ocupacion (decirla literal):**

> "Ocupado = reservas en estado Pendiente, Confirmada o Ingresada + entradas sin
> reserva en estado Vigente o Utilizada. Las canceladas y anuladas no cuentan.
> Por eso cancelar libera cupo y un check-in no lo mueve."

**Seguridad:**

> "La sesion es propia, con PBKDF2 y token CSRF en cada POST; los roles se
> validan con @RolPermitido antes de ejecutar el controlador. Ocultar un boton
> es solo comodidad visual, nunca la proteccion."

---

## 7. Cierre (1 min)

> "El Sprint 2 quedo verificado contra MySQL real, no con H2. Se ejecutaron 34
> casos HTTP: duplicados, sobreaforo, doble ingreso, anulacion, codigos
> invalidos y permisos por rol. La compilacion pasa con 8 pruebas automatizadas.
> La base quedo consistente: una reserva ingresada de 2 personas, una entrada
> utilizada de 3 y una anulada, con un aforo ocupado de 5."

> "Queda pendiente para el Sprint 3: productos e inventario, ventas con
> descuento de stock, turnos con apertura y cierre de caja, incidencias y
> reportes. Hoy la venta no exige turno abierto porque el modulo de turnos aun
> no existe; esa regla entra con el."

> "En resumen: el Sprint 1 nos dio acceso y estructura; el Sprint 2 nos dio la
> operacion diaria con reglas de negocio verificables y datos consistentes."

---

## Version corta (3 minutos)

> "El Sprint 2 agrego cuatro modulos: Clientes, Reservas, Taquilla e Ingresos.
>
> Clientes tiene documento unico, busqueda y baja logica para no romper el
> historial.
>
> Reservas crea codigos RES-00001, exige una sola reserva vigente por cliente y
> evento, controla el aforo real y maneja estados Pendiente -> Confirmada ->
> Ingresada, sin transiciones invalidas.
>
> Taquilla vende entradas con precio del evento, emite cortesias sin cobro,
> calcula recaudado y permite anular solo entradas no utilizadas.
>
> Ingresos valida codigos de reserva o entrada, impide el doble check-in y deja
> trazabilidad de quien registro cada acceso.
>
> Todo se apoya en un DAO transaccional con bloqueo pesimista, para que dos
> ventas simultaneas no sobrepasen el aforo. La autorizacion por rol se aplica
> en el servidor, no en la interfaz.
>
> Se verifico con 34 casos HTTP contra MySQL y 8 pruebas automatizadas. Para el
> Sprint 3 quedan inventario, turnos, incidencias y reportes."

---

## Anexo: preguntas probables y respuestas

| Pregunta | Respuesta breve |
|---|---|
| Por que no usaron Spring Security? | Se opto por sesion HTTP + interceptor + PBKDF2; el enunciado prohibe la capa service y Spring Security empujaba a `UserDetailsService`. La proteccion es equivalente para el alcance. |
| Por que no hay capa service? | Es una prohibicion explicita. La logica transaccional vive en `OperacionDao`, que los controladores invocan directamente. |
| Como evitan el sobreaforo con dos cajeros? | Transaccion + `PESSIMISTIC_WRITE` sobre el evento antes de validar; el segundo espera y relee el cupo. |
| Por que una reserva pendiente no puede ingresar? | Decision de negocio: la puerta solo admite reservas confirmadas. Evita fraude o reservas sin validar. |
| Por que el check-in no cambia el aforo? | Porque la persona ya estaba contada en la reserva o entrada. Contarla otra vez duplicaria ocupacion. |
| Por que la baja de clientes es logica? | Para conservar reservas, entradas e ingresos historicos sin claves huerfanas. |
| Que pasa con un evento cancelado o pasado? | El DAO bloquea reservas y ventas con un mensaje claro. |
| Hay pagos reales? | No, estan prohibidos. La venta registra valor y total, sin pasarela. |
| Que falta? | Inventario/productos, ventas con stock, turnos con caja, incidencias y reportes (Sprint 3). |
| Que fue lo mas dificil? | La coherencia del aforo entre reservas, entradas y anulaciones, y el doble ingreso bajo concurrencia. |
