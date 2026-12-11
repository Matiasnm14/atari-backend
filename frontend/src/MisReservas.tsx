import { useEffect, useId, useRef, useState } from 'react'
import { api, ejecutar, ErrorApi, mensaje } from './api'
import type { Constancia } from './api'
import { ConstanciaReserva, EstadoReserva } from './ConstanciaReserva'
import { DisponibilidadEstudiante } from './DisponibilidadEstudiante'
import { SelectorFecha } from './SelectorFecha'
import { ErrorConsulta, fechaBolivia, fechaNumerica, hoyBolivia, rangoHoras } from './ui'
import { useSalas } from './useSalas'

type AccionReserva = { tipo: 'cancelar' | 'modificar'; reserva: Constancia }
type EstadoGuardado = { confirmando: boolean; cambiarConfirmando: (valor: boolean) => void }

function dentroDelPlazo(reserva: Constancia, plazo: number | null) {
  const inicio = Date.parse(reserva.inicio)
  const ahora = Date.now()
  return reserva.estado === 'confirmada' && ahora < inicio && ahora <= inicio - (plazo ?? 0) * 60_000
}

export function MisReservas({ puedeReservar, confirmando, cambiarConfirmando, actualizarDisponibilidad }: EstadoGuardado & {
  puedeReservar: boolean; actualizarDisponibilidad: () => void
}) {
  const [reservas, setReservas] = useState<Constancia[] | null>(null)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  const [reservaId, setReservaId] = useState('')
  const [accion, setAccion] = useState<AccionReserva | null>(null)
  const [aviso, setAviso] = useState('')
  const [errorAccion, setErrorAccion] = useState('')
  const ultimaReserva = useRef('')
  const botonUltimaReserva = useRef<HTMLButtonElement>(null)
  const volver = useRef<HTMLButtonElement>(null)
  const tituloAccion = useRef<HTMLHeadingElement>(null)
  const estado = useRef<HTMLParagraphElement>(null)
  const tituloPagina = useRef<HTMLHeadingElement>(null)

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

  useEffect(() => {
    if (accion) tituloAccion.current?.focus()
    else if (aviso) estado.current?.focus()
  }, [accion, aviso])

  function abrirAccion(tipo: AccionReserva['tipo'], reserva: Constancia) {
    setAviso('')
    setErrorAccion('')
    setAccion({ tipo, reserva })
  }

  function volverAlListado() {
    if (confirmando) return
    setAccion(null)
    setErrorAccion('')
    setRevision(actual => actual + 1)
    requestAnimationFrame(() => tituloPagina.current?.focus())
  }

  function cambioGuardado(mensaje: string) {
    setAccion(null)
    setError('')
    setAviso(mensaje)
    setReservas(null)
    setRevision(actual => actual + 1)
    actualizarDisponibilidad()
  }

  async function cancelar(reserva: Constancia) {
    if (confirmando) return
    cambiarConfirmando(true)
    setErrorAccion('')
    try {
      await ejecutar({ metodo: 'POST', ruta: `/api/reservas/${reserva.id}/cancelacion` })
      cambioGuardado('Reserva cancelada.')
    } catch (error) {
      setErrorAccion(error instanceof ErrorApi && error.estado < 500 ? mensaje(error)
        : 'No se pudo comprobar la cancelación. Vuelve a Mis reservas para revisar el estado.')
    } finally {
      cambiarConfirmando(false)
    }
  }

  return (
    <main id="contenido-principal" tabIndex={-1} className="mis-reservas">
      <h1 ref={tituloPagina} tabIndex={-1}>Mis reservas</h1>
      {aviso && <p className="exito" role="status" ref={estado} tabIndex={-1}>{aviso}</p>}
      {accion ? (
        <>
          <button type="button" className="secundario volver-reservas" disabled={confirmando}
            onClick={volverAlListado}>← Volver a mis reservas</button>
          <section className="tarjeta contenido editar-reserva" aria-labelledby="titulo-accion-reserva">
            <h2 id="titulo-accion-reserva" ref={tituloAccion} tabIndex={-1}>
              {accion.tipo === 'cancelar' ? 'Cancelar reserva' : 'Modificar reserva'}
            </h2>
            <ResumenReserva reserva={accion.reserva} />
            {accion.tipo === 'cancelar' ? (
              <>
                {errorAccion && <p className="error" role="alert">{errorAccion}</p>}
                <button type="button" disabled={confirmando} onClick={() => void cancelar(accion.reserva)}>
                  {confirmando ? 'Cancelando…' : 'Confirmar cancelación'}
                </button>
              </>
            ) : <EditorReserva reserva={accion.reserva} puedeReservar={puedeReservar} confirmando={confirmando}
              cambiarConfirmando={cambiarConfirmando} guardado={() => cambioGuardado('Reserva modificada. Conservas el mismo código de constancia.')} />}
          </section>
        </>
      ) : reservaId ? (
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
                const cancelar = dentroDelPlazo(reserva, reserva.plazoCancelacionMin)
                const modificar = puedeReservar && dentroDelPlazo(reserva, reserva.plazoModificacionMin)
                return (
                  <li key={reserva.id} className="tarjeta contenido fila">
                    <div className="resumen-reserva">
                      <ResumenReserva reserva={reserva} encabezado />
                      <EstadoReserva estado={reserva.estado} fin={reserva.fin} />
                    </div>
                    <div className="fila acciones-reserva">
                      <button type="button" className="secundario"
                        aria-label={`Ver constancia de ${reserva.salaNombre} del ${fechaNumerica(fecha)} a las ${rangoHoras(reserva, fecha)}`}
                        ref={ultimaReserva.current === reserva.id ? botonUltimaReserva : undefined}
                        onClick={() => {
                          setAviso('')
                          ultimaReserva.current = reserva.id
                          setReservaId(reserva.id)
                        }}>Ver constancia</button>
                      {modificar && <button type="button" className="secundario"
                        onClick={() => abrirAccion('modificar', reserva)}>Modificar</button>}
                      {cancelar && <button type="button" className="secundario"
                        onClick={() => abrirAccion('cancelar', reserva)}>Cancelar</button>}
                    </div>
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

function ResumenReserva({ reserva, encabezado = false }: { reserva: Constancia; encabezado?: boolean }) {
  const fecha = fechaBolivia(reserva.inicio)
  return <>
    {encabezado ? <h2>{reserva.salaNombre}</h2> : <strong>{reserva.salaNombre}</strong>}
    <p className="nota"><time dateTime={fecha}>{fechaNumerica(fecha)}</time> · {rangoHoras(reserva, fecha)}</p>
  </>
}

function EditorReserva({ reserva, puedeReservar, confirmando, cambiarConfirmando, guardado }: EstadoGuardado & {
  reserva: Constancia; puedeReservar: boolean; guardado: () => void
}) {
  const etiquetaSala = useId()
  const hoy = hoyBolivia()
  const [fecha, setFecha] = useState(fechaBolivia(reserva.inicio))
  const [salaId, setSalaId] = useState(reserva.salaId)
  const [revision, setRevision] = useState(0)
  const [habilitacionRevocada, setHabilitacionRevocada] = useState(false)
  const { salas, error } = useSalas('/api/salas', revision, false)
  const sala = salas?.find(item => item.id === salaId) ?? salas?.[0]

  return <>
    <div className="campos">
      <label><span id={etiquetaSala}>Sala</span><select aria-labelledby={etiquetaSala}
        value={sala?.id ?? ''} disabled={!sala || confirmando}
        onChange={evento => setSalaId(evento.target.value)}>
        {salas?.map(item => <option key={item.id} value={item.id}>{item.nombre}</option>)}
      </select></label>
      <SelectorFecha valor={fecha} minimo={hoy} cambiar={setFecha} deshabilitado={confirmando} />
    </div>
    {!salas && !error && <p role="status">Cargando salas…</p>}
    {salas?.length === 0 && <p role="status">No hay salas habilitadas.</p>}
    {error && <ErrorConsulta error={error} reintentar={() => setRevision(actual => actual + 1)} />}
    {sala && <DisponibilidadEstudiante key={`${sala.id}/${fecha}`} sala={sala} fecha={fecha}
      puedeReservar={puedeReservar && !habilitacionRevocada} confirmando={confirmando} cambiarConfirmando={cambiarConfirmando}
      revocarHabilitacion={() => setHabilitacionRevocada(true)} modificacion={{ original: reserva, guardado }} />}
  </>
}
