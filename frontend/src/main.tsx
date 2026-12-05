import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { createRoot } from 'react-dom/client'
import { api, ejecutar, ErrorApi, mensaje } from './api'
import type { Sesion } from './api'
import { PanelSalas } from './PanelSalas'
import './styles.css'

function App() {
  const [sesion, setSesion] = useState<Sesion | null | undefined>(undefined)
  const [error, setError] = useState('')
  const [ocupado, setOcupado] = useState(false)

  useEffect(() => {
    void api<Sesion>('/api/auth/me')
      .then(setSesion)
      .catch(error => {
        if (!(error instanceof ErrorApi && error.estado === 401)) setError(mensaje(error))
        setSesion(null)
      })
  }, [])

  async function ingresar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    const datos = Object.fromEntries(new FormData(evento.currentTarget))
    setError('')
    setOcupado(true)
    try {
      setSesion(await ejecutar<Sesion>({ metodo: 'POST', ruta: '/api/auth/login', datos }))
    } catch (error) {
      setError(mensaje(error))
    } finally {
      setOcupado(false)
    }
  }

  async function salir() {
    setOcupado(true)
    setError('')
    try {
      await ejecutar({ metodo: 'POST', ruta: '/api/auth/logout' })
      setSesion(null)
    } catch (error) {
      setError(mensaje(error))
    } finally {
      setOcupado(false)
    }
  }

  return (
    <>
      <header className="encabezado">
        <a className="marca" href="/">Atari UPB</a>
        {sesion && (
          <div className="sesion">
            <span>{sesion.nombreCompleto}</span>
            <button className="secundario" disabled={ocupado} onClick={() => void salir()}>Cerrar sesión</button>
          </div>
        )}
      </header>
      <main>
        <h1>Gestión de salas</h1>
        {error && <p className="error" role="alert">{error}</p>}
        {sesion === undefined && <p role="status">Consultando sesión…</p>}
        {sesion === null && (
          <form className="tarjeta acceso" onSubmit={ingresar}>
            <label>Código universitario<input name="codigoUniversitario" autoComplete="username" required /></label>
            <label>Contraseña<input name="credencial" type="password" autoComplete="current-password" required /></label>
            <button disabled={ocupado}>Iniciar sesión</button>
          </form>
        )}
        {sesion && !sesion.esGestor && <p role="alert">Ingresa con una cuenta de gestor para administrar salas.</p>}
        {sesion?.esGestor && <PanelSalas />}
      </main>
    </>
  )
}

createRoot(document.getElementById('root')!).render(<App />)
