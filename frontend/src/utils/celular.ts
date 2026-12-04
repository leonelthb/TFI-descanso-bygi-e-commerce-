// Formato guardado: +54 seguido de 10 u 11 dígitos, sin 0 ni 9 al inicio. Es el mismo que valida el backend.
export const FORMATO_CELULAR = /^\+54[1-8]\d{9,10}$/

type CelularNormalizado = { valor: string; error: '' } | { valor: ''; error: string }

const rechazarCelular = (mensaje: string): CelularNormalizado => ({ valor: '', error: mensaje })

// Convierte lo que escribió el cliente al formato guardado: "+54" seguido de 10 u 11 dígitos, sin el 9 móvil
// (ej.: +543541607055). Pasos: quita espacios, guiones y paréntesis; quita un 0 inicial; quita el 15 que sigue
// al código de área. El 9 solo se agrega al armar el enlace de WhatsApp en el panel de administración.
export const normalizarCelular = (entrada: string, obligatorio = false): CelularNormalizado => {
    const texto = entrada.trim().replace(/^\+54[\s-]*/, '')
    if (!entrada.trim() && !obligatorio) return { valor: '', error: '' }
    if (!texto) return rechazarCelular('Ingresá tu número de celular para que podamos coordinar el pago.')
    if (/[^\d\s\-()]/.test(texto)) return rechazarCelular('El celular solo puede tener números, espacios, guiones y paréntesis.')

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
