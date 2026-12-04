# Requisitos del sistema — Descanso by Gi

## 1. Requisitos funcionales

### RF01 — Registro de usuario
El sistema debera permitir que un usuario se registre proporcionando sus datos personales y credenciales de acceso. El celular es opcional en el registro.

### RF02 — Inicio de sesion
El sistema debera permitir que los usuarios registrados inicien sesion mediante sus credenciales

### RF03 — Gestion de cuenta
El sistema debera permitir al usuario consultar y modificar sus datos personales

### RF04 — Consulta de productos
El sistema debera permitir a los usuarios consultar el catalogo de productos disponibles

### RF05 — Consulta por categorias
El sistema debera permitir consultar los productos agrupados por categorias

### RF06 — Busqueda de productos
El sistema debera permitir buscar productos mediante criterios de busqueda

### RF07 — Filtrado de productos
El sistema debera permitir aplicar filtros sobre el catalogo de productos

### RF08 — Consulta del detalle de producto
El sistema debera permitir consultar la informacion detallada de un producto, incluyendo sus imagenes

### RF09 — Gestion de carrito
El sistema debera permitir al usuario consultar su carrito de compras

### RF10 — Agregar productos al carrito
El sistema debera permitir agregar productos al carrito e indicar la cantidad deseada.

### RF11 — Modificar cantidades del carrito
El sistema debera permitir modificar la cantidad de productos agregados al carrito.

### RF12 — Eliminar productos del carrito
El sistema debera permitir eliminar productos del carrito.

### RF13 — Realizar pedido
El sistema debera permitir al usuario confirmar los productos de su carrito y generar un pedido. Para confirmar, el usuario debera tener un celular cargado; si no lo tiene, el sistema lo solicitara antes de confirmar el pedido y lo guardara con el formato `+54` seguido solo de digitos, sin el 9 de celular (ver RN30).

### RF14 — Consulta de pedidos
El sistema debera permitir al usuario consultar el historial de sus pedidos.

### RF15 — Consulta de pedidos
El sistema debera permitir al usuario consultar la informacion de sus pedidos realizados.

### RF16 — Gestion de productos
El sistema debera permitir al administrador registrar, modificar, consultar y eliminar productos.

### RF17 — Gestion de categorias
El sistema debera permitir al administrador registrar, modificar, consultar y eliminar categorias.

### RF18 — Gestion de marcas
El sistema debera permitir al administrador registrar, modificar, consultar y eliminar marcas.

### RF19 — Gestion de imagenes
El sistema debera permitir asociar imagenes a los productos y gestionar dichas imagenes.

### RF20 — Gestion de stock
El sistema debera permitir al administrador consultar y actualizar el stock de los productos.

### RF21 — Gestion de pedidos
El sistema debera permitir al administrador consultar y gestionar los pedidos registrados, y coordinar el pago de cada pedido con el cliente por WhatsApp mediante un enlace `wa.me`, sin integracion con la API de WhatsApp (ver RN31). Una vez coordinado, el administrador podra marcar el pedido como pagado; un pedido pagado no se podra cancelar (ver RN32).

### RF22 — Gestion de usuarios
El sistema debera permitir al administrador consultar y gestionar los usuarios registrados.

## 2. Requisitos no funcionales

### RNF01 — Arquitectura
El sistema debera utilizar una arquitectura separada en frontend y backend.

### RNF02 — Frontend
El frontend debera desarrollarse utilizando React y TypeScript.

### RNF03 — Backend
El backend debera desarrollarse utilizando Java y Spring Boot.

### RNF04 — Base de datos
El sistema debera utilizar PostgreSQL para la persistencia de los datos.

### RNF05 — Persistencia
La informacion del sistema debera almacenarse de forma persistente en la base de datos.

### RNF06 — Seguridad
El sistema controla el acceso según el rol vigente del usuario. La API comprueba que la cuenta siga activa en cada solicitud autenticada. Una baja bloquea el acceso incluso si la sesión tenía un token sin vencer.

### RNF07 — Interfaz adaptable
La interfaz debera adaptarse a diferentes tamanos de pantalla, incluyendo dispositivos moviles y de escritorio.

### RNF08 — Mantenibilidad
El codigo debera organizarse en modulos y capas que faciliten su mantenimiento y evolucion.

### RNF09 — Integridad de datos
El sistema debera mantener la integridad y consistencia de la informacion almacenada.

### RNF10 — Disponibilidad
El sistema debera permitir el acceso a las funcionalidades disponibles durante el funcionamiento normal de la aplicacion.

### RNF11 — Contraseñas

Las nuevas contraseñas deben tener al menos ocho caracteres. El sistema admite hasta 72 bytes en UTF-8 por el límite técnico de BCrypt. Guarda únicamente el hash. Las cuentas existentes pueden seguir ingresando con su contraseña anterior.
