import api from './api'
import type { FormaDePago, Pedido } from '../types/pedido'

export const crearPedido = async (formaDePago: FormaDePago): Promise<Pedido> => {
    const respuesta = await api.post<Pedido>('/api/pedidos', { formaDePago })
    return respuesta.data
}

export const listarMisPedidos = async (): Promise<Pedido[]> => {
    const respuesta = await api.get<Pedido[]>('/api/pedidos/mis-pedidos')
    return respuesta.data
}

export const obtenerPedido = async (id: number): Promise<Pedido> => {
    const respuesta = await api.get<Pedido>(`/api/pedidos/${id}`)
    return respuesta.data
}

// PENDIENTE DE BACKEND: marcar un pedido como pagado.
// Queda comentada porque el endpoint todavía no existe (y el proyecto no permite código sin usar).
// Activarla cuando el backend tenga PATCH /api/pedidos/{id}/pagado (solo ADMINISTRADOR):
// cuerpo vacío y respuesta con el pedido actualizado, incluyendo `pagado: true`.
// Después, habilitar el botón "Marcar como pagado" en pages/AdminPedidos.tsx.
//
// export const marcarPedidoComoPagado = async (id: number): Promise<Pedido> => {
//     const respuesta = await api.patch<Pedido>(`/api/pedidos/${id}/pagado`)
//     return respuesta.data
// }
