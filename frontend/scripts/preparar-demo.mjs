const origen = process.env.ATARI_API_URL ?? 'http://127.0.0.1:8080'
const cuentas = [
  ['DEMO-G01', 'ATARI_DEMO_G01_CLAVE'],
  ['DEMO-E01', 'ATARI_DEMO_E01_CLAVE'],
  ['DEMO-E02', 'ATARI_DEMO_E02_CLAVE'],
  ['DEMO-E03', 'ATARI_DEMO_E03_CLAVE'],
]
const politicaDemo = {
  duracionMaxMin: 240, anticipacionMaximaMin: 4320, maxReservasPorPeriodo: 1, periodo: 'dia',
  anticipacionMinimaMin: null, maxReservasSimultaneas: null, plazoCancelacionMin: 30, plazoModificacionMin: 30,
}
const calendarioBolivia = new Intl.DateTimeFormat('sv-SE', { timeZone: 'America/La_Paz' })
const enBolivia = (fecha, hora) => `${fecha}T${hora}:00-04:00`

async function autenticar([codigoUniversitario, variableClave]) {
  const cookies = new Map()
  async function api(ruta, datos) {
    const cabeceras = {}
    if (datos !== undefined) {
      await api('/api/auth/csrf')
      cabeceras['Content-Type'] = 'application/json'
      cabeceras['X-XSRF-TOKEN'] = decodeURIComponent(cookies.get('XSRF-TOKEN') ?? '')
    }
    cabeceras.Cookie = Array.from(cookies, ([nombre, valor]) => `${nombre}=${valor}`).join('; ')
    const respuesta = await fetch(new URL(ruta, origen), {
      method: datos === undefined ? 'GET' : 'POST', headers: cabeceras,
      body: datos === undefined ? undefined : JSON.stringify(datos), signal: AbortSignal.timeout(10_000),
    })
    for (const cookie of respuesta.headers.getSetCookie()) {
      const par = cookie.split(';', 1)[0]
      const separador = par.indexOf('=')
      const nombre = par.slice(0, separador)
      const valor = par.slice(separador + 1)
      if (valor) cookies.set(nombre, valor)
      else cookies.delete(nombre)
    }
    if (!respuesta.ok) throw new Error(`${codigoUniversitario} · ${ruta} devolvió HTTP ${respuesta.status}.`)
    if (respuesta.status !== 204) return respuesta.json()
  }

  await api('/api/auth/login', { codigoUniversitario, credencial: process.env[variableClave] })
  return api
}

async function prepararHorario(gestor, salaId, diaSemana) {
  const ruta = '/api/gestion/horarios-sala'
  const horarios = await gestor(`${ruta}?salaId=${salaId}`)
  const abre = '08:00'
  const cierra = '17:00'
  if (!horarios.some(horario => horario.diaSemana === diaSemana
    && horario.abre.slice(0, 5) <= abre && horario.cierra.slice(0, 5) >= cierra)) {
    await gestor(ruta, { salaId, diaSemana, abre, cierra })
  }
}

async function estaLibre(estudiante, salaId, fecha, abre, cierra) {
  const datos = await estudiante(`/api/salas/${salaId}/disponibilidad?fecha=${fecha}`)
  const inicio = Date.parse(enBolivia(fecha, abre))
  const fin = Date.parse(enBolivia(fecha, cierra))
  return datos.franjas.some(franja => franja.estado === 'LIBRE'
    && Date.parse(franja.inicio) <= inicio && Date.parse(franja.fin) >= fin)
}

async function prepararDemo() {
  const faltantes = cuentas.map(([, variable]) => variable).filter(variable => !process.env[variable]?.trim())
  if (faltantes.length) throw new Error(`Exporta las claves ficticias antes de preparar la demo: ${faltantes.join(', ')}.`)

  const [gestor, laPaz, santaCruz, constancias] = await Promise.all(cuentas.map(autenticar))
  const [salas, reservasLaPaz, reservasSantaCruz, reservasDeEjemplo, politicas] = await Promise.all([
    laPaz('/api/salas'), laPaz('/api/reservas'), santaCruz('/api/reservas'),
    constancias('/api/reservas'), gestor('/api/gestion/politicas'),
  ])
  const salaA = salas.find(sala => sala.codigo === 'P2-A')
  const salaB = salas.find(sala => sala.codigo === 'P2-B')
  if (!salaA || !salaB) throw new Error('Las salas de estudio A y B deben estar habilitadas en la demo.')

  const diasOcupados = new Set([...reservasLaPaz, ...reservasSantaCruz].filter(reserva => reserva.estado === 'confirmada')
    .map(reserva => calendarioBolivia.format(new Date(reserva.inicio))))
  const ahora = Date.now()
  const fechas = [1, 2, 3].map(dias => calendarioBolivia.format(new Date(ahora + dias * 86_400_000)))
    .filter(fecha => !diasOcupados.has(fecha) && Date.parse(enBolivia(fecha, '09:00')) - ahora <= 72 * 3_600_000)

  let fechaElegida
  for (const fecha of fechas) {
    const diaSemana = new Date(`${fecha}T12:00:00Z`).getUTCDay() || 7
    await prepararHorario(gestor, salaA.id, diaSemana)
    if (await estaLibre(laPaz, salaA.id, fecha, '09:00', '13:00')) {
      fechaElegida = fecha
      await prepararHorario(gestor, salaB.id, diaSemana)
      break
    }
  }
  if (!fechaElegida) throw new Error('No se encontró una mañana con cuatro horas libres para ambas cuentas. Revisa las reservas y los cierres de la demo.')

  const vigente = politicas.versiones.find(version => version.id === politicas.vigenteId)
  if (!vigente || Object.entries(politicaDemo).some(([campo, valor]) => vigente[campo] !== valor)) {
    await gestor('/api/gestion/politicas', { ...politicaDemo, activarAhora: true })
  }

  if (await estaLibre(laPaz, salaA.id, fechaElegida, '13:00', '14:00')) {
    await gestor('/api/gestion/cierres-sala', {
      salaId: salaA.id, inicio: enBolivia(fechaElegida, '13:00'), fin: enBolivia(fechaElegida, '14:00'),
      motivo: 'Cierre de la presentación',
    })
  }

  if (!reservasDeEjemplo.some(reserva => reserva.estado === 'confirmada' && Date.parse(reserva.inicio) > ahora)
    && await estaLibre(constancias, salaB.id, fechaElegida, '10:00', '11:00')) {
    await constancias('/api/reservas', {
      salaId: salaB.id, inicio: enBolivia(fechaElegida, '10:00'), fin: enBolivia(fechaElegida, '11:00'),
    })
  }

  const fechaVisible = fechaElegida.split('-').reverse().join('/')
  console.log(`Demo preparada para el ${fechaVisible}. ${salaA.nombre} desde las 09:00 durante 1 a 4 h.`)
  console.log('Usa DEMO-E01 y DEMO-E02 para probar el conflicto. DEMO-G01 abre el panel y DEMO-E03 puede modificar o cancelar desde Mis reservas.')
}

prepararDemo().catch(error => {
  console.error(error.message)
  process.exitCode = 1
})
