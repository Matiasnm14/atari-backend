import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { api, ejecutar, mensaje } from './api'
import type { Constancia, ReservasGestion, Sala } from './api'
import { EstadoReserva } from './ConstanciaReserva'
import { conHoraBolivia, ErrorConsulta, fechaBolivia, fechaHoraBolivia, fechaNumerica, horaBolivia, rangoHoras } from './ui'

const ruta = '/api/gestion/reservas'
const nombreAccion = { confirmacion: 'Confirmación', modificacion: 'Reprogramación', cancelacion: 'Cancelación' }
type Accion = 'reprogramar' | 'cancelar'
type Estado = Partial<Pick<Constancia, 'salaId' | 'inicio' | 'fin' | 'estado'>>
type Evento = {
  id: string; actorId: string; codigoActor: string; fecha: string; accion: keyof typeof nombreAccion
  motivo: string | null; antes: Estado | null; despues: Estado
}

export function PanelReservasGestion({ salas, ocupado, cambiarOcupado }: {
  salas: Sala[]; ocupado: boolean; cambiarOcupado: (valor: boolean) => void
}) {
  const [filtros, setFiltros] = useState('')
  const [revision, setRevision] = useState(0)
  const [reservas, setReservas] = useState<ReservasGestion[] | null>(null)
  const [error, setError] = useState('')
  const [seleccion, setSeleccion] = useState('')

  useEffect(() => {
    const controlador = new AbortController()
    const { signal } = controlador
    void api<ReservasGestion[]>(`${ruta}?${filtros}`, { signal }).then(datos => {
      if (!signal.aborted) setReservas(datos)
    }).catch(error => { if (!signal.aborted) setError(mensaje(error)) })
    return () => controlador.abort()
  }, [filtros, revision])

  function recargar() {
    setError('')
    setReservas(null)
    setRevision(valor => valor + 1)
  }

  function buscar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    const parametros = new URLSearchParams()
    for (const [campo, valor] of new FormData(evento.currentTarget)) {
      if (typeof valor === 'string' && valor) parametros.set(campo, valor)
    }
    setFiltros(parametros.toString())
    recargar()
  }

  return <>
    <div hidden={!!seleccion}>
      <form className="tarjeta contenido editor-gestion" onSubmit={buscar} aria-label="Filtrar reservas">
        <div className="campos">
          <div><label htmlFor="filtro-sala-reserva">Sala</label>
            <select name="salaId" id="filtro-sala-reserva">
              <option value="">Todas las salas</option>
              {salas.map(sala => <option key={sala.id} value={sala.id}>{sala.nombre}</option>)}
            </select>
          </div>
          <label>Fecha<input type="date" name="fecha" /></label>
          <div><label htmlFor="filtro-estado-reserva">Estado</label>
            <select name="estado" id="filtro-estado-reserva">
              <option value="">Todos los estados</option>
              <option value="confirmada">Confirmadas y finalizadas</option>
              <option value="cancelada">Canceladas</option>
            </select>
          </div>
        </div>
        <button>Buscar reservas</button>
      </form>
      {!reservas && !error && <p role="status">Consultando reservas…</p>}
      {error && <ErrorConsulta error={error} reintentar={recargar} />}
      {reservas?.length === 0 && <p role="status">No hay reservas con esos filtros.</p>}
      {!!reservas?.length && <ul className="lista-reservas reservas-gestion" role="list">
        {reservas.map(reserva => <li key={reserva.id} className="tarjeta contenido fila">
          <div className="resumen-reserva">
            <h3>{reserva.salaNombre}</h3>
            <p className="nota"><FranjaReserva reserva={reserva} /> · {reserva.codigoEstudiante}</p>
            <EstadoReserva estado={reserva.estado} fin={reserva.fin} />
          </div>
          <button type="button" className="secundario" onClick={() => setSeleccion(reserva.id)}>Ver detalle</button>
        </li>)}
      </ul>}
    </div>
    {seleccion && <DetalleReserva key={seleccion} id={seleccion} salas={salas} ocupado={ocupado} cambiarOcupado={cambiarOcupado}
      volver={() => setSeleccion('')} recargarListado={recargar} />}
  </>
}

