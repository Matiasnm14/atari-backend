import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { api, ejecutar, ErrorApi, mensaje } from './api'
import type { Accion, Asignacion, Cierre, Equipo, Franja, Horario, ReservaAfectada, Sala } from './api'

const gestion = '/api/gestion'
const dias = ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo']
const zona = 'America/La_Paz'
const formatoFechaHora = new Intl.DateTimeFormat('es-BO', {
  timeZone: zona, dateStyle: 'short', timeStyle: 'short',
})
const formatoCampo = new Intl.DateTimeFormat('sv-SE', {
  timeZone: zona, dateStyle: 'short', timeStyle: 'short', hourCycle: 'h23',
})
const tabs = ['Datos', 'Horarios', 'Cierres', 'Equipamiento', 'Disponibilidad'] as const
type Tab = typeof tabs[number]
type DatosSala = { salaId: string; horarios: Horario[]; cierres: Cierre[]; equipos: Equipo[]; asignaciones: Asignacion[] }
type Advertencia = { accion: Accion; reservas: ReservaAfectada[] }

const text = (datos: FormData, campo: string) => String(datos.get(campo) ?? '').trim()
const local = (valor: string) => formatoCampo.format(new Date(valor)).replace(' ', 'T')
const bolivia = (valor: string) => formatoFechaHora.format(new Date(valor))
const offset = (valor: string) => `${valor.length === 16 ? `${valor}:00` : valor}-04:00`

