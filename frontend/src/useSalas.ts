import { useEffect, useState } from 'react'
import { api, mensaje } from './api'
import type { FichaSala, Sala } from './api'

type Fichas = Record<string, { ficha: FichaSala } | { error: string }>

export function useSalas(ruta: string, revision: number, cargarFichas = true) {
  const [salas, setSalas] = useState<Sala[] | null>(null)
  const [fichas, setFichas] = useState<Fichas>({})
  const [error, setError] = useState('')

  useEffect(() => {
    const controlador = new AbortController()
    const { signal } = controlador
    setError('')
    void api<Sala[]>(ruta, { signal }).then(catalogo => {
      if (signal.aborted) return
      setSalas(catalogo)
      setFichas({})
      if (!cargarFichas) return
      for (const sala of catalogo) {
        void api<FichaSala>(`/api/salas/${sala.id}`, { signal })
          .then(ficha => {
            if (!signal.aborted) setFichas(actual => ({ ...actual, [sala.id]: { ficha } }))
          })
          .catch(error => {
            if (!signal.aborted) setFichas(actual => ({ ...actual, [sala.id]: { error: mensaje(error) } }))
          })
      }
    }).catch(error => {
      if (!signal.aborted) setError(mensaje(error))
    })
    return () => controlador.abort()
  }, [ruta, revision, cargarFichas])

  return { salas, fichas, error }
}
