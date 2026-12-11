import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { api, ejecutar, ErrorApi, mensaje } from './api'
import type { Accion, Asignacion, Cierre, Equipo, Franja, Horario, ReservaAfectada, Sala } from './api'
import { PanelPoliticas } from './PanelPoliticas'
import { PanelIncidencias } from './PanelIncidencias'
import { PanelReportes } from './PanelReportes'
import { PanelReservasGestion } from './PanelReservasGestion'
import { SelectorFecha } from './SelectorFecha'
import { conHoraBolivia, ErrorConsulta, EstadoFranja, fechaBolivia, fechaHoraBolivia, fechaNumerica, horaBolivia, hoyBolivia, textoEquipamiento } from './ui'
import { useSalas } from './useSalas'

const gestion = '/api/gestion'
const rutaLoteHorarios = `${gestion}/horarios-sala/lote`
const rutaLoteCierres = `${gestion}/cierres-sala/lote`
const dias = ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo']
const secciones = ['Salas', 'Horarios', 'Cierres', 'Reservas', 'Incidencias', 'Estadísticas de reservas', 'Políticas'] as const
type Seccion = typeof secciones[number]
const tabs = ['Datos', 'Equipamiento', 'Disponibilidad'] as const
type Tab = typeof tabs[number]
type DatosSala = { salaId: string; horarios: Horario[]; cierres: Cierre[]; equipos: Equipo[]; asignaciones: Asignacion[] }
type Advertencia = { accion: Accion; reservas: ReservaAfectada[] }
type CambiosAplicados = { creados: number; existentes: number }

const text = (datos: FormData, campo: string) => String(datos.get(campo) ?? '').trim()
const leerHorario = (datos: FormData) => ({
  ...(datos.has('diaSemana') ? { diaSemana: Number(datos.get('diaSemana')) } : {
    fechaInicio: text(datos, 'fechaInicio'), fechaFin: text(datos, 'fechaFin'),
  }),
  abre: text(datos, 'abre'), cierra: text(datos, 'cierra'),
})
const leerCierre = (datos: FormData) => ({
  inicio: conHoraBolivia(`${text(datos, 'fechaInicio')}T${text(datos, 'horaInicio')}`),
  fin: conHoraBolivia(`${text(datos, 'fechaFin')}T${text(datos, 'horaFin')}`),
  motivo: text(datos, 'motivo'),
})

function vigenciaHorario(horario: Horario) {
  if (horario.diaSemana != null) return `Cada ${dias[horario.diaSemana - 1].toLowerCase()}`
  const inicio = fechaNumerica(horario.fechaInicio)
  return horario.fechaInicio === horario.fechaFin ? inicio : `${inicio} – ${fechaNumerica(horario.fechaFin)}`
}

