import { useId } from 'react'
import type { Sala } from './api'

const pisoDos = [
  { clase: 'ala-izquierda', letras: ['H', 'D'] },
  { clase: 'ala-central', letras: ['G', 'F', 'C', 'B'] },
  { clase: 'ala-derecha', letras: ['E', 'A'] },
]
const biblioteca = ['A', 'B', 'C', 'D']

export function MapaSalas({ salas, salaActiva, elegirSala, deshabilitado }: {
  salas: Sala[]; salaActiva?: string; elegirSala: (id: string, boton: HTMLButtonElement) => void; deshabilitado: boolean
}) {
  const id = useId()
  const porCodigo = new Map(salas.map(sala => [sala.codigo, sala]))

  function recinto(prefijo: 'P2' | 'BIB', letra: string) {
    const codigo = `${prefijo}-${letra}`
    const sala = porCodigo.get(codigo)
    if (!sala) {
      const nombre = prefijo === 'P2' ? `Sala de estudio ${letra}` : `Sala de lectura ${letra}`
      return <span key={codigo} className="recinto sin-registro" title={`${nombre} sin registrar`}>
        <span className="letra-recinto">{letra}</span>
      </span>
    }

    return (
      <button key={codigo} type="button" className={`recinto ${sala.habilitada ? '' : 'deshabilitada'}`}
        disabled={deshabilitado}
        aria-current={sala.id === salaActiva ? 'true' : undefined}
        aria-label={sala.habilitada ? sala.nombre : `${sala.nombre}, deshabilitada`}
        onClick={evento => elegirSala(sala.id, evento.currentTarget)}>
        <span className="letra-recinto">{letra}</span>
        {sala.id === salaActiva && <span className="marca-recinto" aria-hidden="true">✓</span>}
      </button>
    )
  }

  return (
    <section className="mapa-salas" aria-labelledby={id}>
      <h2 id={id}>Mapa de salas</h2>
      <p className="nota">Selecciona una sala para consultar sus horarios.</p>
      <section className="zona-mapa zona-piso" aria-labelledby={`${id}-piso`}>
        <h3 id={`${id}-piso`}>Piso 2</h3>
        <div className="plano-piso">
          {pisoDos.map(({ clase, letras }) => (
            <div className={`ala-mapa ${clase}`} key={clase}>
              {letras.map(letra => recinto('P2', letra))}
            </div>
          ))}
        </div>
      </section>
      <section className="zona-mapa zona-biblioteca" aria-labelledby={`${id}-biblioteca`}>
        <h3 id={`${id}-biblioteca`}>Biblioteca</h3>
        <div className="plano-biblioteca">
          <div className="banda-biblioteca">
            {biblioteca.map(letra => recinto('BIB', letra))}
          </div>
        </div>
      </section>
    </section>
  )
}
