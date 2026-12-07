import { useEffect, useId, useRef, useState } from 'react'
import type { KeyboardEvent } from 'react'
import { fechaNumerica } from './ui'

const mesVisible = new Intl.DateTimeFormat('es-BO', { month: 'long', year: 'numeric', timeZone: 'UTC' })
const fechaAccesible = new Intl.DateTimeFormat('es-BO', { dateStyle: 'full', timeZone: 'UTC' })
const diasSemana = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom']
const diaMs = 86_400_000
const aFecha = (iso: string) => new Date(`${iso}T00:00:00Z`)
const aIso = (fecha: Date) => fecha.toISOString().slice(0, 10)
const sumarDias = (fecha: Date, dias: number) => new Date(fecha.getTime() + dias * diaMs)

function moverMes(fecha: Date, meses: number) {
  const nuevoMes = new Date(Date.UTC(fecha.getUTCFullYear(), fecha.getUTCMonth() + meses, 1))
  const ultimoDia = new Date(Date.UTC(nuevoMes.getUTCFullYear(), nuevoMes.getUTCMonth() + 1, 0)).getUTCDate()
  nuevoMes.setUTCDate(Math.min(fecha.getUTCDate(), ultimoDia))
  return nuevoMes
}

export function SelectorFecha({ valor, minimo, cambiar, deshabilitado }: {
  valor: string; minimo: string; cambiar: (fecha: string) => void; deshabilitado: boolean
}) {
  const [abierto, setAbierto] = useState(false)
  const [cursor, setCursor] = useState(valor)
  const id = useId()
  const contenedor = useRef<HTMLDivElement>(null)
  const boton = useRef<HTMLButtonElement>(null)
  const diaActivo = useRef<HTMLButtonElement>(null)
  const enfocarDia = useRef(false)
  const foco = aFecha(cursor)
  const primerDia = new Date(Date.UTC(foco.getUTCFullYear(), foco.getUTCMonth(), 1))
  const separacion = (primerDia.getUTCDay() + 6) % 7
  const longitud = new Date(Date.UTC(foco.getUTCFullYear(), foco.getUTCMonth() + 1, 0)).getUTCDate()
  const mesAnteriorPermitido = aIso(primerDia).slice(0, 7) > minimo.slice(0, 7)

  useEffect(() => {
    if (abierto && enfocarDia.current) {
      diaActivo.current?.focus()
      enfocarDia.current = false
    }
  }, [abierto, cursor])

  useEffect(() => {
    if (!abierto) return
    function cerrarAlPulsarFuera(evento: PointerEvent) {
      if (evento.target instanceof Node && !contenedor.current?.contains(evento.target)) setAbierto(false)
    }
    document.addEventListener('pointerdown', cerrarAlPulsarFuera)
    return () => document.removeEventListener('pointerdown', cerrarAlPulsarFuera)
  }, [abierto])

  function mover(fecha: Date, enfocar: boolean) {
    const iso = aIso(fecha)
    const destino = iso < minimo ? minimo : iso
    if (destino !== cursor) {
      enfocarDia.current = enfocar
      setCursor(destino)
    }
  }

  function manejarTeclado(evento: KeyboardEvent<HTMLDivElement>) {
    if (evento.key === 'Escape' && abierto) {
      evento.preventDefault()
      setAbierto(false)
      boton.current?.focus()
      return
    }
    if (!(evento.target instanceof HTMLButtonElement) || !evento.target.hasAttribute('data-dia')) return
    let destino: Date
    switch (evento.key) {
      case 'ArrowLeft': destino = sumarDias(foco, -1); break
      case 'ArrowRight': destino = sumarDias(foco, 1); break
      case 'ArrowUp': destino = sumarDias(foco, -7); break
      case 'ArrowDown': destino = sumarDias(foco, 7); break
      case 'Home': destino = sumarDias(foco, -((foco.getUTCDay() + 6) % 7)); break
      case 'End': destino = sumarDias(foco, 6 - ((foco.getUTCDay() + 6) % 7)); break
      case 'PageUp': destino = moverMes(foco, evento.shiftKey ? -12 : -1); break
      case 'PageDown': destino = moverMes(foco, evento.shiftKey ? 12 : 1); break
      default: return
    }
    evento.preventDefault()
    mover(destino, true)
  }

  return (
    <div className="selector-fecha fecha-disponibilidad" ref={contenedor} onKeyDown={manejarTeclado}
      onBlur={evento => {
        if (evento.relatedTarget && !evento.currentTarget.contains(evento.relatedTarget)) setAbierto(false)
      }}>
      <span id={`${id}-etiqueta`} className="etiqueta-fecha">Fecha</span>
      <button type="button" className="secundario boton-fecha" ref={boton}
        disabled={deshabilitado}
        aria-labelledby={`${id}-etiqueta ${id}-valor`} aria-haspopup="dialog"
        aria-expanded={abierto} aria-controls={abierto ? `${id}-calendario` : undefined}
        onClick={() => {
          if (abierto) {
            setAbierto(false)
          } else {
            enfocarDia.current = true
            setCursor(valor < minimo ? minimo : valor)
            setAbierto(true)
          }
        }}>
        <time id={`${id}-valor`} dateTime={valor}>{fechaNumerica(valor)}</time>
        <span className="icono-calendario" aria-hidden="true" />
      </button>
      {abierto && !deshabilitado && (
        <div id={`${id}-calendario`} className="tarjeta calendario-fecha"
          role="dialog" aria-label="Calendario para elegir la fecha">
          <div className="cabecera-calendario">
            <button type="button" className="secundario" aria-label="Mes anterior"
              aria-disabled={!mesAnteriorPermitido} onClick={() => {
                if (mesAnteriorPermitido) mover(moverMes(foco, -1), false)
              }}>‹</button>
            <strong aria-live="polite">{mesVisible.format(foco)}</strong>
            <button type="button" className="secundario" aria-label="Mes siguiente"
              onClick={() => mover(moverMes(foco, 1), false)}>›</button>
          </div>
          <div className="dias-calendario" role="group" aria-label="Días del mes">
            {diasSemana.map(diaSemana => <span key={diaSemana} aria-hidden="true">{diaSemana}</span>)}
            {Array.from({ length: separacion }, (_, indice) => <span key={`vacio-${indice}`} aria-hidden="true" />)}
            {Array.from({ length: longitud }, (_, indice) => {
              const fecha = sumarDias(primerDia, indice)
              const iso = aIso(fecha)
              return (
                <button key={iso} type="button" data-dia="" disabled={iso < minimo}
                  ref={iso === cursor ? diaActivo : undefined} tabIndex={iso === cursor ? 0 : -1}
                  aria-current={iso === minimo ? 'date' : undefined} aria-pressed={iso === valor}
                  aria-label={fechaAccesible.format(fecha)} onClick={() => {
                    cambiar(iso)
                    setAbierto(false)
                    boton.current?.focus()
                  }}>{indice + 1}</button>
              )
            })}
          </div>
        </div>
      )}
    </div>
  )
}