export function PanelSalas() {
  const [salas, setSalas] = useState<Sala[]>([])
  const [salaId, setSalaId] = useState('')
  const [tab, setTab] = useState<Tab>('Datos')
  const [detalle, setDetalle] = useState<DatosSala | null>(null)
  const [franjas, setFranjas] = useState<Franja[] | null>(null)
  const [fecha, setFecha] = useState(() => new Intl.DateTimeFormat('sv-SE', { timeZone: zona }).format(new Date()))
  const [revision, setRevision] = useState(0)
  const [horario, setHorario] = useState<Horario | null>(null)
  const [cierre, setCierre] = useState<Cierre | null>(null)
  const [advertencia, setAdvertencia] = useState<Advertencia | null>(null)
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')
  const [aviso, setAviso] = useState('')
  const sala = salas.find(item => item.id === salaId)

  useEffect(() => {
    let vigente = true
    void api<Sala[]>(`${gestion}/salas`).then(lista => {
      if (vigente) {
        setSalas(lista)
        setSalaId(lista[0]?.id ?? '')
      }
    }).catch(error => { if (vigente) setError(mensaje(error)) })
    return () => { vigente = false }
  }, [])

  useEffect(() => {
    if (!salaId) return
    let vigente = true
    const filtro = `?salaId=${salaId}`
    void Promise.all([
      api<Horario[]>(`${gestion}/horarios-sala${filtro}`),
      api<Cierre[]>(`${gestion}/cierres-sala${filtro}`),
      api<Equipo[]>(`${gestion}/equipamientos`),
      api<Asignacion[]>(`${gestion}/salas-equipamientos${filtro}`),
    ]).then(([horarios, cierres, equipos, asignaciones]) => {
      if (vigente) setDetalle({ salaId, horarios, cierres, equipos, asignaciones })
    }).catch(error => { if (vigente) setError(mensaje(error)) })
    return () => { vigente = false }
  }, [salaId, revision])

  useEffect(() => {
    if (!salaId || !fecha || tab !== 'Disponibilidad') return
    let vigente = true
    void api<{ franjas: Franja[] }>(`/api/salas/${salaId}/disponibilidad?fecha=${fecha}`)
      .then(datos => { if (vigente) setFranjas(datos.franjas) })
      .catch(error => { if (vigente) setError(mensaje(error)) })
    return () => { vigente = false }
  }, [salaId, fecha, tab, revision])

  function seleccionar(id: string) {
    setSalaId(id)
    setTab('Datos')
    if (id !== salaId) setDetalle(null)
    setFranjas(null)
    setHorario(null)
    setCierre(null)
    setAdvertencia(null)
    setError('')
    setAviso('')
  }

  async function guardar(accion: Accion, aceptadas: string[] = []) {
    setOcupado(true)
    setError('')
    setAviso('')
    setAdvertencia(null)
    try {
      const resultado = await ejecutar<Sala>(accion, aceptadas)
      if (accion.ruta === `${gestion}/salas` && accion.metodo === 'POST') {
        seleccionar(resultado.id)
      } else if (accion.ruta === `${gestion}/salas/${salaId}` && accion.metodo === 'DELETE') {
        seleccionar('')
      }
      if (accion.ruta.startsWith(`${gestion}/horarios-sala`)) setHorario(null)
      if (accion.ruta.startsWith(`${gestion}/cierres-sala`)) setCierre(null)
      setAviso('Cambio guardado.')
      setFranjas(null)
      setRevision(actual => actual + 1)
      setSalas(await api<Sala[]>(`${gestion}/salas`))
    } catch (error) {
      if (error instanceof ErrorApi && error.problema.codigo === 'RESERVAS_AFECTADAS'
          && error.problema.reservasAfectadas?.length) {
        setAdvertencia({ accion, reservas: error.problema.reservasAfectadas })
      } else {
        setError(mensaje(error))
      }
    } finally {
      setOcupado(false)
    }
  }

  function enviar(evento: FormEvent<HTMLFormElement>, operacion: (datos: FormData) => Accion) {
    evento.preventDefault()
    void guardar(operacion(new FormData(evento.currentTarget)))
  }

  const datos = detalle?.salaId === salaId ? detalle : null

  return (
    <div className="panel">
      <aside className="tarjeta listado">
        <div className="fila titulo-lista">
          <h2>Salas</h2>
          <button className="secundario" disabled={ocupado} onClick={() => seleccionar('')}>Nueva</button>
        </div>
        <ul>
          {salas.map(item => (
            <li key={item.id}>
              <button className="opcion-sala" aria-current={item.id === salaId ? 'true' : undefined}
                disabled={ocupado} onClick={() => seleccionar(item.id)}>
                <strong>{item.nombre}</strong>
                <small>{item.ubicacion} · {item.habilitada ? 'Habilitada' : 'Deshabilitada'}</small>
              </button>
            </li>
          ))}
        </ul>
      </aside>

      <section className="tarjeta contenido">
        <h2>{sala?.nombre ?? 'Nueva sala'}</h2>
        {sala && <nav className="pestanas" aria-label="Secciones de la sala">
          {tabs.map(opcion => (
            <button className="secundario" key={opcion} aria-pressed={tab === opcion}
              onClick={() => {
                if (tab !== opcion) {
                  setTab(opcion)
                  setFranjas(null)
                }
              }}>{opcion}</button>
          ))}
        </nav>}
        {error && <p role="alert" className="error">{error}</p>}
        {aviso && <p role="status">{aviso}</p>}
        {advertencia && <section className="advertencia" role="alert" aria-label="Reservas afectadas">
          <h3>Reservas confirmadas afectadas</h3>
          <ul>
            {advertencia.reservas.map(reserva => (
              <li key={reserva.id}>{bolivia(reserva.inicio)} – {bolivia(reserva.fin)}</li>
            ))}
          </ul>
          <div className="fila">
            <button disabled={ocupado}
              onClick={() => void guardar(advertencia.accion, advertencia.reservas.map(reserva => reserva.id))}>
              Aplicar y conservar reservas
            </button>
            <button className="secundario" onClick={() => setAdvertencia(null)}>Volver</button>
          </div>
        </section>}

        {tab === 'Datos' && (
          <form key={salaId || 'nueva'} onSubmit={evento => enviar(evento, campos => ({
            metodo: sala ? 'PUT' : 'POST',
            ruta: `${gestion}/salas${sala ? `/${sala.id}` : ''}`,
            datos: {
              codigo: text(campos, 'codigo'), nombre: text(campos, 'nombre'), ubicacion: text(campos, 'ubicacion'),
              capacidad: Number(campos.get('capacidad')), habilitada: campos.has('habilitada'),
            },
          }))}>
            <fieldset disabled={ocupado || !!advertencia}>
              <div className="campos">
                <label>Código<input name="codigo" maxLength={30} defaultValue={sala?.codigo} required /></label>
                <label>Nombre<input name="nombre" maxLength={120} defaultValue={sala?.nombre} required /></label>
                <label>Ubicación<input name="ubicacion" maxLength={160} defaultValue={sala?.ubicacion} required /></label>
                <label>Capacidad<input name="capacidad" type="number" min={1} defaultValue={sala?.capacidad ?? 6} required /></label>
              </div>
              <label className="casilla"><input name="habilitada" type="checkbox" defaultChecked={sala?.habilitada ?? true} /> Habilitada</label>
              <div className="fila">
                <button>Guardar sala</button>
                {sala && <button type="button" className="secundario"
                  onClick={() => void guardar({ metodo: 'DELETE', ruta: `${gestion}/salas/${sala.id}` })}>Eliminar</button>}
              </div>
            </fieldset>
          </form>
        )}

        {sala && tab === 'Horarios' && datos && (
          <>
            <ul className="registros">
              {datos.horarios.map(item => <li key={item.id}>
                <span>{dias[item.diaSemana - 1]} · {item.abre.slice(0, 5)}–{item.cierra.slice(0, 5)}</span>
                <button className="secundario" disabled={ocupado || !!advertencia} onClick={() => setHorario(item)}>Editar</button>
              </li>)}
              {!datos.horarios.length && <li>Agrega un horario para habilitar franjas de reserva.</li>}
            </ul>
            <form key={horario?.id ?? 'nuevo-horario'} onSubmit={evento => enviar(evento, campos => ({
              metodo: horario ? 'PUT' : 'POST',
              ruta: `${gestion}/horarios-sala${horario ? `/${horario.id}` : ''}`,
              datos: { salaId, diaSemana: Number(campos.get('diaSemana')), abre: text(campos, 'abre'), cierra: text(campos, 'cierra') },
            }))}>
              <fieldset disabled={ocupado || !!advertencia}>
                <h3>{horario ? 'Editar horario' : 'Nuevo horario'}</h3>
                <p className="nota">Hora de Bolivia</p>
                <div className="campos">
                  <label>Día<select name="diaSemana" defaultValue={horario?.diaSemana ?? 1}>
                    {dias.map((dia, indice) => <option value={indice + 1} key={dia}>{dia}</option>)}
                  </select></label>
                  <label>Abre<input type="time" name="abre" defaultValue={horario?.abre.slice(0, 5)} required /></label>
                  <label>Cierra<input type="time" name="cierra" defaultValue={horario?.cierra.slice(0, 5)} required /></label>
                </div>
                <div className="fila">
                  <button>Guardar horario</button>
                  {horario && <>
                    <button type="button" className="secundario" onClick={() => setHorario(null)}>Nuevo</button>
                    <button type="button" className="secundario" onClick={() => void guardar({
                      metodo: 'DELETE', ruta: `${gestion}/horarios-sala/${horario.id}`,
                    })}>Eliminar</button>
                  </>}
                </div>
              </fieldset>
            </form>
          </>
        )}

        {sala && tab === 'Cierres' && datos && (
          <>
            <ul className="registros">
              {datos.cierres.map(item => <li key={item.id}>
                <span><strong>{item.motivo}</strong><br />{bolivia(item.inicio)} – {bolivia(item.fin)}</span>
                <button className="secundario" disabled={ocupado || !!advertencia} onClick={() => setCierre(item)}>Editar</button>
              </li>)}
              {!datos.cierres.length && <li>Sin cierres programados.</li>}
            </ul>
            <form key={cierre?.id ?? 'nuevo-cierre'} onSubmit={evento => enviar(evento, campos => ({
              metodo: cierre ? 'PUT' : 'POST',
              ruta: `${gestion}/cierres-sala${cierre ? `/${cierre.id}` : ''}`,
              datos: { salaId, inicio: offset(text(campos, 'inicio')), fin: offset(text(campos, 'fin')), motivo: text(campos, 'motivo') },
            }))}>
              <fieldset disabled={ocupado || !!advertencia}>
                <h3>{cierre ? 'Editar cierre' : 'Nuevo cierre'}</h3>
                <p className="nota">Hora de Bolivia</p>
                <div className="campos">
                  <label>Inicio<input type="datetime-local" name="inicio" defaultValue={cierre ? local(cierre.inicio) : undefined} required /></label>
                  <label>Fin<input type="datetime-local" name="fin" defaultValue={cierre ? local(cierre.fin) : undefined} required /></label>
                  <label>Motivo<input name="motivo" maxLength={250} defaultValue={cierre?.motivo} required /></label>
                </div>
                <div className="fila">
                  <button>Guardar cierre</button>
                  {cierre && <>
                    <button type="button" className="secundario" onClick={() => setCierre(null)}>Nuevo</button>
                    <button type="button" className="secundario" onClick={() => void guardar({
                      metodo: 'DELETE', ruta: `${gestion}/cierres-sala/${cierre.id}`,
                    })}>Quitar cierre</button>
                  </>}
                </div>
              </fieldset>
            </form>
          </>
        )}

        {sala && tab === 'Equipamiento' && datos && (
          <EquipamientoSala datos={datos} ocupado={ocupado || !!advertencia} guardar={guardar} />
        )}

        {sala && tab === 'Disponibilidad' && (
          <div>
            <label>Fecha <input type="date" value={fecha} onChange={evento => {
              setFranjas(null)
              setFecha(evento.target.value)
            }} /></label>
            <ul className="registros">
              {franjas?.map(franja => <li key={franja.inicio}>
                <span>{bolivia(franja.inicio)} – {bolivia(franja.fin)}</span>
                <strong className={`estado ${franja.estado.toLowerCase()}`}>
                  {franja.estado === 'LIBRE' ? 'Libre' : franja.estado === 'OCUPADA' ? 'Ocupada' : 'No habilitada'}
                </strong>
              </li>)}
              {fecha && !franjas && !error && <li role="status">Consultando franjas…</li>}
            </ul>
          </div>
        )}
      </section>
    </div>
  )
}

