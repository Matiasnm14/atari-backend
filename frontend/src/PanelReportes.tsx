import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { api, mensaje } from './api'
import type { Sala } from './api'
import { SelectorFecha } from './SelectorFecha'
import { ErrorConsulta, fechaNumerica, hoyBolivia } from './ui'

type Filtros = { desde: string; hasta: string; salaId: string }
type Totales = { confirmadas: number; canceladas: number; total: number }
type Reporte = Totales & {
  desde: string; hasta: string; salaId: string | null
  porSala: (Totales & { salaId: string; salaNombre: string })[]
}

const columnas = [['Confirmadas', 'confirmadas'], ['Canceladas', 'canceladas'], ['Total', 'total']] as const
const numeros = new Intl.NumberFormat('es-BO')

function filtrosIniciales(): Filtros {
  const hoy = hoyBolivia()
  const [anio, mes] = hoy.split('-').map(Number)
  const ultimoDia = new Date(Date.UTC(anio, mes, 0)).getUTCDate()
  return { desde: `${hoy.slice(0, 7)}-01`, hasta: `${hoy.slice(0, 7)}-${ultimoDia}`, salaId: '' }
}

export function PanelReportes({ salas }: { salas: Sala[] }) {
  const [filtros, setFiltros] = useState(filtrosIniciales)
  const [consulta, setConsulta] = useState(filtros)
  const [reporte, setReporte] = useState<Reporte | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    const controlador = new AbortController()
    const { signal } = controlador
    const parametros = new URLSearchParams({ desde: consulta.desde, hasta: consulta.hasta })
    if (consulta.salaId) parametros.set('salaId', consulta.salaId)
    void api<Reporte>(`/api/gestion/reportes/reservas?${parametros}`, { signal })
      .then(datos => { if (!signal.aborted) setReporte(datos) })
      .catch(error => { if (!signal.aborted) setError(mensaje(error)) })
    return () => controlador.abort()
  }, [consulta])

  function consultar(filtrosAplicados: Filtros) {
    setError('')
    setReporte(null)
    setConsulta({ ...filtrosAplicados })
  }

  function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    consultar(filtros)
  }

  return <div className="panel-reportes editor-gestion">
    <form className="tarjeta contenido filtros-reporte" onSubmit={enviar} aria-label="Filtrar reporte de reservas">
      <div className="campos">
        <SelectorFecha valor={filtros.desde} fin={filtros.hasta}
          cambiar={(desde, hasta) => setFiltros(actual => ({ ...actual, desde, hasta }))} />
        <div>
          <label htmlFor="sala-reporte">Sala</label>
          <select id="sala-reporte" value={filtros.salaId}
            onChange={evento => setFiltros(actual => ({ ...actual, salaId: evento.target.value }))}>
            <option value="">Todas las salas</option>
            {salas.map(sala => <option key={sala.id} value={sala.id}>{sala.nombre}</option>)}
          </select>
        </div>
        <button type="submit">Consultar reporte</button>
      </div>
    </form>
    {!reporte && !error && <p role="status">Consultando reporte…</p>}
    {error && <ErrorConsulta error={error} reintentar={() => consultar(consulta)} />}
    {reporte && <section aria-label="Resultados del reporte">
      <p className="nota" role="status">
        {fechaNumerica(reporte.desde)}{reporte.hasta !== reporte.desde && ` – ${fechaNumerica(reporte.hasta)}`} ·{' '}
        {reporte.salaId ? salas.find(sala => sala.id === reporte.salaId)?.nombre ?? 'Sala seleccionada' : 'Todas las salas'}
      </p>
      <dl className="totales-reporte" aria-label="Totales del período">
        {columnas.map(([etiqueta, campo]) => <div key={campo} className="tarjeta contenido">
          <dt>{etiqueta}</dt><dd>{numeros.format(reporte[campo])}</dd>
        </div>)}
      </dl>
      <p className="nota">Conteo según la fecha de inicio de la reserva en hora de Bolivia. Ambos días del rango están incluidos.</p>
      {reporte.porSala.length === 0 ? <p>No hay reservas para los filtros seleccionados.</p> : <div className="tabla-contenedor">
        <table className="tabla-salas tabla-reporte" aria-label="Reservas por sala" role="table">
          <thead role="rowgroup"><tr role="row">
            <th scope="col" role="columnheader">Sala</th>
            {columnas.map(([etiqueta, campo]) => <th key={campo} scope="col" role="columnheader">{etiqueta}</th>)}
          </tr></thead>
          <tbody role="rowgroup">
            {reporte.porSala.map(sala => <tr key={sala.salaId} role="row">
              <th scope="row" role="rowheader">{sala.salaNombre}</th>
              {columnas.map(([etiqueta, campo]) => <td key={campo} role="cell">
                <span className="etiqueta-movil" aria-hidden="true">{etiqueta}</span>{numeros.format(sala[campo])}
              </td>)}
            </tr>)}
          </tbody>
        </table>
      </div>}
    </section>}
  </div>
}
