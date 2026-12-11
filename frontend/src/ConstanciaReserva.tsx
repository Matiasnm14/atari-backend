import { useEffect, useId, useState } from 'react'
import { api, mensaje } from './api'
import type { Constancia } from './api'
import { ErrorConsulta, fechaBolivia, fechaNumerica, rangoHoras } from './ui'

export function EstadoReserva({ estado, fin }: { estado: Constancia['estado']; fin?: string }) {
  const [ahora, setAhora] = useState(Date.now)
  const final = estado === 'confirmada' && fin ? Date.parse(fin) : NaN
  const finalizada = final <= ahora

  useEffect(() => {
    if (!Number.isFinite(final) || finalizada) return
    const demora = Math.max(0, Math.min(final - Date.now(), 2_147_483_647))
    const temporizador = window.setTimeout(() => setAhora(Date.now()), demora)
    return () => window.clearTimeout(temporizador)
  }, [final, finalizada, ahora])

  if (estado === 'cancelada') return <strong className="estado">Cancelada</strong>
  if (finalizada) return <strong className="estado finalizada">Finalizada</strong>
  return <strong className="estado libre">Confirmada</strong>
}

export function ConstanciaReserva({ reservaId, enDisponibilidad = false }: {
  reservaId: string; enDisponibilidad?: boolean
}) {
  const idTitulo = useId()
  const [constancia, setConstancia] = useState<Constancia | null>(null)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  const Titulo = enDisponibilidad ? 'h4' : 'h2'

  useEffect(() => {
    const controlador = new AbortController()
    void api<Constancia>(`/api/reservas/${reservaId}/constancia`, { signal: controlador.signal })
      .then(datos => { if (!controlador.signal.aborted) setConstancia(datos) })
      .catch(error => { if (!controlador.signal.aborted) setError(mensaje(error)) })
    return () => controlador.abort()
  }, [reservaId, revision])

  const fecha = constancia ? fechaBolivia(constancia.inicio) : ''

  return (
    <section className="tarjeta contenido constancia-reserva" aria-labelledby={idTitulo}>
      <header className="fila titulo-seccion">
        <Titulo id={idTitulo}>Constancia de reserva</Titulo>
        {constancia && <EstadoReserva estado={constancia.estado} fin={constancia.fin} />}
      </header>
      {!constancia && !error && <p role="status">Cargando constancia…</p>}
      {error && <ErrorConsulta error={error} reintentar={() => {
        setError('')
        setRevision(actual => actual + 1)
      }} />}
      {constancia && (
        <dl className="datos-constancia">
          <div><dt>Sala</dt><dd>{constancia.salaNombre}</dd></div>
          <div><dt>Fecha</dt><dd><time dateTime={fecha}>{fechaNumerica(fecha)}</time></dd></div>
          <div><dt>Horario de Bolivia</dt><dd>{rangoHoras(constancia, fecha)}</dd></div>
          <div className="codigo-constancia"><dt>Código de constancia</dt><dd><code>{constancia.codigoConstancia}</code></dd></div>
        </dl>
      )}
    </section>
  )
}
