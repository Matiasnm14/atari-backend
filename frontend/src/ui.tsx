import type { FichaSala, Franja } from './api'

const zona = 'America/La_Paz'
const formatoFecha = new Intl.DateTimeFormat('sv-SE', { timeZone: zona })
const formatoHora = new Intl.DateTimeFormat('es-BO', {
  timeZone: zona, hour: '2-digit', minute: '2-digit', hourCycle: 'h23',
})
const formatoFechaHora = new Intl.DateTimeFormat('es-BO', {
  timeZone: zona, dateStyle: 'short', timeStyle: 'short',
})
const formatoCampo = new Intl.DateTimeFormat('sv-SE', {
  timeZone: zona, dateStyle: 'short', timeStyle: 'short', hourCycle: 'h23',
})

export const hoyBolivia = () => formatoFecha.format(new Date())
export const fechaBolivia = (valor: string) => formatoFecha.format(new Date(valor))
export const horaBolivia = (valor: string) => formatoHora.format(new Date(valor))
export const fechaHoraBolivia = (valor: string) => formatoFechaHora.format(new Date(valor))
export const fechaHoraCampo = (valor: string) => formatoCampo.format(new Date(valor)).replace(' ', 'T')
export const conHoraBolivia = (valor: string) => `${valor.length === 16 ? `${valor}:00` : valor}-04:00`

export const fechaNumerica = (fecha: string) => fecha.split('-').reverse().join('/')

export function rangoHoras(franja: Pick<Franja, 'inicio' | 'fin'>, fecha: string) {
  const fin = new Date(franja.fin)
  const horaFin = formatoFecha.format(fin) === fecha ? formatoHora.format(fin) : '24:00'
  return `${horaBolivia(franja.inicio)} – ${horaFin}`
}

export function capacidadSala(capacidad: number) {
  return `${capacidad} ${capacidad === 1 ? 'persona' : 'personas'}`
}

export function textoEquipamiento(ficha: FichaSala) {
  return ficha.equipamiento.length
    ? ficha.equipamiento.map(({ nombre, cantidad }) => cantidad > 1 ? `${nombre} × ${cantidad}` : nombre).join(', ')
    : 'Sin equipamiento'
}

const etiquetas = { LIBRE: 'Libre', OCUPADA: 'Ocupada', NO_HABILITADA: 'No disponible' }

export function EstadoFranja({ estado }: { estado: Franja['estado'] }) {
  return <strong className={`estado ${estado.toLowerCase()}`}>{etiquetas[estado]}</strong>
}

export function ErrorConsulta({ error, reintentar }: { error: string; reintentar: () => void }) {
  return (
    <div className="error">
      <p role="alert">{error}</p>
      <button type="button" className="secundario" onClick={reintentar}>Reintentar</button>
    </div>
  )
}
