export type Sesion = {
  usuarioId: string; nombreCompleto: string; esGestor: boolean; puedeReservar: boolean; suspendidoHasta?: string | null
  proximaSuspensionEn?: string | null
}
export type Sala = {
  id: string; codigo: string; nombre: string; ubicacion: string; capacidad: number; habilitada: boolean
}
export type FichaSala = Sala & { equipamiento: (Equipo & { cantidad: number })[] }
export type Horario = { id: string; abre: string; cierra: string } & (
  { diaSemana: number; fechaInicio: null; fechaFin: null } |
  { diaSemana: null; fechaInicio: string; fechaFin: string }
)
export type Cierre = { id: string; inicio: string; fin: string; motivo: string }
export type Equipo = { id: string; nombre: string }
export type Asignacion = { equipamientoId: string; cantidad: number }
export type Franja = { inicio: string; fin: string; estado: 'LIBRE' | 'OCUPADA' | 'NO_HABILITADA' }
export type ReservaConfirmada = { id: string; inicio: string; fin: string; estado: 'confirmada' }
export type Constancia = {
  id: string; codigoConstancia: string; salaId: string; salaNombre: string
  inicio: string; fin: string; estado: 'confirmada' | 'cancelada'
  plazoCancelacionMin: number | null; plazoModificacionMin: number | null
}
export type ReservasGestion = Omit<Constancia, 'plazoCancelacionMin' | 'plazoModificacionMin'> & {
  codigoEstudiante: string; canceladaEn: string | null
}
export type ReservaAfectada = { id: string; salaId: string; inicio: string; fin: string }
export type Accion = {
  metodo: 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  ruta: string
  datos?: Record<string, unknown>
}

export class ErrorApi extends Error {
  constructor(
    readonly estado: number,
    readonly problema: { codigo?: string; detail?: string; codigoCorrelacion?: string; reservasAfectadas?: ReservaAfectada[] },
  ) {
    super(problema.detail || `No se pudo completar la solicitud (${estado}).`)
  }
}

export async function api<T>(ruta: string, opciones?: RequestInit): Promise<T> {
  const respuesta = await fetch(ruta, opciones)
  if (!respuesta.ok) {
    if (respuesta.status === 401 && !ruta.startsWith('/api/auth/')) {
      window.dispatchEvent(new Event('atari:sesion-vencida'))
    }
    const problema = await respuesta.json().catch(() => ({}))
    if (problema.codigo === 'ESTUDIANTE_SUSPENDIDO') window.dispatchEvent(new Event('atari:consultar-sesion'))
    throw new ErrorApi(respuesta.status, problema)
  }
  return respuesta.status === 204 ? undefined as T : await respuesta.json() as T
}

export async function ejecutar<T>(accion: Accion, aceptadas: string[] = []): Promise<T> {
  await api('/api/auth/csrf')
  const token = document.cookie.split('; ').find(cookie => cookie.startsWith('XSRF-TOKEN='))?.slice(11)
  if (!token) {
    throw new Error('No se pudo obtener la protección de sesión. Recarga la página.')
  }
  const url = new URL(accion.ruta, window.location.origin)
  for (const id of aceptadas) {
    url.searchParams.append('reservasAceptadas', id)
  }
  return api<T>(url.pathname + url.search, {
    method: accion.metodo,
    headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': decodeURIComponent(token) },
    body: accion.datos ? JSON.stringify(accion.datos) : undefined,
  })
}

export function mensaje(error: unknown): string {
  return error instanceof Error ? error.message : 'Ocurrió un error en la solicitud.'
}
