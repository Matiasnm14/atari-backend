import { useEffect, useRef, useState } from 'react'
import type { Sala } from './api'
import { DisponibilidadEstudiante } from './DisponibilidadEstudiante'
import { MapaSalas } from './MapaSalas'
import { ReporteSala } from './ReporteSala'
import { SelectorFecha } from './SelectorFecha'
import { capacidadSala, ErrorConsulta, hoyBolivia, textoEquipamiento } from './ui'
import { useSalas } from './useSalas'

export function CatalogoSalas({ puedeReservar, oculto, confirmando, cambiarConfirmando, revisionDisponibilidad }: {
  puedeReservar: boolean; oculto: boolean; confirmando: boolean; cambiarConfirmando: (valor: boolean) => void
  revisionDisponibilidad: number
}) {
  const [salaId, setSalaId] = useState('')
  const [fecha, setFecha] = useState(hoyBolivia)
  const [detalleMovil, setDetalleMovil] = useState(false)
  const [revision, setRevision] = useState(0)
  const [habilitacionRevocada, setHabilitacionRevocada] = useState(false)
  const { salas, fichas, error } = useSalas('/api/salas?incluirDeshabilitadas=true', revision)
  const salaActual = salas?.find(sala => sala.id === salaId) ?? salas?.find(sala => sala.habilitada) ?? salas?.[0]
  const detalle = salaActual && fichas[salaActual.id]
  const fichaActual = detalle && 'ficha' in detalle ? detalle.ficha : null
  const errorFicha = detalle && 'error' in detalle ? detalle.error : ''
  const tituloCatalogo = useRef<HTMLHeadingElement>(null)
  const tituloFicha = useRef<HTMLHeadingElement>(null)
  const origenSala = useRef<HTMLButtonElement | null>(null)
  const destinoFoco = useRef<'detalle' | 'catalogo' | null>(null)

  useEffect(() => {
    if (destinoFoco.current === 'detalle') {
      tituloFicha.current?.focus()
    } else if (destinoFoco.current === 'catalogo') {
      const origen = origenSala.current
      const destino = origen?.isConnected ? origen : tituloCatalogo.current
      destino?.focus()
    }
    destinoFoco.current = null
  }, [detalleMovil, salaActual])

  const grupos = new Map<string, Sala[]>()
  for (const sala of salas ?? []) {
    const ubicacion = sala.ubicacion || 'Sin ubicación'
    const grupo = grupos.get(ubicacion)
    if (grupo) grupo.push(sala)
    else grupos.set(ubicacion, [sala])
  }

  const reintentar = () => setRevision(actual => actual + 1)
  const hoy = hoyBolivia()

  function seleccionarSala(id: string, boton: HTMLButtonElement, desdeMapa = false) {
    origenSala.current = boton
    const enfocar = desdeMapa || window.matchMedia('(max-width: 899px)').matches
    if (enfocar && detalleMovil && salaActual?.id === id) {
      tituloFicha.current?.focus()
    } else if (enfocar) {
      destinoFoco.current = 'detalle'
    }
    setSalaId(id)
    setDetalleMovil(true)
  }

  return (
    <main id={oculto ? undefined : 'contenido-principal'} tabIndex={-1} hidden={oculto}
      className={`catalogo ${detalleMovil && salaActual ? 'catalogo-en-detalle' : ''}`}>
      <section className="salas-catalogo" aria-labelledby="titulo-catalogo">
        <div className="titulo-catalogo">
          <h1 id="titulo-catalogo" ref={tituloCatalogo} tabIndex={-1}>Salas de estudio</h1>
          <SelectorFecha valor={fecha} minimo={hoy} cambiar={setFecha} deshabilitado={confirmando} />
        </div>
        {error && <ErrorConsulta error={error} reintentar={reintentar} />}
        {!salas && !error && <p role="status">Cargando salas…</p>}
        {salas?.length === 0 && <p role="status">No hay salas en el catálogo.</p>}
        {salas && salas.length > 0 && <MapaSalas salas={salas} salaActiva={salaActual?.id} deshabilitado={confirmando}
          elegirSala={(id, boton) => seleccionarSala(id, boton, true)} />}
        {Array.from(grupos, ([ubicacion, opciones]) => (
          <div className="grupo-catalogo" key={ubicacion}>
            <h2>{ubicacion}</h2>
            <ul role="list">
              {opciones.map(sala => {
                const detalleSala = fichas[sala.id]
                return (
                  <li key={sala.id}>
                    <button type="button" className="opcion-sala seleccionable"
                      disabled={confirmando}
                      aria-current={sala.id === salaActual?.id ? 'true' : undefined}
                      onClick={evento => seleccionarSala(sala.id, evento.currentTarget)}>
                      <span className="indicador-seleccion" aria-hidden="true" />
                      <span className="resumen-sala">
                        <strong>{sala.nombre}</strong>
                        <span className="meta-sala">{capacidadSala(sala.capacidad)}{sala.ubicacion && ` · ${sala.ubicacion}`}</span>
                        {detalleSala && 'ficha' in detalleSala && <span className="meta-sala">{textoEquipamiento(detalleSala.ficha)}</span>}
                        {detalleSala && 'error' in detalleSala && <span className="meta-sala">Equipamiento sin consultar</span>}
                        {!sala.habilitada && <span className="estado">Deshabilitada</span>}
                      </span>
                    </button>
                  </li>
                )
              })}
            </ul>
          </div>
        ))}
      </section>
      {salaActual && (
        <section className="tarjeta contenido ficha-sala" aria-labelledby="titulo-ficha">
          <button type="button" className="secundario volver-catalogo" disabled={confirmando} onClick={() => {
            destinoFoco.current = 'catalogo'
            setDetalleMovil(false)
          }}>← Volver a salas</button>
          <div className="titulo-ficha">
            <h2 id="titulo-ficha" ref={tituloFicha} tabIndex={-1}>{salaActual.nombre}</h2>
            <p className="meta-sala">
              {capacidadSala(salaActual.capacidad)}{salaActual.ubicacion && ` · ${salaActual.ubicacion}`}
            </p>
            {!salaActual.habilitada && <strong className="estado">Deshabilitada</strong>}
          </div>
          {errorFicha && <ErrorConsulta error={errorFicha} reintentar={reintentar} />}
          {!fichaActual && !errorFicha && <p className="nota" role="status">Consultando equipamiento…</p>}
          {fichaActual && <p className="meta-sala">{textoEquipamiento(fichaActual)} · {fichaActual.codigo}</p>}
          <ReporteSala key={salaActual.id} salaId={salaActual.id} ocupado={confirmando} cambiarOcupado={cambiarConfirmando} />
          <div className="fecha-ficha">
            <SelectorFecha valor={fecha} minimo={hoy} cambiar={setFecha} deshabilitado={confirmando} />
          </div>
          <DisponibilidadEstudiante key={`${salaActual.id}/${fecha}/${revisionDisponibilidad}`} sala={salaActual} fecha={fecha}
            puedeReservar={puedeReservar && !habilitacionRevocada} actualizarFicha={reintentar}
            confirmando={confirmando} cambiarConfirmando={cambiarConfirmando}
            revocarHabilitacion={() => setHabilitacionRevocada(true)} />
        </section>
      )}
    </main>
  )
}