export function PanelSalas() {
  const [seleccion, setSeleccion] = useState('')
  const [seccion, setSeccion] = useState<Seccion>('Salas')
  const [editorAbierto, setEditorAbierto] = useState(false)
  const [tabSala, setTabSala] = useState<Tab>('Datos')
  const [detalle, setDetalle] = useState<DatosSala | null>(null)
  const [franjas, setFranjas] = useState<Franja[] | null>(null)
  const [fecha, setFecha] = useState(hoyBolivia)
  const [revision, setRevision] = useState(0)
  const [revisionSalas, setRevisionSalas] = useState(0)
  const [horario, setHorario] = useState<Horario | null>(null)
  const [variasSalas, setVariasSalas] = useState(false)
  const [cierre, setCierre] = useState<Cierre | null>(null)
  const [advertencia, setAdvertencia] = useState<Advertencia | null>(null)
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')
  const [errorDetalle, setErrorDetalle] = useState('')
  const [errorFranjas, setErrorFranjas] = useState('')
  const [aviso, setAviso] = useState('')
  const { salas, fichas, error: errorSalas } = useSalas(`${gestion}/salas`, revisionSalas)
  const titulo = useRef<HTMLHeadingElement>(null)
  const tituloAdvertencia = useRef<HTMLHeadingElement>(null)
  const controlAnterior = useRef<HTMLElement | null>(null)
  const enfocarTitulo = useRef(false)
  const tab = seccion === 'Horarios' || seccion === 'Cierres' ? seccion : tabSala
  const salaId = seccion === 'Salas' || salas?.some(item => item.id === seleccion) ? seleccion : salas?.[0]?.id ?? ''
  const sala = salas?.find(item => item.id === salaId)
  const mostrarEditor = !variasSalas && (seccion === 'Horarios' || seccion === 'Cierres' || (seccion === 'Salas' && editorAbierto))

  useEffect(() => {
    if (enfocarTitulo.current) {
      titulo.current?.focus()
      enfocarTitulo.current = false
    }
  }, [seccion, editorAbierto])

  useEffect(() => {
    if (advertencia) tituloAdvertencia.current?.focus()
  }, [advertencia])

  useEffect(() => {
    if (!salaId || !mostrarEditor || tab === 'Datos' || tab === 'Disponibilidad') return
    let vigente = true
    const filtro = `?salaId=${salaId}`
    void Promise.all([
      api<Horario[]>(`${gestion}/horarios-sala${filtro}`),
      api<Cierre[]>(`${gestion}/cierres-sala${filtro}`),
      api<Equipo[]>(`${gestion}/equipamientos`),
      api<Asignacion[]>(`${gestion}/salas-equipamientos${filtro}`),
    ]).then(([horarios, cierres, equipos, asignaciones]) => {
      if (vigente) setDetalle({ salaId, horarios, cierres, equipos, asignaciones })
    }).catch(error => { if (vigente) setErrorDetalle(mensaje(error)) })
    return () => { vigente = false }
  }, [salaId, revision, mostrarEditor, seccion, tab])

  useEffect(() => {
    if (!salaId || !fecha || !mostrarEditor || seccion !== 'Salas' || tab !== 'Disponibilidad') return
    let vigente = true
    void api<{ franjas: Franja[] }>(`/api/salas/${salaId}/disponibilidad?fecha=${fecha}`)
      .then(datos => { if (vigente) setFranjas(datos.franjas) })
      .catch(error => { if (vigente) setErrorFranjas(mensaje(error)) })
    return () => { vigente = false }
  }, [salaId, fecha, tab, revision, mostrarEditor, seccion])

  function limpiarEditor() {
    setDetalle(null)
    setFranjas(null)
    setHorario(null)
    setCierre(null)
    setAdvertencia(null)
    setError('')
    setErrorDetalle('')
    setErrorFranjas('')
    setAviso('')
  }

  function navegar(destino: Seccion) {
    if (seccion === destino) return
    limpiarEditor()
    setEditorAbierto(false)
    setVariasSalas(false)
    setTabSala('Datos')
    setSeccion(destino)
    enfocarTitulo.current = true
  }

  function abrirSala(id: string) {
    limpiarEditor()
    setSeleccion(id)
    setTabSala('Datos')
    setEditorAbierto(true)
    enfocarTitulo.current = true
  }

  function cerrarEditor() {
    limpiarEditor()
    setEditorAbierto(false)
    enfocarTitulo.current = true
  }

  async function guardar(accion: Accion, aceptadas: string[] = []) {
    if (!aceptadas.length && document.activeElement instanceof HTMLElement) controlAnterior.current = document.activeElement
    setOcupado(true)
    setError('')
    setAviso('')
    setAdvertencia(null)
    try {
      const resultado = await ejecutar<Sala | CambiosAplicados | undefined>(accion, aceptadas)
      if (accion.ruta === `${gestion}/salas` && accion.metodo === 'POST' && resultado && 'id' in resultado) {
        setSeleccion(resultado.id)
        cerrarEditor()
      } else if (accion.ruta === `${gestion}/salas/${salaId}` && accion.metodo === 'DELETE') {
        setSeleccion('')
        cerrarEditor()
      }
      if (accion.ruta.startsWith(`${gestion}/horarios-sala`)) setHorario(null)
      if (accion.ruta.startsWith(`${gestion}/cierres-sala`)) setCierre(null)
      setAviso(resultado && 'creados' in resultado
        ? resumenLote(resultado, accion.ruta === rutaLoteCierres)
        : 'Cambio guardado.')
      setFranjas(null)
      setErrorFranjas('')
      setDetalle(null)
      setErrorDetalle('')
      setRevision(actual => actual + 1)
      if (accion.ruta.startsWith(`${gestion}/salas`) || accion.ruta.startsWith(`${gestion}/equipamientos`)) {
        setRevisionSalas(actual => actual + 1)
      }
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
    <div className="gestion">
      <aside className="barra-gestion superficie-oscura">
        <nav className="nav-gestion" aria-label="Gestión">
          <div className="nav-gestion-escritorio">
            {secciones.map(opcion => (
              <button type="button" key={opcion} aria-current={seccion === opcion ? 'page' : undefined}
                disabled={ocupado || !!advertencia} onClick={() => navegar(opcion)}>{opcion}</button>
            ))}
          </div>
          <div className="nav-gestion-movil">
            <label htmlFor="seccion-gestion">Sección</label>
            <select id="seccion-gestion" value={seccion} disabled={ocupado || !!advertencia}
              onChange={evento => navegar(evento.target.value as Seccion)}>
              {secciones.map(opcion => <option key={opcion}>{opcion}</option>)}
            </select>
          </div>
        </nav>
      </aside>
      <main className="mesa-gestion" id="contenido-principal" tabIndex={-1}>
        <h1>Panel de gestor</h1>
        <div className="fila titulo-seccion titulo-gestion">
          <h2 ref={titulo} tabIndex={-1}>
            {seccion === 'Salas' && editorAbierto ? sala?.nombre ?? 'Nueva sala' : seccion}
          </h2>
          {seccion === 'Salas' && (editorAbierto ? (
            <button type="button" className="secundario" disabled={ocupado || !!advertencia}
              onClick={cerrarEditor}>← Volver a salas</button>
          ) : <button type="button" onClick={() => abrirSala('')}>Nueva sala</button>)}
          {(seccion === 'Horarios' || seccion === 'Cierres') && !!salas?.length && (
            <button type="button" className={variasSalas ? 'secundario' : undefined} disabled={ocupado || !!advertencia}
              onClick={() => {
                limpiarEditor()
                setVariasSalas(!variasSalas)
              }}>{variasSalas ? `Volver a ${seccion.toLowerCase()} por sala` : 'Aplicar a varias salas'}</button>
          )}
        </div>
        {!variasSalas && aviso && <p className="exito" role="status">{aviso}</p>}
        {advertencia && <section className="advertencia editor-gestion" aria-labelledby="titulo-advertencia">
          <h3 id="titulo-advertencia" ref={tituloAdvertencia} tabIndex={-1}>Reservas confirmadas afectadas</h3>
          <p>Al aplicar el cambio, se conservan estas reservas ya confirmadas y se modifica la disponibilidad para futuras solicitudes.</p>
          <ul>
            {advertencia.reservas.map(reserva => (
              <li key={reserva.id}>
                {variasSalas && <strong>{salas?.find(item => item.id === reserva.salaId)?.nombre ?? 'Sala'} · </strong>}
                {fechaHoraBolivia(reserva.inicio)} – {fechaHoraBolivia(reserva.fin)}
              </li>
            ))}
          </ul>
          <div className="fila">
            <button disabled={ocupado}
              onClick={() => void guardar(advertencia.accion, advertencia.reservas.map(reserva => reserva.id))}>
              Aplicar y conservar reservas
            </button>
            <button type="button" className="secundario" onClick={() => {
              setAdvertencia(null)
              requestAnimationFrame(() => controlAnterior.current?.focus())
            }}>Revisar cambio</button>
          </div>
        </section>}
        {seccion !== 'Políticas' && errorSalas && <ErrorConsulta error={errorSalas}
          reintentar={() => setRevisionSalas(actual => actual + 1)} />}
        {seccion === 'Políticas' && <PanelPoliticas />}
        {seccion === 'Reservas' && <PanelReservasGestion salas={salas ?? []} ocupado={ocupado} cambiarOcupado={setOcupado} />}
        {seccion === 'Incidencias' && <PanelIncidencias ocupado={ocupado} cambiarOcupado={setOcupado} />}
        {seccion === 'Estadísticas de reservas' && <PanelReportes salas={salas ?? []} />}
        {seccion === 'Salas' && !editorAbierto && (
          !salas ? (!errorSalas && <p role="status">Cargando salas…</p>) :
            salas.length === 0 ? <p role="status">Aún no hay salas registradas.</p> : (
              <div className="tabla-contenedor">
                <table className="tabla-salas" aria-label="Salas registradas" role="table">
                  <thead role="rowgroup"><tr role="row">
                    {['Sala', 'Capacidad', 'Equipamiento', 'Estado', 'Acciones'].map(columna =>
                      <th key={columna} scope="col" role="columnheader">{columna}</th>)}
                  </tr></thead>
                  <tbody role="rowgroup">
                    {salas.map(item => {
                      const detalle = fichas[item.id]
                      return (
                        <tr key={item.id} role="row">
                          <th scope="row" role="rowheader">
                            <strong>{item.nombre}</strong>
                            <span className="nota">{item.ubicacion}</span>
                          </th>
                          <td role="cell"><span className="etiqueta-movil">Capacidad</span>{item.capacidad}</td>
                          <td role="cell"><span className="etiqueta-movil">Equipamiento</span>
                            {detalle && 'ficha' in detalle ? textoEquipamiento(detalle.ficha) :
                              detalle ? <button type="button" className="secundario"
                                onClick={() => setRevisionSalas(actual => actual + 1)}>Reintentar</button> :
                                <span className="nota">Consultando…</span>}
                          </td>
                          <td role="cell"><span className="etiqueta-movil">Estado</span>
                            <strong className={`estado ${item.habilitada ? 'habilitada' : ''}`}>
                              {item.habilitada ? 'Habilitada' : 'Deshabilitada'}
                            </strong>
                          </td>
                          <td role="cell"><button type="button" aria-label={`Editar ${item.nombre}`}
                            onClick={() => abrirSala(item.id)}>Editar</button></td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              </div>
            )
        )}
        {variasSalas && salas && <FormularioVariasSalas salas={salas} esCierre={seccion === 'Cierres'}
          ocupado={ocupado} bloqueado={!!advertencia} error={error} aviso={aviso} aplicar={guardar} />}
        {!variasSalas && (seccion === 'Horarios' || seccion === 'Cierres') && (
          salas?.length ? (
            <div className="selector-gestion">
              <label htmlFor="sala-gestion">Sala</label>
              <select id="sala-gestion" value={salaId} disabled={ocupado || !!advertencia} onChange={evento => {
                limpiarEditor()
                setSeleccion(evento.target.value)
              }}>
                {salas.map(item => <option key={item.id} value={item.id}>{item.nombre}</option>)}
              </select>
            </div>
          ) : <p role="status">{salas ? 'Crea una sala para configurar sus horarios y cierres.' : 'Cargando salas…'}</p>
        )}

        {mostrarEditor && (sala || (seccion === 'Salas' && !salaId)) && (
          <section className="tarjeta contenido editor-gestion" aria-label={sala?.nombre ?? 'Nueva sala'}>
            {seccion === 'Salas' && sala && <nav className="pestanas" aria-label="Secciones de la sala">
              {tabs.map(opcion => (
                <button type="button" className="secundario" key={opcion} aria-pressed={tab === opcion}
                  disabled={ocupado || !!advertencia} onClick={() => {
                    if (tab === opcion) return
                    limpiarEditor()
                    setTabSala(opcion)
                  }}>{opcion}</button>
              ))}
            </nav>}
            {error && <p role="alert" className="error">{error}</p>}
            {errorDetalle && <ErrorConsulta error={errorDetalle} reintentar={() => {
              setErrorDetalle('')
              setRevision(actual => actual + 1)
            }} />}
            {sala && tab !== 'Datos' && tab !== 'Disponibilidad' && !datos && !errorDetalle &&
              <p role="status">Cargando datos de la sala…</p>}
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
                    <span>{vigenciaHorario(item)} · {item.abre.slice(0, 5)}–{item.cierra.slice(0, 5)}</span>
                    <button className="secundario" disabled={ocupado || !!advertencia} onClick={() => setHorario(item)}>Editar</button>
                  </li>)}
                  {!datos.horarios.length && <li>Agrega un horario para habilitar franjas de reserva.</li>}
                </ul>
                <form key={horario?.id ?? 'nuevo-horario'} onSubmit={evento => enviar(evento, campos => ({
                  metodo: horario ? 'PUT' : 'POST',
                  ruta: `${gestion}/horarios-sala${horario ? `/${horario.id}` : ''}`,
                  datos: { salaId, ...leerHorario(campos) },
                }))}>
                  <fieldset disabled={ocupado || !!advertencia}>
                    <h3>{horario ? 'Editar horario' : 'Nuevo horario'}</h3>
                    <p className="nota">Hora de Bolivia</p>
                    <CamposHorario horario={horario} deshabilitado={ocupado || !!advertencia} />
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
                    <span><strong>{item.motivo}</strong><br />{fechaHoraBolivia(item.inicio)} – {fechaHoraBolivia(item.fin)}</span>
                    <button className="secundario" disabled={ocupado || !!advertencia} onClick={() => setCierre(item)}>Editar</button>
                  </li>)}
                  {!datos.cierres.length && <li>Sin cierres programados.</li>}
                </ul>
                <form key={cierre?.id ?? 'nuevo-cierre'} onSubmit={evento => enviar(evento, campos => ({
                  metodo: cierre ? 'PUT' : 'POST',
                  ruta: `${gestion}/cierres-sala${cierre ? `/${cierre.id}` : ''}`,
                  datos: { salaId, ...leerCierre(campos) },
                }))}>
                  <fieldset disabled={ocupado || !!advertencia}>
                    <h3>{cierre ? 'Editar cierre' : 'Nuevo cierre'}</h3>
                    <CamposCierre cierre={cierre} deshabilitado={ocupado || !!advertencia} />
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
                <label className="fecha-disponibilidad">Fecha <input type="date" value={fecha} onChange={evento => {
                  setFranjas(null)
                  setErrorFranjas('')
                  setFecha(evento.target.value)
                }} /></label>
                {errorFranjas && <ErrorConsulta error={errorFranjas} reintentar={() => {
                  setErrorFranjas('')
                  setRevision(actual => actual + 1)
                }} />}
                <ul className="registros">
                  {franjas?.map(franja => <li key={franja.inicio}>
                    <span>{fechaHoraBolivia(franja.inicio)} – {fechaHoraBolivia(franja.fin)}</span>
                    <EstadoFranja estado={franja.estado} />
                  </li>)}
                  {fecha && !franjas && !errorFranjas && <li role="status">Consultando horarios…</li>}
                  {franjas?.length === 0 && <li>Sin horarios para esta fecha.</li>}
                </ul>
              </div>
            )}
          </section>
        )}
      </main>
    </div>
  )
}

