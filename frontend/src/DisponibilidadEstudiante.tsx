import { useEffect, useId, useRef, useState } from 'react'
import { api, ejecutar, ErrorApi, mensaje } from './api'
import type { Constancia, Franja, ReservaConfirmada, Sala } from './api'
import { ConstanciaReserva } from './ConstanciaReserva'
import { ErrorConsulta, EstadoFranja, fechaNumerica, horaBolivia, hoyBolivia, rangoHoras } from './ui'

type ResultadoReserva = { reserva: ReservaConfirmada } | { error: string; tecnico?: boolean; codigoCorrelacion?: string }
type Seleccion = { primera: Franja; fin: string }

function obtenerCanalAyuda(valor?: string) {
  if (!valor) return undefined
  try {
    const enlace = new URL(valor)
    if (['https:', 'http:', 'mailto:'].includes(enlace.protocol)) return enlace.href
  } catch {
    return undefined
  }
}

const canalAyuda = obtenerCanalAyuda(import.meta.env.VITE_ATARI_AYUDA_URL)

function esMismaFranjaLibre(franja: Franja, seleccion: Franja) {
  return franja.estado === 'LIBRE' && franja.inicio === seleccion.inicio && franja.fin === seleccion.fin
}

function finalesDisponibles(franjas: Franja[], primera: Franja, maximoMin: number | null) {
  const indice = franjas.indexOf(primera)
  if (indice < 0) return []
  const limite = maximoMin === null ? Infinity : Date.parse(primera.inicio) + maximoMin * 60_000
  const finales: string[] = []
  let siguienteInicio = primera.inicio
  for (const franja of franjas.slice(indice)) {
    if (franja.estado !== 'LIBRE' || franja.inicio !== siguienteInicio) break
    if (Date.parse(franja.fin) >= limite) {
      finales.push(Date.parse(franja.fin) === limite ? franja.fin : new Date(limite).toISOString())
      break
    }
    finales.push(franja.fin)
    siguienteInicio = franja.fin
  }
  return finales
}

function duracionVisible(inicio: string, fin: string) {
  const total = Math.round((Date.parse(fin) - Date.parse(inicio)) / 60_000)
  const horas = Math.floor(total / 60)
  const minutos = total % 60
  if (!horas) return `${minutos} min`
  return minutos ? `${horas} h ${minutos} min` : `${horas} h`
}

