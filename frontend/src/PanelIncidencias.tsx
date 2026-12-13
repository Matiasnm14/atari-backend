import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { api, ejecutar, mensaje } from './api'
import { conHoraBolivia, ErrorConsulta, fechaHoraBolivia } from './ui'

const ruta = '/api/gestion/incidencias-sala'
const tipos = { mal_uso: 'Mal uso de la sala', desuso: 'Sala reservada aparentemente vacía' }
const estados = { pendiente: 'Pendiente', confirmada: 'Confirmada', descartada: 'Descartada' }
type Accion = 'confirmar' | 'descartar' | 'suspender' | 'levantar'
const acciones: Record<Accion, string> = {
  confirmar: 'Confirmar incidencia', descartar: 'Descartar incidencia', suspender: 'Aplicar suspensión', levantar: 'Levantar suspensión',
}
type Incidencia = {
  id: string; salaNombre: string; reservaId: string | null; codigoTitular: string | null
  tipo: keyof typeof tipos; estado: keyof typeof estados; detalle: string | null; registradaEn: string
  codigoRevisor: string | null; revisadaEn: string | null; motivoRevision: string | null
  suspensionId: string | null; motivoSuspension: string | null; suspensionInicio: string | null
  suspensionFin: string | null; codigoGestorSuspension: string | null; levantadaEn: string | null
  motivoLevantamiento: string | null; codigoGestorLevantamiento: string | null
}

