import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { api, ejecutar, mensaje } from './api'
import { conHoraBolivia, ErrorConsulta, fechaHoraBolivia } from './ui'

const ruta = '/api/gestion/politicas'
const limites = [
  { campo: 'duracionMaxMin', etiqueta: 'Duración máxima (min)', min: 1 },
  { campo: 'anticipacionMinimaMin', etiqueta: 'Anticipación mínima (min)', min: 0 },
  { campo: 'anticipacionMaximaMin', etiqueta: 'Anticipación máxima (min)', min: 0 },
  { campo: 'maxReservasSimultaneas', etiqueta: 'Reservas simultáneas', min: 1 },
  { campo: 'maxReservasPorPeriodo', etiqueta: 'Reservas por período', min: 1 },
  { campo: 'plazoCancelacionMin', etiqueta: 'Plazo de cancelación (min)', min: 0 },
  { campo: 'plazoModificacionMin', etiqueta: 'Plazo de modificación (min)', min: 0 },
] as const
const periodos = { dia: 'Día', semana: 'Semana', mes: 'Mes' }
type Politica = {
  id: string; vigenteDesde: string; publicadoEn: string; periodo: keyof typeof periodos | null
} & Record<typeof limites[number]['campo'], number | null>
type Versiones = { consultadaEn: string; vigenteId: string | null; versiones: Politica[] }

function estadoVersion(politica: Politica, lista: Versiones) {
  if (politica.id === lista.vigenteId) return 'Vigente'
  return Date.parse(politica.vigenteDesde) > Date.parse(lista.consultadaEn) ? 'Programada' : 'Anterior'
}