function DetalleReserva({ id, salas, ocupado, cambiarOcupado, volver, recargarListado }: {
  id: string; salas: Sala[]; ocupado: boolean; cambiarOcupado: (valor: boolean) => void
  volver: () => void; recargarListado: () => void
}) {
  const [detalle, setDetalle] = useState<{ reserva: ReservasGestion; historial: Evento[] } | null>(null)
  const [accion, setAccion] = useState<Accion | null>(null)
  const [revision, setRevision] = useState(0)
  const [error, setError] = useState('')
  const [errorAccion, setErrorAccion] = useState('')
  const [aviso, setAviso] = useState('')
  const titulo = useRef<HTMLHeadingElement>(null)
  const motivo = useRef<HTMLTextAreaElement>(null)

  useEffect(() => { titulo.current?.focus() }, [])
  useEffect(() => { if (accion) motivo.current?.focus() }, [accion])

  useEffect(() => {
    const controlador = new AbortController()
    const { signal } = controlador
    void Promise.all([api<ReservasGestion>(`${ruta}/${id}`, { signal }), api<Evento[]>(`${ruta}/${id}/historial`, { signal })])
      .then(([reserva, historial]) => { if (!signal.aborted) setDetalle({ reserva, historial }) })
      .catch(error => { if (!signal.aborted) setError(mensaje(error)) })
    return () => controlador.abort()
  }, [id, revision])

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    if (!accion || ocupado) return
    const campos = new FormData(evento.currentTarget)
    const justificacion = String(campos.get('motivo') ?? '').trim()
    if (!justificacion) {
      setErrorAccion('Escribe el motivo de la intervención.')
      motivo.current?.focus()
      return
    }
    cambiarOcupado(true)
    setErrorAccion('')
    try {
      if (accion === 'cancelar') {
        await ejecutar({ metodo: 'POST', ruta: `${ruta}/${id}/cancelacion`, datos: { motivo: justificacion } })
      } else {
        const fecha = campos.get('fecha')
        await ejecutar({ metodo: 'PATCH', ruta: `${ruta}/${id}`, datos: {
          salaId: campos.get('salaId'), motivo: justificacion,
          inicio: conHoraBolivia(`${fecha}T${campos.get('inicio')}`), fin: conHoraBolivia(`${fecha}T${campos.get('fin')}`),
        } })
      }
      setAviso(accion === 'cancelar' ? 'Reserva cancelada.' : 'Reserva reprogramada.')
      setAccion(null)
      setError('')
      setDetalle(null)
      setRevision(valor => valor + 1)
      recargarListado()
      titulo.current?.focus()
    } catch (error) {
      setErrorAccion(mensaje(error))
    } finally {
      cambiarOcupado(false)
    }
  }

  const reserva = detalle?.reserva
  const intervenir = reserva?.estado === 'confirmada' && Date.parse(reserva.inicio) > Date.now()
  return <section className="tarjeta contenido editor-gestion" aria-labelledby="detalle-reserva-gestion">
    <button type="button" className="secundario volver-reservas" disabled={ocupado} onClick={volver}>← Volver a reservas</button>
    <h3 ref={titulo} id="detalle-reserva-gestion" tabIndex={-1}>Detalle de reserva</h3>
    {aviso && <p className="exito" role="status">{aviso}</p>}
    {error && <ErrorConsulta error={error} reintentar={() => { setError(''); setRevision(valor => valor + 1) }} />}
    {!detalle && !error && <p role="status">Consultando detalle…</p>}
    {detalle && reserva && <>
      <dl className="datos-constancia">
        <div><dt>Sala</dt><dd>{reserva.salaNombre}</dd></div>
        <div><dt>Fecha y horario</dt><dd><FranjaReserva reserva={reserva} /></dd></div>
        <div><dt>Estudiante</dt><dd>{reserva.codigoEstudiante}</dd></div>
        <div><dt>Estado</dt><dd><EstadoReserva estado={reserva.estado} fin={reserva.fin} /></dd></div>
        {reserva.canceladaEn && <div><dt>Cancelada el</dt><dd>{fechaHoraBolivia(reserva.canceladaEn)}</dd></div>}
        <div className="codigo-constancia"><dt>Código de constancia</dt><dd><code>{reserva.codigoConstancia}</code></dd></div>
      </dl>
      {intervenir && !accion && <div className="fila acciones-gestion-reserva">
        <button type="button" className="secundario" onClick={() => { setAviso(''); setAccion('reprogramar') }}>Reprogramar</button>
        <button type="button" className="secundario" onClick={() => { setAviso(''); setAccion('cancelar') }}>Cancelar reserva</button>
      </div>}
      {accion && <form key={accion} className="acciones-gestion-reserva" onSubmit={guardar}>
        <fieldset disabled={ocupado}>
          <h4>{accion === 'cancelar' ? 'Cancelar reserva' : 'Reprogramar reserva'}</h4>
          {accion === 'reprogramar' && <div className="campos">
            <div><label htmlFor="destino-reserva">Sala</label>
              <select name="salaId" id="destino-reserva" defaultValue={reserva.salaId} required>
                {salas.map(sala => <option key={sala.id} value={sala.id} disabled={!sala.habilitada}>{sala.nombre}</option>)}
              </select>
            </div>
            <label>Fecha<input type="date" name="fecha" defaultValue={fechaBolivia(reserva.inicio)} required /></label>
            <label>Inicio<input type="time" name="inicio" defaultValue={horaBolivia(reserva.inicio)} required /></label>
            <label>Fin<input type="time" name="fin" defaultValue={horaBolivia(reserva.fin)} required /></label>
          </div>}
          <label>Motivo<textarea name="motivo" ref={motivo} required maxLength={250} rows={3} /></label>
          {errorAccion && <p className="error" role="alert">{errorAccion}</p>}
          <div className="fila acciones-gestion-reserva">
            <button>{accion === 'cancelar' ? 'Confirmar cancelación' : 'Guardar reprogramación'}</button>
            <button type="button" className="secundario" onClick={() => { setAccion(null); setErrorAccion(''); titulo.current?.focus() }}>
              Volver al detalle
            </button>
          </div>
        </fieldset>
      </form>}
      <section className="bitacora-reserva" aria-label="Historial de la reserva">
        <h4>Historial de la reserva</h4>
        {!detalle.historial.length ? <p className="nota">Sin cambios registrados.</p> : <ol role="list" className="eventos-reserva">
          {detalle.historial.map(evento => <li key={evento.id}>
            <div className="fila"><strong>{nombreAccion[evento.accion]}</strong>
              <span className="nota">{evento.codigoActor ?? evento.actorId} · <time dateTime={evento.fecha}>{fechaHoraBolivia(evento.fecha)}</time></span>
            </div>
            {evento.motivo && <p>{evento.motivo}</p>}
            <dl className="datos-constancia">
              {evento.antes && <div><dt>Antes</dt><dd><EstadoEvento estado={evento.antes} salas={salas} /></dd></div>}
              <div><dt>Después</dt><dd><EstadoEvento estado={evento.despues} salas={salas} /></dd></div>
            </dl>
          </li>)}
        </ol>}
      </section>
    </>}
  </section>
}

function FranjaReserva({ reserva }: { reserva: Pick<Constancia, 'inicio' | 'fin'> }) {
  const fecha = fechaBolivia(reserva.inicio)
  return <><time dateTime={fecha}>{fechaNumerica(fecha)}</time> · {rangoHoras(reserva, fecha)}</>
}

function EstadoEvento({ estado, salas }: { estado: Estado; salas: Sala[] }) {
  const sala = salas.find(sala => sala.id === estado.salaId)?.nombre ?? estado.salaId
  return <>
    {estado.estado && <EstadoReserva estado={estado.estado} />}
    {sala && <div>{sala}</div>}
    {estado.inicio && estado.fin && <FranjaReserva reserva={{ inicio: estado.inicio, fin: estado.fin }} />}
  </>
}