function resumenLote({ creados, existentes }: CambiosAplicados, esCierre: boolean) {
  const cambio = esCierre ? 'cierre' : 'horario'
  if (!creados) return `Las salas seleccionadas ya tenían ese ${cambio}.`
  const avance = `${esCierre ? 'Cierre' : 'Horario'} agregado a ${creados} ${creados === 1 ? 'sala' : 'salas'}.`
  if (!existentes) return avance
  const previa = `${existentes} ${existentes === 1 ? 'sala ya tenía' : 'salas ya tenían'} ese ${cambio}.`
  return `${avance} ${previa}`
}

function FormularioVariasSalas({ salas, esCierre, ocupado, bloqueado, error, aviso, aplicar }: {
  salas: Sala[]; esCierre: boolean; ocupado: boolean; bloqueado: boolean; error: string; aviso: string
  aplicar: (accion: Accion) => Promise<void>
}) {
  const [marcadas, setMarcadas] = useState<string[]>([])
  const cantidad = salas.filter(sala => marcadas.includes(sala.id)).length
  const todas = cantidad === salas.length

  return (
    <section className="tarjeta contenido editor-gestion" aria-labelledby="titulo-lote">
      <h3 id="titulo-lote">{esCierre ? 'Agregar el mismo cierre' : 'Agregar el mismo horario'}</h3>
      {!esCierre && <p className="nota">Elige las salas y fija las horas de apertura y cierre en hora de Bolivia.</p>}
      <form onSubmit={evento => {
        evento.preventDefault()
        if (!cantidad || ocupado || bloqueado) return
        const campos = new FormData(evento.currentTarget)
        void aplicar({
          metodo: 'POST', ruta: esCierre ? rutaLoteCierres : rutaLoteHorarios,
          datos: { ...(esCierre ? leerCierre(campos) : leerHorario(campos)), salaIds: campos.getAll('salaIds') },
        })
      }}>
        <fieldset disabled={ocupado || bloqueado}>
          <fieldset className="salas-lote">
            <legend>Salas</legend>
            <button type="button" className="secundario" onClick={() => setMarcadas(todas ? [] : salas.map(sala => sala.id))}>
              {todas ? 'Quitar selección' : 'Seleccionar todas'}
            </button>
            <div className="opciones-salas-lote">
              {salas.map(sala => (
                <label className="casilla" key={sala.id}>
                  <input type="checkbox" name="salaIds" value={sala.id} checked={marcadas.includes(sala.id)}
                    onChange={() => setMarcadas(actual => actual.includes(sala.id)
                      ? actual.filter(id => id !== sala.id) : [...actual, sala.id])} />
                  <span>{sala.nombre}<small className="nota">{sala.ubicacion}</small></span>
                </label>
              ))}
            </div>
          </fieldset>
          {esCierre ? <CamposCierre deshabilitado={ocupado || bloqueado} />
            : <CamposHorario deshabilitado={ocupado || bloqueado} />}
          <button type="submit" disabled={!cantidad}>
            {ocupado ? 'Aplicando…' : cantidad ? `Aplicar a ${cantidad} ${cantidad === 1 ? 'sala' : 'salas'}` : esCierre ? 'Aplicar cierre' : 'Aplicar horario'}
          </button>
        </fieldset>
        {error && <p role="alert" className="error">{error}</p>}
        {aviso && <p role="status" className="exito">{aviso}</p>}
      </form>
    </section>
  )
}

