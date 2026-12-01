import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import axios from 'axios'
import Encabezado from '../components/Encabezado'
import PiePagina from '../components/PiePagina'
import { useCarrito } from '../contexts/useCarrito'
import { crearPedido } from '../services/pedidoService'
import { actualizarMiPerfil, obtenerMiPerfil } from '../services/usuarioService'
import type { FormaDePago } from '../types/pedido'

const formatearPrecio = (valor: number) =>
    new Intl.NumberFormat('es-AR', {
        style: 'currency',
        currency: 'ARS',
        minimumFractionDigits: 0,
        maximumFractionDigits: 2,
    }).format(valor)

// Formato guardado: +54 seguido de 10 u 11 dígitos, sin 0 ni 9 al inicio. Es el mismo que valida el backend.
const FORMATO_CELULAR = /^\+54[1-8]\d{9,10}$/

type CelularNormalizado ={ valor: string; error: '' } | { valor: ''; error: string }

const rechazarCelular = (mensaje: string): CelularNormalizado => ({ valor: '', error: mensaje })

// Convierte lo que escribió el cliente al formato guardado: "+54" seguido de 10 u 11 dígitos, sin el 9 móvil
// (ej.: +543541607055). Pasos: quita espacios, guiones y paréntesis; quita un 0 inicial; quita el 15 que sigue
// al código de área. El 9 solo se agrega al armar el enlace de WhatsApp en el panel de administración.
const normalizarCelular = (entrada: string): CelularNormalizado => {
    const texto = entrada.trim()
    if (!texto) return rechazarCelular('Ingresá tu número de celular para que podamos coordinar el pago.')
    if (/[^\d\s\-()+]/.test(texto)) return rechazarCelular('El celular solo puede tener números, espacios, guiones y paréntesis.')

    // Grupos tal como los separó el cliente, ej.: "(03541) 15-607055" → ["03541", "15", "607055"].
    const grupos = texto.split(/[\s\-()+]+/).filter(Boolean)
    if (grupos.length === 0) return rechazarCelular('Ingresá tu número de celular para que podamos coordinar el pago.')
    grupos[0] = grupos[0].replace(/^0/, '')

    // Si el 15 vino como grupo propio después del código de área, se quita ese grupo.
    const posicion15 = grupos.findIndex((grupo, indice) => indice > 0 && grupo === '15' && grupos[0] !== '')
    if (posicion15 > 0) grupos.splice(posicion15, 1)
    let digitos = grupos.join('')

    // Sin separadores, un número con 15 tiene 12 dígitos. Los códigos de área tienen 2, 3 o 4 dígitos:
    // solo quitamos el 15 si aparece en una única posición posible.
    if (posicion15 < 0 && digitos.length === 12) {
        const candidatos = [2, 3, 4].filter((largoArea) => digitos.slice(largoArea, largoArea + 2) === '15')
        if (candidatos.length > 1) return rechazarCelular('No pudimos identificar dónde está el 15. Escribí el número sin el 15, o separando el código de área (por ejemplo: 3541 15 607055).')
        if (candidatos.length === 1) digitos = digitos.slice(0, candidatos[0]) + digitos.slice(candidatos[0] + 2)
    }

    if (digitos.startsWith('54') && digitos.length > 11) return rechazarCelular('No escribas el 54: el prefijo +54 ya está incluido.')
    // Los códigos de área argentinos no empiezan con 9 ni con 0: si aparecen, el cliente escribió el 9 móvil o un 0 de más.
    if (digitos.startsWith('9')) return rechazarCelular('No escribas el 9 de celular: escribí solo el código de área y el número. Ejemplo: 3541 607055.')
    if (digitos.startsWith('0')) return rechazarCelular('Escribí el código de área sin 0. Ejemplo: 3541 607055.')
    if (digitos.length < 10 || digitos.length > 11) return rechazarCelular('El número debe tener 10 u 11 dígitos sin contar el +54: código de área sin 0 y número sin 15. Ejemplo: 3541 607055.')
    return { valor: `+54${digitos}`, error: '' }
}

