import { useId, useState } from 'react'
import type { FormEvent } from 'react'
import { ejecutar, mensaje } from './api'

export function ReporteSala({ salaId, ocupado, cambiarOcupado }: {
  salaId: string; ocupado: boolean; cambiarOcupado: (valor: boolean) => void
}) {
  const id = useId()
  const [abierto, setAbierto] = useState(false)
  const [enviado, setEnviado] = useState(false)
  const [error, setError] = useState('')

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    if (ocupado) return
    const datos = Object.fromEntries(new FormData(evento.currentTarget))
    setError('')
    cambiarOcupado(true)
    try {
      await ejecutar({ metodo: 'POST', ruta: `/api/salas/${salaId}/incidencias`, datos })
      setAbierto(false)
      setEnviado(true)
    } catch (error) {
      setError(mensaje(error))
    } finally {
      cambiarOcupado(false)
    }
  }

  return <div className="acciones-gestion-reserva reporte-sala">
    <button type="button" className="secundario" disabled={ocupado} aria-expanded={abierto}
      aria-controls={abierto ? id : undefined} onClick={() => { setAbierto(!abierto); setError(''); setEnviado(false) }}>
      {abierto ? 'Cerrar reporte' : 'Reportar una incidencia'}
    </button>
    {enviado && <p className="exito" role="status">Reporte anónimo enviado.</p>}
    {abierto && <form id={id} aria-label="Reporte anónimo" onSubmit={enviar}>
      <fieldset disabled={ocupado}>
        <div><label htmlFor={`${id}-tipo`}>Tipo de incidencia</label>
          <select id={`${id}-tipo`} name="tipo" required defaultValue="">
            <option value="" disabled>Elige una opción</option>
            <option value="mal_uso">Mal uso de la sala</option>
            <option value="desuso">Sala reservada aparentemente vacía</option>
          </select>
        </div>
        <label>¿Qué observaste ahora? (opcional)<textarea name="detalle" rows={3} maxLength={500} /></label>
        <p className="nota">El reporte es anónimo. Describe lo ocurrido sin incluir nombres ni códigos.</p>
        {error && <p className="error" role="alert">{error}</p>}
        <div><button>Enviar reporte anónimo</button></div>
      </fieldset>
    </form>}
  </div>
}