function CamposHorario({ horario, deshabilitado }: { horario?: Horario | null; deshabilitado: boolean }) {
  const [tipo, setTipo] = useState(horario?.diaSemana != null ? 'semanal' : 'fechas')

  return (
    <>
      <div className="campos vigencia-horario">
        <label>Vigencia<select value={tipo} onChange={evento => setTipo(evento.target.value)}>
          <option value="fechas">Por fechas</option>
          <option value="semanal">Semanal</option>
        </select></label>
        {tipo === 'semanal' && (
          <label>Día de la semana<select name="diaSemana" defaultValue={horario?.diaSemana ?? 1}>
            {dias.map((dia, indice) => <option value={indice + 1} key={dia}>{dia}</option>)}
          </select></label>
        )}
        <CamposRangoFechas fechaInicio={horario?.fechaInicio} fechaFin={horario?.fechaFin}
          oculto={tipo === 'semanal'} deshabilitado={deshabilitado} />
      </div>
      <div className="campos">
        <label>Abre<input type="time" name="abre" defaultValue={horario?.abre.slice(0, 5)} required /></label>
        <label>Cierra<input type="time" name="cierra" defaultValue={horario?.cierra.slice(0, 5)} required /></label>
      </div>
    </>
  )
}

function CamposCierre({ cierre, deshabilitado }: { cierre?: Cierre | null; deshabilitado: boolean }) {
  return (
    <>
      <p className="nota">El cierre es continuo desde la hora de inicio del primer día hasta la hora de fin del último día. Hora de Bolivia.</p>
      <div className="campos vigencia-horario">
        <CamposRangoFechas fechaInicio={cierre ? fechaBolivia(cierre.inicio) : undefined}
          fechaFin={cierre ? fechaBolivia(cierre.fin) : undefined} deshabilitado={deshabilitado} />
      </div>
      <div className="campos">
        <label>Hora de inicio<input type="time" name="horaInicio" defaultValue={cierre ? horaBolivia(cierre.inicio) : undefined} required /></label>
        <label>Hora de fin<input type="time" name="horaFin" defaultValue={cierre ? horaBolivia(cierre.fin) : undefined} required /></label>
        <label>Motivo<input name="motivo" maxLength={250} defaultValue={cierre?.motivo} required /></label>
      </div>
    </>
  )
}

function CamposRangoFechas({ fechaInicio, fechaFin, deshabilitado, oculto = false }: {
  fechaInicio?: string | null; fechaFin?: string | null; deshabilitado: boolean; oculto?: boolean
}) {
  const [rango, setRango] = useState(() => {
    const inicio = fechaInicio ?? hoyBolivia()
    return { inicio, fin: fechaFin ?? inicio }
  })
  if (oculto) return null

  return (
    <>
      <SelectorFecha valor={rango.inicio} fin={rango.fin} cambiar={(inicio, fin) => setRango({ inicio, fin })}
        deshabilitado={deshabilitado} />
      <input type="hidden" name="fechaInicio" value={rango.inicio} />
      <input type="hidden" name="fechaFin" value={rango.fin} />
    </>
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