function Checkout() {
    const { carrito, cargando, total, recargar } = useCarrito()
    const navigate = useNavigate()
    const [formaDePago, setFormaDePago] = useState<FormaDePago>('TRANSFERENCIA')
    const [enviando, setEnviando] = useState(false)
    const [error, setError] = useState('')
    // undefined mientras se consulta el perfil; null o '' si el usuario no tiene celular cargado.
    const [celularGuardado, setCelularGuardado] = useState<string | null | undefined>(undefined)
    const [errorPerfil, setErrorPerfil] = useState('')
    const [celular, setCelular] = useState('')
    const [errorCelular, setErrorCelular] = useState('')

    // El celular no viaja en la sesión, así que lo consultamos al perfil para saber si hay que pedirlo.
    useEffect(() => {
        let vigente = true
        obtenerMiPerfil()
            .then((perfil) => { if (vigente) setCelularGuardado(perfil.celular) })
            .catch(() => { if (vigente) setErrorPerfil('No pudimos verificar tus datos de contacto. Recargá la página para continuar.') })
        return () => { vigente = false }
    }, [])

    const cargandoPerfil = celularGuardado === undefined && !errorPerfil
    // El backend solo confirma pedidos con el celular en formato +54 (RN30). Si el guardado no lo cumple
    // (por ejemplo, uno cargado en el registro con otro formato), lo pedimos de nuevo.
    const celularGuardadoValido = Boolean(celularGuardado && FORMATO_CELULAR.test(celularGuardado))
    const necesitaCelular = celularGuardado !== undefined && !celularGuardadoValido
    const celularAnteriorInvalido = necesitaCelular && Boolean(celularGuardado?.trim())

    // La API usa el carrito autenticado y recalcula el total y el stock; no confiamos en el total del navegador.
    const confirmar = async (event: FormEvent) => {
        event.preventDefault()
        setError('')
        const celularNormalizado = normalizarCelular(celular)
        if (necesitaCelular) {
            setErrorCelular(celularNormalizado.error)
            if (celularNormalizado.error) return
        }
        setEnviando(true)
        try {
            // El celular se guarda antes de crear el pedido para que el administrador pueda contactar al cliente.
            if (necesitaCelular) {
                try {
                    const perfil = await actualizarMiPerfil({ celular: celularNormalizado.valor })
                    setCelularGuardado(perfil.celular)
                } catch {
                    setError('No pudimos guardar tu celular. Revisá el número y volvé a intentar.')
                    return
                }
            }
            const pedido = await crearPedido(formaDePago)
            // La confirmación ya se guardó. Si falla solo la actualización del carrito, igual mostramos el pedido.
            try { await recargar() } catch { /* El pedido ya quedó creado. */ }
            navigate(`/pedido-confirmado/${pedido.id}`)
        } catch (err) {
            // Mostramos el motivo que informa la API (stock insuficiente, celular inválido, etc.) cuando lo hay.
            const detalle: unknown = axios.isAxiosError(err) ? err.response?.data?.detalles?.[0] : undefined
            setError(typeof detalle === 'string' ? detalle : 'No se pudo confirmar el pedido. Revisá el stock y volvé a intentar.')
        } finally {
            setEnviando(false)
        }
    }

    const items = carrito?.items ?? []

    return (
        <main className="flex min-h-screen flex-col bg-brand-100 *:w-full">
            <Encabezado />
            <section className="mx-auto max-w-3xl px-6 py-10">
                <h1 className="text-3xl font-bold text-brand-950">Confirmar pedido</h1>
                {cargando && <p className="mt-4" role="status">Cargando carrito...</p>}
                {!cargando && items.length === 0 && (
                    <div className="mt-6 rounded-xl bg-white p-6 shadow">
                        <p>Tu carrito está vacío.</p>
                        <Link to="/catalogo" className="mt-3 inline-block font-semibold text-brand-800 underline">Volver al catálogo</Link>
                    </div>
                )}
                {!cargando && items.length > 0 && (
                    <form noValidate onSubmit={(event) => void confirmar(event)} className="mt-6 space-y-6 rounded-xl bg-white p-6 shadow">
                        <ul className="divide-y divide-brand-100">
                            {items.map((item) => (
                                <li key={item.id} className="flex justify-between gap-4 py-3">
                                    <span>{item.productoNombre} × {item.cantidad}</span>
                                    <span className="font-semibold">{formatearPrecio(item.subtotal)}</span>
                                </li>
                            ))}
                        </ul>
                        <p className="text-right text-xl font-bold text-brand-950">Total: {formatearPrecio(total)}</p>

                        <label className="block font-semibold text-brand-950">
                            Forma de pago
                            <select
                                value={formaDePago}
                                onChange={(event) => setFormaDePago(event.target.value as FormaDePago)}
                                className="mt-2 block w-full rounded-lg border border-brand-300 bg-white px-4 py-3"
                            >
                                <option value="TRANSFERENCIA">Transferencia</option>
                                <option value="EFECTIVO">Efectivo</option>
                                <option value="TARJETA">Tarjeta</option>
                            </select>
                        </label>

                        {cargandoPerfil && <p className="text-sm text-brand-700" role="status">Verificando tus datos de contacto...</p>}
                        {errorPerfil && <p role="alert" className="rounded-lg bg-red-100 p-3 text-red-800">{errorPerfil}</p>}
                        {necesitaCelular && (
                            <div>
                                <label htmlFor="celular" className="block font-semibold text-brand-950">
                                    Celular <span className="font-normal text-brand-700">(obligatorio)</span>
                                </label>
                                <p id="celular-ayuda" className="mt-1 text-sm text-brand-700">
                                    {celularAnteriorInvalido && `El celular de tu cuenta (${celularGuardado}) no tiene el formato que necesitamos. Escribilo de nuevo. `}
                                    Lo usamos para coordinar el pago por WhatsApp. Escribí el código de área y el número; el +54 ya está incluido. Ejemplo: 3541 607055.
                                </p>
                                <div className="mt-2 flex rounded-lg border border-brand-300 bg-white focus-within:ring-2 focus-within:ring-brand-700">
                                    <span className="flex items-center rounded-l-lg bg-brand-100 px-4 font-semibold text-brand-950" aria-hidden="true">+54</span>
                                    <input
                                        id="celular"
                                        name="celular"
                                        type="tel"
                                        inputMode="tel"
                                        autoComplete="tel-national"
                                        maxLength={30}
                                        required
                                        placeholder="3541 607055"
                                        value={celular}
                                        onChange={(event) => { setCelular(event.target.value); setErrorCelular('') }}
                                        aria-invalid={errorCelular ? true : undefined}
                                        aria-describedby={errorCelular ? 'celular-ayuda celular-error' : 'celular-ayuda'}
                                        className="block w-full rounded-r-lg px-4 py-3 outline-none"
                                    />
                                </div>
                                {errorCelular && <p id="celular-error" role="alert" className="mt-2 text-sm text-red-700">{errorCelular}</p>}
                            </div>
                        )}

                        <p className="text-sm text-brand-700">Al confirmar, el sistema vuelve a verificar el stock y registra tu pedido. El pago no se realiza en esta página: contactá a Descanso by Gi por WhatsApp para coordinar el pago elegido y la entrega. Si seleccionaste transferencia, solicitá los datos para realizarla.</p>
                        {error && <p role="alert" className="rounded-lg bg-red-100 p-3 text-red-800">{error}</p>}
                        <div className="flex flex-col justify-between gap-3 sm:flex-row">
                            <Link to="/carrito" className="rounded-lg bg-brand-100 px-5 py-3 text-center font-semibold text-brand-950">Volver al carrito</Link>
                            <button type="submit" disabled={enviando || cargandoPerfil || Boolean(errorPerfil)}className="rounded-lg bg-brand-800 px-6 py-3 font-semibold text-white hover:bg-brand-700 disabled:opacity-60">
                                {enviando ? 'Confirmando...' : 'Confirmar pedido'}
                            </button>
                        </div>
                    </form>
                )}
            </section>
            <PiePagina />
        </main>
    )
}

export default Checkout