export function PanelPoliticas() {
  const [lista, setLista] = useState<Versiones | null>(null)
  const [idSeleccionado, setIdSeleccionado] = useState('')
  const [revision, setRevision] = useState(0)
  const [actualizando, setActualizando] = useState(true)
  const [errorConsulta, setErrorConsulta] = useState('')
  const [origenBorrador, setOrigenBorrador] = useState<Politica | null>(null)
  const [revisionBorrador, setRevisionBorrador] = useState(0)
  const [programar, setProgramar] = useState(false)
  const [publicando, setPublicando] = useState(false)
  const [errorPublicar, setErrorPublicar] = useState('')
  const [aviso, setAviso] = useState('')
  const publicada = lista?.versiones.find(item => item.id === idSeleccionado)
    ?? lista?.versiones.find(item => item.id === lista.vigenteId) ?? lista?.versiones[0]

  useEffect(() => {
    const controlador = new AbortController()
    void api<Versiones>(ruta, { signal: controlador.signal })
      .then(datos => { if (!controlador.signal.aborted) setLista(datos) })
      .catch(error => { if (!controlador.signal.aborted) setErrorConsulta(mensaje(error)) })
      .finally(() => { if (!controlador.signal.aborted) setActualizando(false) })
    return () => controlador.abort()
  }, [revision])

  function actualizar() {
    setActualizando(true)
    setErrorConsulta('')
    setRevision(actual => actual + 1)
  }

  async function publicar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    const formulario = evento.currentTarget
    const datos = new FormData(formulario)
    const valores = Object.fromEntries(limites.map(({ campo }) => {
      const valor = String(datos.get(campo))
      return [campo, valor === '' ? null : Number(valor)]
    }))
    const { anticipacionMinimaMin, anticipacionMaximaMin, maxReservasPorPeriodo } = valores
    const periodo = datos.get('periodo') || null
    if (anticipacionMinimaMin !== null && anticipacionMaximaMin !== null && anticipacionMaximaMin < anticipacionMinimaMin) {
      validarCampo(formulario, 'anticipacionMaximaMin', 'La anticipación máxima debe ser igual o mayor que la mínima.')
      return
    }
    if ((maxReservasPorPeriodo === null) !== (periodo === null)) {
      validarCampo(formulario, 'periodo', 'Completa el cupo y el período, o deja ambos vacíos.')
      return
    }
    setPublicando(true)
    setErrorPublicar('')
    setAviso('')
    try {
      const version = await ejecutar<Politica>({
        metodo: 'POST', ruta,
        datos: {
          ...valores, periodo, activarAhora: !programar,
          vigenteDesde: programar ? conHoraBolivia(String(datos.get('vigenteDesde'))) : null,
        },
      })
      setIdSeleccionado(version.id)
      setAviso(programar ? 'Política programada.' : 'Política publicada y vigente.')
      setOrigenBorrador(null)
      setRevisionBorrador(actual => actual + 1)
      setProgramar(false)
      actualizar()
    } catch (error) {
      setErrorPublicar(mensaje(error))
    } finally {
      setPublicando(false)
    }
  }

  return (
    <div className="politicas">
      <section className="tarjeta contenido">
        <header className="fila titulo-seccion">
          <h3>Versiones publicadas</h3>
          <button type="button" className="secundario" onClick={actualizar} disabled={actualizando || publicando}>
            Actualizar
          </button>
        </header>
        {actualizando && <p role="status">Consultando políticas…</p>}
        {errorConsulta && <ErrorConsulta error={errorConsulta} reintentar={actualizar} />}
        {lista && !lista.vigenteId && <p role="status">Aún no hay una política vigente.</p>}
        {lista && publicada && (
          <>
            <div className="selector-gestion">
              <label htmlFor="version-politica">Versión publicada</label>
              <select id="version-politica" value={publicada.id} disabled={publicando}
                onChange={evento => setIdSeleccionado(evento.target.value)}>
                {lista.versiones.map(version => (
                  <option key={version.id} value={version.id}>
                    {estadoVersion(version, lista)} · {fechaHoraBolivia(version.vigenteDesde)}
                  </option>
                ))}
              </select>
            </div>
            <div className="politica-guardada" aria-live="polite">
              <header className="fila titulo-seccion">
                <strong className={`estado ${publicada.id === lista.vigenteId ? 'libre' : ''}`}>
                  {estadoVersion(publicada, lista)}
                </strong>
                <button type="button" className="secundario" disabled={publicando} onClick={() => {
                  setOrigenBorrador(publicada)
                  setRevisionBorrador(actual => actual + 1)
                  setProgramar(false)
                  setErrorPublicar('')
                  setAviso('')
                }}>Copiar límites al formulario</button>
              </header>
              <dl>
                <div><dt>Inicio de vigencia</dt><dd>{fechaHoraBolivia(publicada.vigenteDesde)}</dd></div>
                <div><dt>Publicada el</dt><dd>{fechaHoraBolivia(publicada.publicadoEn)}</dd></div>
                {limites.map(({ campo, etiqueta }) => (
                  <div key={campo}><dt>{etiqueta}</dt><dd>{publicada[campo] ?? 'Sin límite'}</dd></div>
                ))}
                <div><dt>Período</dt><dd>{publicada.periodo ? periodos[publicada.periodo] : 'Sin período'}</dd></div>
              </dl>
            </div>
          </>
        )}
      </section>
      <section className="tarjeta contenido">
        <h3>Publicar nueva política</h3>
        <p className="nota" id="ayuda-politica">Los límites vacíos quedan sin tope. Las fechas se interpretan en hora de Bolivia.</p>
        <form key={revisionBorrador} onSubmit={publicar} onInput={evento => {
          for (const nombre of ['anticipacionMaximaMin', 'periodo']) {
            const campo = evento.currentTarget.elements.namedItem(nombre)
            if (campo instanceof HTMLInputElement || campo instanceof HTMLSelectElement) campo.setCustomValidity('')
          }
        }} aria-describedby="ayuda-politica">
          <fieldset disabled={publicando}>
            <div className="campos">
              <div>
                <label htmlFor="modo-vigencia">Inicio de vigencia</label>
                <select id="modo-vigencia" value={programar ? 'programada' : 'inmediata'}
                  onChange={evento => setProgramar(evento.target.value === 'programada')}>
                  <option value="inmediata">Activar ahora</option>
                  <option value="programada">Programar</option>
                </select>
              </div>
              {programar && <label>Vigente desde<input type="datetime-local" name="vigenteDesde" required /></label>}
              {limites.map(({ campo, etiqueta, min }) => (
                <label key={campo}>{etiqueta}<input type="number" name={campo} min={min}
                  defaultValue={origenBorrador?.[campo] ?? undefined} /></label>
              ))}
              <div>
                <label htmlFor="periodo-politica">Período</label>
                <select id="periodo-politica" name="periodo" defaultValue={origenBorrador?.periodo ?? ''}>
                  <option value="">Sin período</option>
                  {Object.entries(periodos).map(([valor, etiqueta]) => <option value={valor} key={valor}>{etiqueta}</option>)}
                </select>
              </div>
            </div>
            <button>{publicando ? 'Publicando…' : 'Publicar política'}</button>
          </fieldset>
          {errorPublicar && <p className="error" role="alert">{errorPublicar}</p>}
          {aviso && <p className="exito" role="status">{aviso}</p>}
        </form>
      </section>
    </div>
  )
}

function validarCampo(formulario: HTMLFormElement, nombre: string, error: string) {
  const campo = formulario.elements.namedItem(nombre)
  if (campo instanceof HTMLInputElement || campo instanceof HTMLSelectElement) {
    campo.setCustomValidity(error)
    campo.reportValidity()
  }
}
