export type FormaDePago = 'EFECTIVO' | 'TARJETA' | 'TRANSFERENCIA'

// Línea del pedido con precio histórico, independiente de cambios posteriores al catálogo.
export interface DetallePedido {
    id: number
    cantidad: number
    precioUnitario: number
    subtotal: number
    pedidoId: number
    productoId: number
    productoNombre: string
}

// Resumen usado por checkout, confirmación e historial del cliente.
export interface Pedido {
    id: number
    total: number
    formaDePago: FormaDePago
    usuarioId: number
    fechaAlta: string
    cancelado: boolean
    detalles: DetallePedido[]
    // Indicador de pago que marca el administrador. Opcional por si el frontend se publica antes que el backend:
    // si falta, se trata como false.
    pagado?: boolean
    // Datos de contacto del cliente, para coordinar el pago por WhatsApp desde el panel de administración.
    usuarioNombre?: string
    usuarioApellido?: string
    usuarioMail?: string
    usuarioCelular?: string | null
}
