import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import axios from 'axios'
import Encabezado from '../components/Encabezado'
import PiePagina from '../components/PiePagina'
import ModalCoordinarPago from '../components/ModalCoordinarPago'
import { adminService } from '../services/adminService'
import { marcarPedidoComoPagado } from '../services/pedidoService'
import type { Pedido } from '../types/pedido'
import type { UsuarioResponse } from '../types/usuario'

const precio = (valor: number) => new Intl.NumberFormat('es-AR', { style: 'currency', currency: 'ARS', minimumFractionDigits: 0, maximumFractionDigits: 2 }).format(valor)

// Usa el mensaje del backend si lo hay (por ejemplo, "No se puede cancelar un pedido pagado").
const mensajeDeError = (error: unknown, porDefecto: string): string => {
    const detalle: unknown = axios.isAxiosError(error) ? error.response?.data?.detalles?.[0] : undefined
    return typeof detalle === 'string' ? detalle : porDefecto
}

// La API muestra pedidos activos y devuelve el detalle; cancelar repone el stock en el backend.
function AdminPedidos() {
    const [pedidos, setPedidos] = useState<Pedido[]>([])
    const [error, setError] = useState('')
    // Respaldo por si el backend desplegado todavía no envía los datos del cliente dentro del pedido.
    const [clientes, setClientes] = useState<Map<number, UsuarioResponse>>(new Map())
    const [errorClientes, setErrorClientes] = useState(false)
    const [pedidoACoordinar, setPedidoACoordinar] = useState<Pedido | null>(null)
    const [pedidoEnProceso, setPedidoEnProceso] = useState<number | null>(null)
    const cargar = async () => {
        try { setPedidos(await adminService.pedidos()) }
        catch { setError('No se pudieron cargar los pedidos. Verificá que tu cuenta tenga rol ADMINISTRADOR.') }
    }
    useEffect(() => {
        let vigente = true
        adminService.pedidos().then((lista) => { if (vigente) setPedidos(lista) })
            .catch(() => { if (vigente) setError('No se pudieron cargar los pedidos. Verificá que tu cuenta tenga rol ADMINISTRADOR.') })
        // Se carga aparte para que un fallo acá no oculte la lista de pedidos.
        adminService.usuarios().then((lista) => { if (vigente) setClientes(new Map(lista.map((usuario) => [usuario.id, usuario]))) })
            .catch(() => { if (vigente) setErrorClientes(true) })
        return () => { vigente = false }
    }, [])

    // Prioriza los datos que vienen en el pedido: también existen si el cliente fue dado de baja.
    const clienteDe = (pedido: Pedido): UsuarioResponse | undefined =>
        pedido.usuarioNombre !== undefined
            ? { id: pedido.usuarioId, nombre: pedido.usuarioNombre, apellido: pedido.usuarioApellido ?? '', mail: pedido.usuarioMail ?? '', celular: pedido.usuarioCelular ?? null }
            : clientes.get(pedido.usuarioId)

    const cancelar = async (pedido: Pedido) => {
        if (!window.confirm(`¿Cancelar el pedido #${pedido.id}? La operación reintegrará el stock de sus productos.`)) return
        setError('')
        setPedidoEnProceso(pedido.id)
        try { await adminService.cancelarPedido(pedido.id); await cargar() }
        catch (err) { setError(mensajeDeError(err, 'No se pudo cancelar el pedido.')) }
        finally { setPedidoEnProceso(null) }
    }

    const marcarPagado = async (pedido: Pedido) => {
        if (!window.confirm(`¿Marcar el pedido #${pedido.id} como pagado? Después ya no se podrá cancelar.`)) return
        setError('')
        setPedidoEnProceso(pedido.id)
        try {
            const actualizado = await marcarPedidoComoPagado(pedido.id)
            setPedidos((lista) => lista.map((item) => item.id === actualizado.id ? actualizado : item))
        } catch (err) {
            setError(mensajeDeError(err, 'No se pudo marcar el pedido como pagado.'))
        } finally {
            setPedidoEnProceso(null)
        }
    }

    return (
        <main className="flex min-h-screen flex-col bg-brand-100 *:w-full">
            <Encabezado />
            <section className="mx-auto max-w-6xl px-6 py-10">
                <Link to="/admin" className="font-semibold text-brand-800 underline">← Panel</Link>
                <h1 className="mt-4 text-3xl font-bold text-brand-950">Gestión de pedidos</h1>
                {error && <p role="alert" className="mt-4 text-red-700">{error}</p>}
                <ul className="mt-6 space-y-4">{pedidos.map((pedido) => {
                    const pagado = pedido.pagado === true
                    const enProceso = pedidoEnProceso === pedido.id
                    return (
                        <li key={pedido.id} className="rounded-xl bg-white p-5 shadow">
                            <div className="flex flex-wrap justify-between gap-3"><div><h2 className="font-bold">Pedido #{pedido.id} {pedido.cancelado && <span className="text-sm font-medium text-red-700">(cancelado)</span>} {pagado && <span className="text-sm font-medium text-green-700">(pagado)</span>}</h2><p className="text-sm text-brand-700">Usuario #{pedido.usuarioId} · {new Date(pedido.fechaAlta).toLocaleString('es-AR')} · {pedido.formaDePago}</p></div><strong>{precio(pedido.total)}</strong></div>
                            <ul className="mt-3 list-inside list-disc text-sm text-brand-800">{pedido.detalles.map((detalle) => <li key={detalle.id}>{detalle.productoNombre} × {detalle.cantidad}</li>)}</ul>
                            {/* Un pedido pagado no se puede cancelar (RN32): no mostramos acciones. */}
                            {!pedido.cancelado && !pagado && (
                                <div className="mt-4 flex flex-wrap gap-3">
                                    <button type="button" onClick={() => setPedidoACoordinar(pedido)} className="rounded bg-brand-800 px-4 py-2 font-semibold text-white transition hover:bg-brand-700">Coordinar pago</button>
                                    <button type="button" onClick={() => void marcarPagado(pedido)} disabled={enProceso} className="rounded bg-brand-300 px-4 py-2 font-semibold text-brand-950 transition hover:bg-brand-100 disabled:cursor-not-allowed disabled:opacity-60">Marcar como pagado</button>
                                    <button type="button" onClick={() => void cancelar(pedido)} disabled={enProceso} className="rounded bg-red-100 px-4 py-2 font-semibold text-red-800 disabled:cursor-not-allowed disabled:opacity-60">Cancelar pedido</button>
                                </div>
                            )}
                        </li>
                    )
                })}</ul>
            </section>
            {pedidoACoordinar && (
                <ModalCoordinarPago
                    pedido={pedidoACoordinar}
                    cliente={clienteDe(pedidoACoordinar)}
                    errorClientes={errorClientes && pedidoACoordinar.usuarioNombre === undefined}
                    onCerrar={() => setPedidoACoordinar(null)}
                />
            )}
            <PiePagina />
        </main>
    )
}

export default AdminPedidos
