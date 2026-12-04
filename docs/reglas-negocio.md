# Reglas de negocio — Descanso by Gi

## 1. Reglas de negocio

### RN01 — Registro de usuarios

Cada usuario debera registrarse con un correo electronico unico dentro del sistema.

El celular es opcional al registrarse, pero es obligatorio para confirmar un pedido (ver RN30).

### RN02 — Roles de usuario

Cada usuario debera tener asignado un rol que determine los permisos disponibles dentro del sistema.

### RN03 — Gestion de productos

Solo los usuarios con rol administrador podran registrar, modificar y eliminar productos.

### RN04 — Categoria de producto

Cada producto debera pertenecer a una categoria.

### RN05 — Marca de producto

Cada producto debera pertenecer a una marca.

### RN06 — Imagenes de productos

Un producto podra tener cero, una o varias imagenes asociadas.

### RN07 — Precio de producto

Cada producto debera tener un precio mayor o igual a cero.

### RN08 — Stock de productos

El stock de un producto no podra ser menor que cero.

### RN09 — Carrito de usuario

Cada usuario podra tener un unico carrito activo.

Los carritos que dejen de estar activos deberan conservarse mediante eliminacion logica, permitiendo mantener el historial de carritos del usuario.

### RN10 — Productos del carrito

Un carrito podra contener cero, uno o varios productos.

### RN11 — Cantidad de productos

La cantidad de un producto dentro del carrito debera ser mayor que cero.

### RN12 — Pedido

Cada pedido debera estar asociado a un usuario.

### RN13 — Detalle de pedido

Cada pedido confirmado debera contener uno o varios detalles de pedido.

### RN14 — Producto en pedido

Cada detalle de pedido debera estar asociado a un producto.

### RN15 — Precio del producto en el pedido

El detalle de pedido debera conservar el precio del producto al momento de realizar el pedido.

### RN16 — Forma de pago

Cada pedido debera tener una forma de pago definida entre las opciones disponibles.

Las formas de pago disponibles seran:

- EFECTIVO
- TARJETA
- TRANSFERENCIA

### RN17 — Gestion de categorias

Solo los usuarios con rol administrador podran registrar, modificar y eliminar categorias.

### RN18 — Gestion de marcas

Solo los usuarios con rol administrador podran registrar, modificar y eliminar marcas.

### RN19 — Gestion de stock

Solo los usuarios con rol administrador podran modificar el stock de los productos.

### RN20 — Eliminacion de registros

Los registros eliminados deberan conservarse mediante el mecanismo de eliminacion logica definido por el sistema, excepto las imagenes asociadas a productos, que se eliminaran fisicamente cuando se reemplacen o cuando se de de baja su producto.

### RN21 — Verificacion de stock

Antes de confirmar un pedido, el sistema debera verificar que exista stock suficiente para cada producto solicitado.

### RN22 — Cantidad solicitada superior al stock

Si la cantidad solicitada de un producto es superior al stock disponible, el sistema no debera permitir la confirmacion del pedido hasta que la cantidad solicitada sea igual o inferior al stock disponible.

### RN23 — Descuento de stock

Al confirmar un pedido, el sistema debera descontar del stock disponible de cada producto la cantidad incluida en el pedido.

### RN24 — Reposicion de stock

Si un pedido que ya produjo un descuento de stock es cancelado, el sistema debera reintegrar al stock la cantidad de productos correspondiente.

### RN25 — Calculo del subtotal

El subtotal de cada detalle de pedido debera calcularse multiplicando la cantidad solicitada por el precio unitario del producto al momento de realizar el pedido.

### RN26 — Calculo del total del pedido

El total del pedido debera calcularse como la suma de los subtotales correspondientes a todos sus detalles de pedido.

### RN27 — Confirmacion del pedido

Un pedido solo podra confirmarse cuando todos los productos solicitados tengan stock suficiente, contenga al menos un detalle de pedido y se haya seleccionado una forma de pago valida.

### RN28 — Carrito luego de confirmar el pedido

Una vez confirmado el pedido, los productos incluidos en el carrito utilizado para realizar la compra deberan dejar de formar parte del carrito activo.

### RN29 — Cancelacion del pedido

Un pedido podra ser cancelado antes de finalizar la operacion de compra, salvo que ya este marcado como pagado (ver RN32). Si la cancelacion se produce luego del descuento de stock, el sistema debera reintegrar al stock la cantidad de productos correspondiente.

### RN30 — Celular para confirmar el pedido

Para confirmar un pedido, el usuario debera tener un celular cargado con el formato indicado abajo. Si no lo tiene, o si el que tiene no cumple ese formato, el checkout lo solicita antes de confirmar y lo guarda en su cuenta. Si el usuario ya tiene un celular valido, no se vuelve a solicitar.

El campo muestra el prefijo fijo +54 (Argentina), que no se puede editar. El cliente escribe solo el codigo de area y el numero (por ejemplo, `3541 607055`), nunca el codigo de pais ni el 9 de celular. Antes de guardarlo, el sistema:

1. Quita espacios, guiones y parentesis.
2. Quita el 0 inicial, si lo tiene.
3. Quita el 15 que sigue al codigo de area, si se puede identificar sin ambiguedad. Si no se puede, le pide al cliente que lo escriba sin el 15 o separando el codigo de area.

El resultado debe tener solo digitos, entre 10 y 11 sin contar el 54. Se guarda como `+54` seguido solo de digitos y **sin el 9 de celular**, por ejemplo `+543541607055`. Si el cliente escribe el 54 o el 9, el sistema le pide que no los incluya.

La API tambien aplica esta regla: rechaza la confirmacion del pedido si el celular del usuario falta o no cumple el formato. Registro, perfil y gestión de usuarios normalizan el dato antes de guardarlo. La API acepta un campo vacío u omitido fuera del checkout y rechaza un número que incumpla el formato. El checkout vuelve a pedir el celular si detecta un dato anterior inválido.

### RN31 — Coordinacion del pago

El pago no se realiza dentro del sistema. El administrador coordina el pago con el cliente por WhatsApp desde la gestion de pedidos, mediante un enlace `wa.me` con un mensaje prearmado que incluye el numero de pedido, el total y la forma de pago. No se utiliza ninguna integracion con la API de WhatsApp.

El enlace se arma siempre con el formato movil argentino: `549` + codigo de area + numero. Por ejemplo, el celular guardado `+543541607055` genera `wa.me/5493541607055`. El 9 solo se agrega al armar el enlace; el dato guardado no se modifica.

Si el cliente no tiene celular, o el celular no empieza con 54, no tiene 10 u 11 digitos despues del 54, o ya trae un 0 o un 9 despues del 54, el sistema no genera el enlace y le muestra al administrador el aviso "Revisar celular del cliente en Gestión de usuarios".

### RN32 — Indicador de pago

Despues de coordinar el pago, el administrador marca manualmente el pedido como pagado desde la gestion de pedidos. Un pedido pagado no se puede cancelar, y un pedido cancelado no se puede marcar como pagado. El sistema no verifica el pago: el indicador refleja lo que informa el administrador.
