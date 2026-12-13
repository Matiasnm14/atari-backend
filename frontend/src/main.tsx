import { useEffect, useLayoutEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { createRoot } from 'react-dom/client'
import { api, ejecutar, ErrorApi } from './api'
import type { Sesion } from './api'
import { CatalogoSalas } from './CatalogoSalas'
import { MisReservas } from './MisReservas'
import { PanelSalas } from './PanelSalas'
import { fechaHoraBolivia } from './ui'
import './styles.css'

function App() {
  const [sesion, setSesion] = useState<Sesion | null | undefined>(undefined)
  const [error, setError] = useState('')
  const [errorCredenciales, setErrorCredenciales] = useState(false)
  const [ocupado, setOcupado] = useState(false)
  const [mostrarClave, setMostrarClave] = useState(false)
  const [menuAbierto, setMenuAbierto] = useState(false)
  const [seccion, setSeccion] = useState<'salas' | 'reservas'>('salas')
  const [confirmando, setConfirmando] = useState(false)
  const [revisionDisponibilidad, setRevisionDisponibilidad] = useState(0)
  const tituloIngreso = useRef<HTMLHeadingElement>(null)
  const reenfocarIngreso = useRef(false)
  const enfocarContenido = useRef(false)
  const usuarioEstudiante = sesion && !sesion.esGestor ? sesion.usuarioId : null
  const finSuspension = sesion?.suspendidoHasta
  const inicioSuspension = sesion?.proximaSuspensionEn
  const cambioSuspension = finSuspension ?? inicioSuspension

  useEffect(() => {
    const controlador = new AbortController()
    function sesionVencida() {
      reenfocarIngreso.current = true
      setSesion(null)
      setMenuAbierto(false)
      setMostrarClave(false)
      setConfirmando(false)
      setError('Tu sesión venció. Ingresa para continuar.')
    }
    window.addEventListener('atari:sesion-vencida', sesionVencida)
    void api<Sesion>('/api/auth/me', { signal: controlador.signal }).then(setSesion).catch(error => {
      if (controlador.signal.aborted) return
      if (!(error instanceof ErrorApi && error.estado === 401)) {
        setError('No se pudo consultar la sesión. Intenta ingresar de nuevo.')
      }
      setSesion(null)
    })
    return () => {
      controlador.abort()
      window.removeEventListener('atari:sesion-vencida', sesionVencida)
    }
  }, [])

  useEffect(() => {
    if (sesion === null && reenfocarIngreso.current) {
      tituloIngreso.current?.focus()
      reenfocarIngreso.current = false
    }
  }, [sesion])

  useEffect(() => {
    if (!usuarioEstudiante) return
    let solicitud: AbortController | undefined
    let temporizador: number | undefined
    async function consultarSesion() {
      solicitud?.abort()
      const controlador = new AbortController()
      solicitud = controlador
      try {
        const datos = await api<Sesion>('/api/auth/me', { signal: controlador.signal })
        if (!controlador.signal.aborted) setSesion(actual => actual?.usuarioId === datos.usuarioId ? datos : actual)
      } catch {
        // La consulta habitual de sesión volverá a ejecutarse al regresar a la ventana.
      }
    }
    if (cambioSuspension) {
      const cambio = Date.parse(cambioSuspension)
      function consultarAlCambiar() {
        const demora = cambio - Date.now()
        if (demora <= 0) void consultarSesion()
        else temporizador = window.setTimeout(consultarAlCambiar, Math.min(demora, 2_147_483_647))
      }
      consultarAlCambiar()
    }
    window.addEventListener('focus', consultarSesion)
    window.addEventListener('atari:consultar-sesion', consultarSesion)
    return () => {
      solicitud?.abort()
      window.clearTimeout(temporizador)
      window.removeEventListener('focus', consultarSesion)
      window.removeEventListener('atari:consultar-sesion', consultarSesion)
    }
  }, [usuarioEstudiante, cambioSuspension])

  useLayoutEffect(() => {
    if (enfocarContenido.current) {
      document.getElementById('contenido-principal')?.focus({ preventScroll: true })
      window.scrollTo({ top: 0, behavior: 'instant' })
      enfocarContenido.current = false
    }
  }, [seccion])

  function navegar(destino: 'salas' | 'reservas') {
    if (seccion === destino || confirmando) return
    enfocarContenido.current = true
    setMenuAbierto(false)
    setSeccion(destino)
  }

  async function ingresar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    if (ocupado) return
    const datos = Object.fromEntries(new FormData(evento.currentTarget))
    setError('')
    setErrorCredenciales(false)
    setOcupado(true)
    try {
      setSesion(await ejecutar<Sesion>({ metodo: 'POST', ruta: '/api/auth/login', datos }))
      setSeccion('salas')
      setMostrarClave(false)
    } catch (error) {
      const invalido = error instanceof ErrorApi && error.estado === 401
      setErrorCredenciales(invalido)
      setError(invalido ? 'Código o contraseña incorrectos' : 'No se pudo iniciar sesión. Intenta ingresar de nuevo.')
    } finally {
      setOcupado(false)
    }
  }

  async function salir() {
    setOcupado(true)
    setError('')
    try {
      await ejecutar({ metodo: 'POST', ruta: '/api/auth/logout' })
      reenfocarIngreso.current = true
      setSesion(null)
      setMenuAbierto(false)
    } catch (error) {
      if (error instanceof ErrorApi && error.estado === 401) {
        reenfocarIngreso.current = true
        setSesion(null)
        setMenuAbierto(false)
      } else {
        setError('No se pudo cerrar la sesión. Intenta de nuevo.')
      }
    } finally {
      setOcupado(false)
    }
  }

  if (!sesion) {
    return (
      <main className="ingreso">
        <div className="marca-ingreso">
          <span className="marca">Atari UPB</span>
          <p>Salas de<br className="salto-ingreso" /> estudio</p>
        </div>
        <div className="zona-acceso">
          {sesion === undefined ? <p role="status">Consultando sesión…</p> : (
            <form className="tarjeta acceso" onSubmit={ingresar} aria-busy={ocupado}>
              <h1 ref={tituloIngreso} tabIndex={-1}>Iniciar sesión</h1>
              <label>Código universitario
                <input name="codigoUniversitario" autoComplete="username" autoCapitalize="none"
                  spellCheck={false} aria-invalid={errorCredenciales} required
                  aria-describedby={errorCredenciales ? 'error-ingreso' : undefined} />
              </label>
              <div className="campo-clave">
                <label htmlFor="credencial">Contraseña</label>
                <div className="control-clave">
                  <input id="credencial" name="credencial" type={mostrarClave ? 'text' : 'password'}
                    autoComplete="current-password" aria-invalid={errorCredenciales} required
                    aria-describedby={errorCredenciales ? 'error-ingreso' : undefined} />
                  <button type="button" className="ver-clave" aria-controls="credencial"
                    aria-label={mostrarClave ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                    onClick={() => setMostrarClave(!mostrarClave)}>{mostrarClave ? 'Ocultar' : 'Mostrar'}</button>
                </div>
              </div>
              {error && <p id="error-ingreso" className="error" role="alert">{error}</p>}
              <button type="submit" disabled={ocupado}>{ocupado ? 'Ingresando…' : 'Ingresar'}</button>
            </form>
          )}
        </div>
      </main>
    )
  }

  return (
    <>
      <a className="saltar" href="#contenido-principal">Ir al contenido</a>
      <header className={`encabezado superficie-oscura ${sesion.esGestor ? 'encabezado-gestion' : ''}`}>
        <div className="barra">
          <span className="marca">Atari UPB</span>
          {!sesion.esGestor && <nav className="nav-estudiante" aria-label="Estudiante">
            <button type="button" aria-current={seccion === 'salas' ? 'page' : undefined}
              disabled={confirmando} onClick={() => navegar('salas')}>Salas</button>
            <button type="button" aria-current={seccion === 'reservas' ? 'page' : undefined}
              disabled={confirmando} onClick={() => navegar('reservas')}>Mis reservas</button>
          </nav>}
          <button type="button" className="menu-sesion" aria-expanded={menuAbierto} aria-controls="sesion"
            onClick={() => setMenuAbierto(!menuAbierto)}>Menú</button>
          <div id="sesion" className={`sesion ${menuAbierto ? 'sesion-abierta' : ''}`}>
            <span>{sesion.nombreCompleto}</span>
            <button type="button" className="secundario" disabled={ocupado || confirmando}
              onClick={() => void salir()}>Cerrar sesión</button>
          </div>
        </div>
      </header>
      {error && <p className="error error-sesion" role="alert">{error}</p>}
      {finSuspension && <p className="advertencia error-sesion" role="status">
        Reservas suspendidas hasta el {fechaHoraBolivia(finSuspension)}.
      </p>}
      {!finSuspension && inicioSuspension && <p className="advertencia error-sesion" role="status">
        Suspensión de reservas programada para el {fechaHoraBolivia(inicioSuspension)}.
      </p>}
      {sesion.esGestor ? <PanelSalas /> : (
        <>
          <CatalogoSalas puedeReservar={sesion.puedeReservar} oculto={seccion === 'reservas'}
            confirmando={confirmando} cambiarConfirmando={setConfirmando} revisionDisponibilidad={revisionDisponibilidad} />
          {seccion === 'reservas' && <MisReservas puedeReservar={sesion.puedeReservar} confirmando={confirmando}
            cambiarConfirmando={setConfirmando} actualizarDisponibilidad={() => setRevisionDisponibilidad(actual => actual + 1)} />}
        </>
      )}
    </>
  )
}

createRoot(document.getElementById('root')!).render(<App />)
