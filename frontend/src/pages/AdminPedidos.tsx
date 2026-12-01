import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import Encabezado from '../components/Encabezado'
import PiePagina from '../components/PiePagina'
import ModalCoordinarPago from '../components/ModalCoordinarPago'
import { adminService } from '../services/adminService'
import type { Pedido } from '../types/pedido'
import type { UsuarioResponse } from '../types/usuario'

const precio = (valor: number) => new Intl.NumberFormat('es-AR', { style: 'currency', currency: 'ARS', minimumFractionDigits: 0, maximumFractionDigits: 2 }).format(valor)

// La API muestra pedidos activos y devuelve el detalle; cancelar repone el stock en el backend.
function AdminPedidos() {
    const [pedidos, setPedidos] = useState<Pedido[]>([])
    const [error, setError] = useState('')
    // El pedido no trae el celular: lo buscamos en la lista de usuarios (endpoint de administrador).
    const [clientes, setClientes] = useState<Map<number, UsuarioResponse>>(new Map())
    const [errorClientes, setErrorClientes] = useState(false)
    const [pedidoACoordinar, setPedidoACoordinar] = useState<Pedido | null>(null)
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

    const cancelar = async (pedido: Pedido) => {
        if (!window.confirm(`¿Cancelar el pedido #${pedido.id}? La operación reintegrará el stock de sus productos.`)) return
        try { await adminService.cancelarPedido(pedido.id); await cargar() }
        catch { setError('No se pudo cancelar el pedido.') }
    }

    return (
        <main className="flex min-h-screen flex-col bg-brand-100 *:w-full">
            <Encabezado />
            <section className="mx-auto max-w-6xl px-6 py-10">
                <Link to="/admin" className="font-semibold text-brand-800 underline">← Panel</Link>
                <h1 className="mt-4 text-3xl font-bold text-brand-950">Gestión de pedidos</h1>
                {error && <p role="alert" className="mt-4 text-red-700">{error}</p>}
                <ul className="mt-6 space-y-4">{pedidos.map((pedido) => (
                    <li key={pedido.id} className="rounded-xl bg-white p-5 shadow">
                        <div className="flex flex-wrap justify-between gap-3"><div><h2 className="font-bold">Pedido #{pedido.id} {pedido.cancelado && <span className="text-sm font-medium text-red-700">(cancelado)</span>} {pedido.pagado === true && <span className="ml-1 rounded-full bg-brand-300 px-2 py-0.5 text-xs font-semibold text-brand-950">Pagado</span>}</h2><p className="text-sm text-brand-700">Usuario #{pedido.usuarioId} · {new Date(pedido.fechaAlta).toLocaleString('es-AR')} · {pedido.formaDePago}</p></div><strong>{precio(pedido.total)}</strong></div>
                        <ul className="mt-3 list-inside list-disc text-sm text-brand-800">{pedido.detalles.map((detalle) => <li key={detalle.id}>{detalle.productoNombre} × {detalle.cantidad}</li>)}</ul>
                        {!pedido.cancelado && (
                            <div className="mt-4 flex flex-wrap gap-3">
                                <button type="button" onClick={() => setPedidoACoordinar(pedido)} className="rounded bg-brand-800 px-4 py-2 font-semibold text-white transition hover:bg-brand-700">Coordinar pago</button>
                                {/* Sin endpoint todavía: el botón queda deshabilitado y no se simula el cambio (ver pedidoService.ts). */}
                                <span className="flex flex-wrap items-center gap-2">
                                    <button
                                        type="button"
                                        disabled
                                        title={pedido.pagado === true ? 'El pedido ya está pagado' : 'Pendiente de backend: todavía no se puede guardar el pago'}
                                        aria-describedby={`pagado-aviso-${pedido.id}`}
                                        className="cursor-not-allowed rounded bg-brand-100 px-4 py-2 font-semibold text-brand-950 opacity-60"
                                    >
                                        Marcar como pagado
                                    </button>
                                    <span id={`pagado-aviso-${pedido.id}`} className="text-xs text-brand-700">
                                        {pedido.pagado === true ? 'Ya está pagado' : 'Pendiente de backend'}
                                    </span>
                                </span>
                                <button type="button" onClick={() => void cancelar(pedido)} className="rounded bg-red-100 px-4 py-2 font-semibold text-red-800">Cancelar pedido</button>
                            </div>
                        )}
                    </li>
                ))}</ul>
            </section>
            {pedidoACoordinar && (
                <ModalCoordinarPago
                    pedido={pedidoACoordinar}
                    cliente={clientes.get(pedidoACoordinar.usuarioId)}
                    errorClientes={errorClientes}
                    onCerrar={() => setPedidoACoordinar(null)}
                />
            )}
            <PiePagina />
        </main>
    )
}

export default AdminPedidos