export function DisponibilidadEstudiante({
  sala, fecha, puedeReservar, actualizarFicha, confirmando, cambiarConfirmando, revocarHabilitacion, modificacion,
}: {
  sala: Sala; fecha: string; puedeReservar: boolean; actualizarFicha?: () => void
  confirmando: boolean; cambiarConfirmando: (valor: boolean) => void; revocarHabilitacion: () => void
  modificacion?: { original: Constancia; guardado: () => void }
}) {
  const id = useId()
  const salaId = sala.id
  const reservaId = modificacion?.original.id
  const [franjas, setFranjas] = useState<Franja[] | null>(null)
  const [duracionMaximaMin, setDuracionMaximaMin] = useState<number | null>(null)
  const [error, setError] = useState('')
  const [seleccion, setSeleccion] = useState<Seleccion | null>(null)
  const [revision, setRevision] = useState(0)
  const [resultado, setResultado] = useState<ResultadoReserva | null>(null)
  const aviso = useRef<HTMLDivElement>(null)
  const fechaValida = fecha !== '' && fecha >= hoyBolivia()
  const franjaElegida = seleccion && franjas?.find(franja => esMismaFranjaLibre(franja, seleccion.primera))
  const finales = franjas && franjaElegida ? finalesDisponibles(franjas, franjaElegida, duracionMaximaMin) : []
  const sinCambios = modificacion?.original.salaId === salaId && !!seleccion
    && Date.parse(modificacion.original.inicio) === Date.parse(seleccion.primera.inicio)
    && Date.parse(modificacion.original.fin) === Date.parse(seleccion.fin)

  useEffect(() => {
    if (!fechaValida) return
    const controlador = new AbortController()
    const ruta = reservaId ? `/api/reservas/${reservaId}/disponibilidad` : `/api/salas/${salaId}/disponibilidad`
    const parametros = new URLSearchParams(reservaId ? { fecha, salaId } : { fecha, porBloques: 'true' })
    void api<{ franjas: Franja[]; duracionMaximaMin: number | null }>(`${ruta}?${parametros}`, {
      signal: controlador.signal,
    }).then(datos => {
      if (controlador.signal.aborted) return
      const maxima = datos.duracionMaximaMin ?? null
      setFranjas(datos.franjas)
      setDuracionMaximaMin(maxima)
      setSeleccion(valor => {
        const primera = valor && datos.franjas.find(franja => esMismaFranjaLibre(franja, valor.primera))
        return valor && primera && finalesDisponibles(datos.franjas, primera, maxima).includes(valor.fin)
          ? { primera, fin: valor.fin } : null
      })
    }).catch(error => {
      if (!controlador.signal.aborted) setError(mensaje(error))
    })
    return () => controlador.abort()
  }, [salaId, fecha, fechaValida, revision, reservaId])

  useEffect(() => {
    if (resultado) aviso.current?.focus()
  }, [resultado])

  function actualizar() {
    setError('')
    setFranjas(null)
    setRevision(actual => actual + 1)
  }

  async function confirmar() {
    if (!franjaElegida || !seleccion || !puedeReservar || confirmando || sinCambios) return
    cambiarConfirmando(true)
    setResultado(null)
    try {
      const { inicio } = franjaElegida
      const reserva = await ejecutar<ReservaConfirmada>({
        metodo: reservaId ? 'PATCH' : 'POST', ruta: reservaId ? `/api/reservas/${reservaId}` : '/api/reservas',
        datos: { salaId, inicio, fin: seleccion.fin },
      })
      if (modificacion) {
        modificacion.guardado()
        return
      }
      setResultado({ reserva })
      setSeleccion(null)
      actualizar()
    } catch (error) {
      if (error instanceof ErrorApi && error.estado < 500) {
        const codigo = error.problema.codigo
        const solapada = codigo === 'RESERVA_SOLAPADA'
        setResultado({ error: solapada ? 'El horario acaba de ocuparse. Elige otro.' : mensaje(error) })
        if (codigo === 'ESTUDIANTE_NO_HABILITADO') {
          revocarHabilitacion()
          setSeleccion(null)
        }
        if (solapada || codigo === 'SALA_NO_DISPONIBLE' || codigo === 'FECHA_NO_PERMITIDA') {
          setSeleccion(null)
          actualizar()
        }
        if (codigo === 'DURACION_MAXIMA_EXCEDIDA') actualizar()
      } else {
        const problema = error instanceof ErrorApi ? error.problema : undefined
        const guardadoFallido = problema?.codigo === 'GUARDADO_RESERVA_FALLIDO'
        setResultado({
          error: reservaId ? 'No se pudo comprobar si la reserva se modificó.' : guardadoFallido
            ? 'No se pudo completar la confirmación de la reserva.'
            : 'No se pudo comprobar si la reserva se guardó.',
          tecnico: true,
          codigoCorrelacion: problema?.codigoCorrelacion,
        })
        setSeleccion(null)
        actualizar()
      }
    } finally {
      cambiarConfirmando(false)
    }
  }

  return (
    <section className="disponibilidad-estudiante" aria-labelledby={`${id}-titulo`}>
      <div className="fila titulo-seccion">
        <div>
          <h3 id={`${id}-titulo`}>Horarios</h3>
          <span className="nota">Inicio · Hora de Bolivia</span>
        </div>
        <button type="button" className="secundario" disabled={confirmando || (fechaValida && !franjas && !error)}
          onClick={() => { actualizar(); actualizarFicha?.() }}>Actualizar</button>
      </div>
      {!fechaValida && <p role={fecha ? 'alert' : 'status'}>
        {fecha ? 'Selecciona hoy o una fecha posterior.' : 'Selecciona una fecha para consultar los horarios.'}
      </p>}
      {fechaValida && !franjas && !error && <p role="status">Consultando horarios…</p>}
      {error && <ErrorConsulta error={error} reintentar={actualizar} />}
      {!puedeReservar && <p className="nota">Tu cuenta puede consultar horarios. Necesitas habilitación para reservar.</p>}
      {resultado && (
        'reserva' in resultado ? (
          <>
            <div className="exito" role="status" tabIndex={-1} ref={aviso}><strong>Reserva confirmada</strong></div>
            <ConstanciaReserva key={resultado.reserva.id} reservaId={resultado.reserva.id} enDisponibilidad />
          </>
        ) : (
          <div className="error" role="alert" tabIndex={-1} ref={aviso}>
            {resultado.error}
            {resultado.tecnico && (
              <div className="ayuda-reserva">
                <p>Consulta <strong>Mis reservas</strong> antes de volver a intentarlo.</p>
                {resultado.codigoCorrelacion && <p>Referencia de soporte <code>{resultado.codigoCorrelacion}</code></p>}
                {canalAyuda && <a href={canalAyuda} target="_blank" rel="noreferrer">Pedir ayuda</a>}
              </div>
            )}
          </div>
        )
      )}
      {franjas && (
        <>
          <ul className="franjas-estudiante" role="list" aria-label="Franjas de la sala">
            {franjas.map(franja => {
              const inicio = <time className="hora-franja" dateTime={franja.inicio}>{horaBolivia(franja.inicio)}</time>
              return (
                <li key={franja.inicio}>
                  {franja.estado === 'LIBRE' && puedeReservar ? (
                    <button type="button" className="franja seleccionable" aria-pressed={franja === franjaElegida}
                      disabled={confirmando} onClick={() => {
                        setSeleccion({ primera: franja, fin: franja.fin })
                        setResultado(null)
                      }}>
                      <span className="indicador-seleccion" aria-hidden="true" />
                      {inicio}
                      <EstadoFranja estado={franja.estado} />
                    </button>
                  ) : (
                    <div className="franja">
                      {inicio}
                      <EstadoFranja estado={franja.estado} />
                    </div>
                  )}
                </li>
              )
            })}
          </ul>
          {!franjas.some(franja => franja.estado === 'LIBRE') && <p role="status">Sin franjas libres para esta fecha.</p>}
          {franjaElegida && seleccion && puedeReservar && (
            <section className="tarjeta revision-reserva" aria-label="Revisión de reserva">
              <div aria-live="polite">
                <strong>{sala.nombre}</strong>
                <p className="nota">{fechaNumerica(fecha)} · {rangoHoras({ inicio: franjaElegida.inicio, fin: seleccion.fin }, fecha)}</p>
              </div>
              {finales.length > 1 && (
                <label>Duración
                  <select value={seleccion.fin} disabled={confirmando}
                    onChange={evento => {
                      setSeleccion({ primera: franjaElegida, fin: evento.target.value })
                      setResultado(null)
                    }}>
                    {finales.map(fin => (
                      <option key={fin} value={fin}>{duracionVisible(franjaElegida.inicio, fin)}</option>
                    ))}
                  </select>
                </label>
              )}
              {sinCambios && <p className="nota">Ese es el horario actual. Elige otro para guardar el cambio.</p>}
              <button type="button" disabled={confirmando || sinCambios} onClick={() => void confirmar()}>
                {reservaId ? (confirmando ? 'Guardando…' : 'Guardar cambios')
                  : (confirmando ? 'Confirmando…' : 'Confirmar reserva')}
              </button>
            </section>
          )}
        </>
      )}
    </section>
  )
}