export function PanelIncidencias({ ocupado, cambiarOcupado }: {
  ocupado: boolean; cambiarOcupado: (valor: boolean) => void
}) {
  const [estado, setEstado] = useState('')
  const [casos, setCasos] = useState<Incidencia[] | null>(null)
  const [id, setId] = useState('')
  const [accion, setAccion] = useState<Accion | null>(null)
  const [revision, setRevision] = useState(0)
  const [error, setError] = useState('')
  const [errorAccion, setErrorAccion] = useState('')
  const [aviso, setAviso] = useState('')
  const [horaConsultada, cambiarHora] = useState(Date.now)
  const caso = casos?.find(item => item.id === id)
  const inicioSuspension = caso?.suspensionInicio ? Date.parse(caso.suspensionInicio) : undefined
  const finSuspension = caso?.suspensionFin ? Date.parse(caso.suspensionFin) : undefined
  const ahora = Math.max(horaConsultada, Date.now())
  const estadoSuspension = caso?.levantadaEn ? 'Levantada'
    : finSuspension === undefined ? null
    : finSuspension <= ahora ? 'Vencida'
    : inicioSuspension !== undefined && inicioSuspension > ahora ? 'Programada' : 'Vigente'
  const siguienteCambio = estadoSuspension === 'Programada' ? inicioSuspension
    : estadoSuspension === 'Vigente' ? finSuspension : undefined

  useEffect(() => {
    if (siguienteCambio === undefined) return
    const demora = Math.max(0, Math.min(siguienteCambio - Date.now(), 2_147_483_647))
    const temporizador = window.setTimeout(() => cambiarHora(Date.now()), demora)
    return () => window.clearTimeout(temporizador)
  }, [siguienteCambio, horaConsultada])

  useEffect(() => {
    const controlador = new AbortController()
    const { signal } = controlador
    void api<Incidencia[]>(estado ? `${ruta}?estado=${estado}` : ruta, { signal })
      .then(datos => { if (!signal.aborted) setCasos(datos) })
      .catch(error => { if (!signal.aborted) setError(mensaje(error)) })
    return () => controlador.abort()
  }, [estado, revision])

  function recargar() {
    setCasos(null)
    setError('')
    setRevision(valor => valor + 1)
  }

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    if (!caso || !accion || ocupado) return
    const campos = new FormData(evento.currentTarget)
    const motivo = String(campos.get('motivo') ?? '').trim()
    if (!motivo) { setErrorAccion('Escribe el motivo.'); return }
    cambiarOcupado(true)
    setErrorAccion('')
    try {
      if (accion === 'suspender') {
        const inicio = String(campos.get('inicio') ?? '')
        await ejecutar({ metodo: 'POST', ruta: `${ruta}/${id}/suspension`, datos: {
          motivo, inicio: inicio ? conHoraBolivia(inicio) : null, fin: conHoraBolivia(String(campos.get('fin'))),
        } })
      } else if (accion === 'levantar') {
        await ejecutar({ metodo: 'POST', ruta: `/api/gestion/suspensiones-estudiante/${caso.suspensionId}/levantamiento`, datos: { motivo } })
      } else {
        await ejecutar({ metodo: 'PATCH', ruta: `${ruta}/${id}`, datos: { confirmar: accion === 'confirmar', motivo } })
        if (estado) setId('')
      }
      setAccion(null)
      setAviso('Cambio guardado.')
      recargar()
    } catch (error) {
      setErrorAccion(mensaje(error))
    } finally {
      cambiarOcupado(false)
    }
  }

  function iniciar(tipo: Accion) {
    setAccion(tipo)
    setErrorAccion('')
    setAviso('')
  }

  return <div className="editor-gestion">
    {aviso && <p className="exito" role="status">{aviso}</p>}
    {error && <ErrorConsulta error={error} reintentar={recargar} />}
    {!casos && !error && <p role="status">Consultando incidencias…</p>}
    {!id && <>
      <div className="selector-gestion">
        <label htmlFor="estado-incidencias">Estado</label>
        <select id="estado-incidencias" value={estado} onChange={evento => { setEstado(evento.target.value); recargar() }}>
          <option value="">Todos los estados</option>
          {Object.entries(estados).map(([valor, etiqueta]) => <option key={valor} value={valor}>{etiqueta}</option>)}
        </select>
      </div>
      {casos?.length === 0 && <p>No hay incidencias con ese estado.</p>}
      {!!casos?.length && <ul className="lista-reservas" role="list">
        {casos.map(item => <li key={item.id} className="tarjeta contenido fila">
          <div><h3>{item.salaNombre}</h3><p>{tipos[item.tipo]}</p>
            <span className="nota">{fechaHoraBolivia(item.registradaEn)} · {estados[item.estado]}</span>
          </div>
          <button className="secundario" onClick={() => { setId(item.id); setAviso('') }}>Ver incidencia</button>
        </li>)}
      </ul>}
    </>}
    {id && <button type="button" className="secundario volver-reservas" disabled={ocupado}
      onClick={() => { setId(''); setAccion(null); setErrorAccion('') }}>← Volver a incidencias</button>}
    {caso && <section className="tarjeta contenido" aria-label="Detalle de la incidencia">
      <h3>{caso.salaNombre}</h3>
      <p>{tipos[caso.tipo]} · {estados[caso.estado]}</p>
      <dl className="datos-constancia">
        <div><dt>Registrada el</dt><dd>{fechaHoraBolivia(caso.registradaEn)}</dd></div>
        <div><dt>Titular de la reserva</dt><dd>{caso.codigoTitular ?? 'Sin reserva asociada'}</dd></div>
        {caso.detalle && <div><dt>Descripción anónima</dt><dd>{caso.detalle}</dd></div>}
        {caso.revisadaEn && <div><dt>Revisión</dt><dd>{caso.codigoRevisor} · {fechaHoraBolivia(caso.revisadaEn)}</dd>
          <dd>{caso.motivoRevision}</dd></div>}
        {caso.suspensionInicio && caso.suspensionFin && <div><dt>Suspensión</dt>
          <dd><strong className="estado">{estadoSuspension}</strong></dd>
          <dd>{caso.codigoGestorSuspension} · {fechaHoraBolivia(caso.suspensionInicio)} – {fechaHoraBolivia(caso.suspensionFin)}</dd>
          <dd>{caso.motivoSuspension}</dd>
          {caso.levantadaEn && <dd>Levantada el {fechaHoraBolivia(caso.levantadaEn)} · {caso.codigoGestorLevantamiento} · {caso.motivoLevantamiento}</dd>}
        </div>}
      </dl>
      {!accion && <div className="fila acciones-gestion-reserva">
        {caso.estado === 'pendiente' && <>
          <button type="button" onClick={() => iniciar('confirmar')}>Confirmar incidencia</button>
          <button type="button" className="secundario" onClick={() => iniciar('descartar')}>Descartar incidencia</button>
        </>}
        {caso.estado === 'confirmada' && caso.reservaId && !caso.suspensionId &&
          <button type="button" onClick={() => iniciar('suspender')}>Aplicar suspensión</button>}
        {(estadoSuspension === 'Programada' || estadoSuspension === 'Vigente') &&
          <button type="button" onClick={() => iniciar('levantar')}>Levantar suspensión</button>}
      </div>}
      {accion && <form key={accion} onSubmit={guardar} className="acciones-gestion-reserva" aria-label={acciones[accion]}>
        <fieldset disabled={ocupado}>
          <h4>{acciones[accion]}</h4>
          {accion === 'suspender' && <>
            <div className="campos">
              <label>Inicio programado (opcional)<input type="datetime-local" name="inicio" /></label>
              <label>Fin de la suspensión<input type="datetime-local" name="fin" required /></label>
            </div>
            <p className="nota">Hora de Bolivia. Con el inicio vacío, la suspensión comienza al guardar.</p>
          </>}
          <label>Motivo<textarea name="motivo" rows={3} maxLength={accion === 'confirmar' || accion === 'descartar' ? 500 : 250} required /></label>
          {errorAccion && <p className="error" role="alert">{errorAccion}</p>}
          <div className="fila acciones-gestion-reserva">
            <button>Guardar decisión</button>
            <button type="button" className="secundario" onClick={() => setAccion(null)}>Volver al detalle</button>
          </div>
        </fieldset>
      </form>}
    </section>}
  </div>
}