function EquipamientoSala({ datos, ocupado, guardar }: {
  datos: DatosSala; ocupado: boolean; guardar: (accion: Accion) => Promise<void>
}) {
  const [nombre, setNombre] = useState('')
  const rutaAsignaciones = `${gestion}/salas-equipamientos`
  const disponibles = datos.equipos.filter(equipo =>
    !datos.asignaciones.some(asignacion => asignacion.equipamientoId === equipo.id))

  return <>
    {datos.asignaciones.map(asignacion => {
      const equipo = datos.equipos.find(item => item.id === asignacion.equipamientoId)
      const ruta = `${rutaAsignaciones}/${datos.salaId}/${asignacion.equipamientoId}`
      return (
        <form key={`${asignacion.equipamientoId}-${asignacion.cantidad}`} onSubmit={evento => {
          evento.preventDefault()
          const campos = new FormData(evento.currentTarget)
          void guardar({ metodo: 'PUT', ruta, datos: { cantidad: Number(campos.get('cantidad')) } })
        }}>
          <fieldset className="fila" disabled={ocupado}>
            <label>{equipo?.nombre ?? 'Cantidad'}
              <input name="cantidad" type="number" min={1} defaultValue={asignacion.cantidad} required />
            </label>
            <button>Guardar cantidad</button>
            <button type="button" className="secundario" onClick={() => void guardar({ metodo: 'DELETE', ruta })}>Quitar equipo</button>
          </fieldset>
        </form>
      )
    })}
    <form onSubmit={evento => {
      evento.preventDefault()
      const campos = new FormData(evento.currentTarget)
      void guardar({
        metodo: 'POST', ruta: rutaAsignaciones,
        datos: { salaId: datos.salaId, equipamientoId: text(campos, 'equipo'), cantidad: Number(campos.get('cantidad')) },
      })
    }}>
      <fieldset disabled={ocupado || disponibles.length === 0}>
        <h3>Asignar equipo</h3>
        <div className="campos">
          <label>Equipo<select name="equipo" required>
            {disponibles.map(equipo => <option value={equipo.id} key={equipo.id}>{equipo.nombre}</option>)}
          </select></label>
          <label>Cantidad<input name="cantidad" type="number" min={1} defaultValue={1} required /></label>
        </div>
        <button>Asignar a la sala</button>
      </fieldset>
    </form>
    <form onSubmit={evento => {
      evento.preventDefault()
      void guardar({ metodo: 'POST', ruta: `${gestion}/equipamientos`, datos: { nombre: nombre.trim() } })
        .then(() => setNombre(''))
    }}>
      <fieldset className="fila" disabled={ocupado}>
        <label>Nuevo tipo de equipo<input maxLength={100} required value={nombre}
          onChange={evento => setNombre(evento.target.value)} /></label>
        <button>Agregar al catálogo</button>
      </fieldset>
    </form>
  </>
}
