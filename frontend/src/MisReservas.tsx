import { useEffect, useRef, useState } from 'react'
import { api, mensaje } from './api'
import type { Constancia } from './api'
import { ConstanciaReserva, EstadoReserva } from './ConstanciaReserva'
import { ErrorConsulta, fechaBolivia, fechaNumerica, rangoHoras } from './ui'

export function MisReservas() {
  const [reservas, setReservas] = useState<Constancia[] | null>(null)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  const [reservaId, setReservaId] = useState('')
  const ultimaReserva = useRef('')
  const botonUltimaReserva = useRef<HTMLButtonElement>(null)
  const volver = useRef<HTMLButtonElement>(null)

  useEffect(() => {
    const controlador = new AbortController()
    void api<Constancia[]>('/api/reservas', { signal: controlador.signal })
      .then(datos => { if (!controlador.signal.aborted) setReservas(datos) })
      .catch(error => { if (!controlador.signal.aborted) setError(mensaje(error)) })
    return () => controlador.abort()
  }, [revision])

  useEffect(() => {
    if (reservaId) volver.current?.focus()
    else if (ultimaReserva.current) botonUltimaReserva.current?.focus()
  }, [reservaId])

  return (
    <main id="contenido-principal" tabIndex={-1} className="mis-reservas">
      <h1>Mis reservas</h1>
      {reservaId ? (
        <>
          <button type="button" className="secundario volver-reservas" ref={volver} onClick={() => setReservaId('')}>
            ← Volver a mis reservas
          </button>
          <ConstanciaReserva key={reservaId} reservaId={reservaId} />
        </>
      ) : (
        <>
          {!reservas && !error && <p role="status">Cargando reservas…</p>}
          {error && <ErrorConsulta error={error} reintentar={() => {
            setError('')
            setRevision(actual => actual + 1)
          }} />}
          {reservas?.length === 0 && <p role="status">Aún no tienes reservas.</p>}
          {!!reservas?.length && (
            <ul className="lista-reservas" role="list">
              {reservas.map(reserva => {
                const fecha = fechaBolivia(reserva.inicio)
                return (
                  <li key={reserva.id} className="tarjeta contenido fila">
                    <div className="resumen-reserva">
                      <h2>{reserva.salaNombre}</h2>
                      <p className="nota">
                        <time dateTime={fecha}>{fechaNumerica(fecha)}</time> · {rangoHoras(reserva, fecha)}
                      </p>
                      <EstadoReserva estado={reserva.estado} />
                    </div>
                    <button type="button" className="secundario"
                      aria-label={`Ver constancia de ${reserva.salaNombre} del ${fechaNumerica(fecha)} a las ${rangoHoras(reserva, fecha)}`}
                      ref={ultimaReserva.current === reserva.id ? botonUltimaReserva : undefined}
                      onClick={() => {
                        ultimaReserva.current = reserva.id
                        setReservaId(reserva.id)
                      }}>Ver constancia</button>
                  </li>
                )
              })}
            </ul>
          )}
        </>
      )}
    </main>
  )
}
