import { useEffect, useRef } from 'react'
import type { FormaDePago, Pedido } from '../types/pedido'
import type { UsuarioResponse } from '../types/usuario'

const precio = (valor: number) => new Intl.NumberFormat('es-AR', { style: 'currency', currency: 'ARS', minimumFractionDigits: 0, maximumFractionDigits: 2 }).format(valor)

const etiquetasFormaDePago: Record<FormaDePago, string> = {
    EFECTIVO: 'Efectivo',
    TARJETA: 'Tarjeta',
    TRANSFERENCIA: 'Transferencia',
}

type CelularNormalizado = { numero: string; aviso: '' } | { numero: null; aviso: string }

const avisoCelularInvalido = 'Revisar celular del cliente en Gestión de usuarios.'

// El checkout guarda "+54" + código de área + número (10 u 11 dígitos), sin el 9 móvil. Para wa.me se arma
// siempre el formato móvil argentino: 549 + código de área + número. El dato guardado no se modifica.
// Si no respeta el formato (no empieza con 54, largo incorrecto, o ya trae el 9 o un 0), avisamos en vez de adivinar.
const numeroParaWhatsApp = (celular: string | null | undefined): CelularNormalizado => {
    const valor = celular?.trim() ?? ''
    if (!valor) return { numero: null, aviso: 'El cliente no tiene un celular cargado. Pedile el dato por otro medio y cargalo en Gestión de usuarios.' }
    const digitos = valor.replace(/[\s\-()+]/g, '')
    if (!/^54[1-8]\d{9,10}$/.test(digitos)) return { numero: null, aviso: `${avisoCelularInvalido} El dato guardado (${valor}) no tiene el formato +54 seguido de 10 u 11 dígitos, sin 0 ni 9 al inicio.` }
    return { numero: `549${digitos.slice(2)}`, aviso: '' }
}

interface Props {
    pedido: Pedido
    cliente: UsuarioResponse | undefined
    errorClientes: boolean
    onCerrar: () => void
}

// Muestra el resumen del pedido y arma un enlace wa.me gratuito; no usa ninguna API de WhatsApp.
function ModalCoordinarPago({ pedido, cliente, errorClientes, onCerrar }: Props) {
    const dialogo = useRef<HTMLDialogElement>(null)

    // showModal deja el foco dentro del diálogo y permite cerrarlo con Escape.
    useEffect(() => {
        const elemento = dialogo.current
        if (elemento && !elemento.open) elemento.showModal()
    }, [])

    const cerrar = () => dialogo.current?.close()

    const { numero, aviso }: CelularNormalizado = errorClientes
        ? { numero: null, aviso: 'No se pudieron cargar los datos de los clientes, así que no podemos mostrar el celular. Recargá la página.' }
        : !cliente
            ? { numero: null, aviso: `No encontramos al usuario #${pedido.usuarioId} entre los usuarios activos (puede estar dado de baja), así que no hay celular para contactarlo.` }
            : numeroParaWhatsApp(cliente.celular)

    const formaDePago = etiquetasFormaDePago[pedido.formaDePago] ?? pedido.formaDePago
    const saludo = cliente ? `Hola ${cliente.nombre}` : 'Hola'
    const mensaje = `${saludo}, te escribimos de Descanso by Gi por tu pedido #${pedido.id}. Total: ${precio(pedido.total)}. Forma de pago: ${formaDePago}. ¿Coordinamos el pago?`
    const enlaceWhatsApp = numero ? `https://wa.me/${numero}?text=${encodeURIComponent(mensaje)}` : ''

    return (
        <dialog
            ref={dialogo}
            onClose={onCerrar}
            aria-labelledby="titulo-coordinar-pago"
            className="m-auto w-[min(32rem,calc(100%-2rem))] rounded-xl bg-white p-6 text-brand-950 shadow-xl backdrop:bg-black/50"
        >
            <h2 id="titulo-coordinar-pago" className="text-2xl font-bold">Coordinar pago · Pedido #{pedido.id}</h2>

            <dl className="mt-4 grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 text-sm">
                <dt className="font-semibold">Usuario</dt>
                <dd>{cliente ? `${cliente.nombre} ${cliente.apellido} (${cliente.mail})` : `Usuario #${pedido.usuarioId}`}</dd>
                <dt className="font-semibold">Forma de pago</dt>
                <dd>{formaDePago}</dd>
                <dt className="font-semibold">Total</dt>
                <dd className="font-bold">{precio(pedido.total)}</dd>
                <dt className="font-semibold">Celular</dt>
                <dd>{cliente?.celular?.trim() || 'Sin celular'}</dd>
            </dl>

            <h3 className="mt-4 font-semibold">Ítems</h3>
            <ul className="mt-1 list-inside list-disc text-sm text-brand-800">
                {pedido.detalles.map((detalle) => <li key={detalle.id}>{detalle.productoNombre} × {detalle.cantidad}</li>)}
            </ul>

            {aviso && <p role="alert" className="mt-4 rounded-lg bg-amber-100 p-3 text-sm text-amber-900">{aviso}</p>}

            <div className="mt-6 flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
                <button type="button" onClick={cerrar} className="rounded-lg bg-brand-100 px-5 py-3 font-semibold text-brand-950 transition hover:bg-brand-300">
                    Cerrar
                </button>
                {numero ? (
                    <a href={enlaceWhatsApp}target="_blank" rel="noopener noreferrer" className="rounded-lg bg-brand-800 px-5 py-3 text-center font-semibold text-white transition hover:bg-brand-700">
                        Abrir WhatsApp
                    </a>
                ) : (
                    <button type="button" disabled className="cursor-not-allowed rounded-lg bg-brand-800 px-5 py-3 font-semibold text-white opacity-50">
                        Abrir WhatsApp
                    </button>
                )}
            </div>
        </dialog>
    )
}

export default ModalCoordinarPago
