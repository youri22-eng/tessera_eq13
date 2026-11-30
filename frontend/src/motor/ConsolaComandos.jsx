import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  ejecutarComandos,
  obtenerHistorialComandos,
  obtenerNotificacionesSistema,
  obtenerSimbolos,
} from "../services/motorService";
import "./ConsolaComandos.css";

export default function ConsolaComandos() {
  const navigate = useNavigate();
  const [simbolos, setSimbolos] = useState([]);
  const [filtroTipo, setFiltroTipo] = useState("TODOS");
  const [script, setScript] = useState("LISTAR EVENTOS");
  const [respuesta, setRespuesta] = useState(null);
  const [historial, setHistorial] = useState([]);
  const [notificaciones, setNotificaciones] = useState([]);
  const [tabActiva, setTabActiva] = useState("resultado");
  const [cargando, setCargando] = useState(true);
  const [ejecutando, setEjecutando] = useState(false);
  const [errorRed, setErrorRed] = useState("");

  const user = useMemo(() => {
    try {
      return JSON.parse(localStorage.getItem("user") || "null");
    } catch {
      return null;
    }
  }, []);

  const rutaVolver =
    user?.rol === "ROLE_ADMIN" ? "/admin/dashboard" : "/empresa/dashboard";

  const primerEvento = useMemo(
    () => simbolos.find((s) => s.tipo === "EVENTO")?.identificador || "evento1",
    [simbolos]
  );

  const primerBoleto = useMemo(
    () => simbolos.find((s) => s.tipo === "BOLETO")?.identificador || "boleto1",
    [simbolos]
  );

  const ejemplos = useMemo(
    () => [
      {
        label: "Control + Condicional",
        code: `PAUSAR ${primerEvento}\nCONSULTAR ${primerEvento}\nSI ${primerEvento} == PAUSADO ENTONCES NOTIFICAR "Evento pausado desde TesseraScript"`,
      },
      {
        label: "Optimización IR",
        code: `PAUSAR ${primerEvento}\nPAUSAR ${primerEvento}\nPUBLICAR ${primerEvento}\nFIJAR_PRECIO ${primerBoleto} A 500\nFIJAR_PRECIO ${primerBoleto} A 750`,
      },
      {
        label: "Correo SMTP",
        code: `ENVIAR CORREO A "cliente1@tessera.com" MENSAJE "Tu evento en Tessera fue actualizado"`,
      },
      {
        label: "Error semántico",
        code: `PUBLICAR ${primerBoleto}`,
      },
      {
        label: "Error sintáctico",
        code: `PUBLICAR`,
      },
      {
        label: "Error léxico",
        code: `PUBLICAR ${primerEvento}@`,
      },
    ],
    [primerEvento, primerBoleto]
  );

  async function cargarEstadoInicial() {
    setCargando(true);
    setErrorRed("");
    try {
      const [simData, histData, notifData] = await Promise.all([
        obtenerSimbolos(),
        obtenerHistorialComandos(),
        obtenerNotificacionesSistema(),
      ]);
      setSimbolos(simData || []);
      setHistorial(histData || []);
      setNotificaciones(notifData || []);
    } catch (err) {
      console.error("Error al cargar el motor de comandos:", err);
      setErrorRed("No se pudo conectar con el motor de comandos. Verifica tu sesión (ADMIN o EMPRESA).");
    } finally {
      setCargando(false);
    }
  }

  useEffect(() => {
    cargarEstadoInicial();
  }, []);

  const simbolosFiltrados = useMemo(() => {
    if (filtroTipo === "TODOS") return simbolos;
    return simbolos.filter((s) => s.tipo === filtroTipo);
  }, [simbolos, filtroTipo]);

  const handleEjecutar = async () => {
    if (!script.trim()) return;
    setEjecutando(true);
    setErrorRed("");
    try {
      const res = await ejecutarComandos(script);
      setRespuesta(res);
      if (res.tablaSimbolos) {
        setSimbolos(res.tablaSimbolos);
      }
      const [histData, notifData] = await Promise.all([
        obtenerHistorialComandos(),
        obtenerNotificacionesSistema(),
      ]);
      setHistorial(histData || []);
      setNotificaciones(notifData || []);
      setTabActiva("resultado");
    } catch (err) {
      console.error("Error ejecutando script:", err);
      setErrorRed(err.response?.data?.message || "Error al ejecutar las instrucciones.");
    } finally {
      setEjecutando(false);
    }
  };

  const insertarIdentificador = (id) => {
    setScript((prev) => (prev.trim() ? `${prev} ${id}` : `CONSULTAR ${id}`));
  };

  return (
    <div className="motor-page">
      <div className="motor-topbar">
        <span className="motor-logo" onClick={() => navigate("/")}>
          Tessera
        </span>
        <div className="motor-nav-right">
          <button className="motor-back-btn" onClick={() => navigate(rutaVolver)}>
            Volver al panel
          </button>
        </div>
      </div>

      <div className="motor-header">
        <h1 className="motor-title">Consola TesseraScript</h1>
        <p className="motor-subtitle">
          Motor de interpretación y ejecución de instrucciones sobre eventos y boletos (Lexer · Parser/AST · Semántico · IR · Optimizador · VM)
        </p>
      </div>

      {errorRed && <div className="motor-status-banner error">{errorRed}</div>}

      <div className="motor-grid">
        <div className="motor-card">
          <div className="motor-card-header">
            <h2 className="motor-card-title">Tabla de símbolos ({simbolos.length})</h2>
            <div className="motor-filter-pills">
              {["TODOS", "EVENTO", "BOLETO"].map((tipo) => (
                <button
                  key={tipo}
                  className={`motor-pill ${filtroTipo === tipo ? "active" : ""}`}
                  onClick={() => setFiltroTipo(tipo)}
                >
                  {tipo === "TODOS" ? "Todos" : tipo === "EVENTO" ? "Eventos" : "Boletos"}
                </button>
              ))}
            </div>
          </div>

          {cargando ? (
            <p className="motor-empty">Cargando catálogo...</p>
          ) : simbolosFiltrados.length === 0 ? (
            <p className="motor-empty">No hay eventos o boletos registrados en tu catálogo.</p>
          ) : (
            <div className="motor-symbol-list">
              {simbolosFiltrados.map((s) => (
                <div
                  key={s.identificador}
                  className="motor-symbol-row"
                  title="Haz clic para insertar este identificador en la consola"
                  onClick={() => insertarIdentificador(s.identificador)}
                >
                  <div>
                    <div className="motor-symbol-id">{s.identificador}</div>
                    <div className="motor-symbol-desc">{s.descripcion}</div>
                  </div>
                  {s.tipo === "EVENTO" ? (
                    <span className={`motor-badge ${(s.estado || "").toLowerCase()}`}>
                      {s.estado}
                    </span>
                  ) : (
                    <span className="motor-badge boleto">
                      ${s.precio} · {s.stock} disp.
                    </span>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="motor-card">
          <div className="motor-card-header">
            <h2 className="motor-card-title">Consola de instrucciones</h2>
          </div>

          <div className="motor-examples">
            {ejemplos.map((ej) => (
              <button
                key={ej.label}
                type="button"
                className="motor-example-btn"
                onClick={() => setScript(ej.code)}
              >
                {ej.label}
              </button>
            ))}
          </div>

          <textarea
            className="motor-textarea"
            value={script}
            onChange={(e) => setScript(e.target.value)}
            placeholder={`Ejemplo:\nPAUSAR ${primerEvento}\nSI ${primerBoleto}.stock < 10 ENTONCES NOTIFICAR "Pocas entradas"`}
            spellCheck={false}
          />

          <div className="motor-actions">
            <span className="motor-hint">
              Comandos: PUBLICAR, PAUSAR, CANCELAR, FIJAR_PRECIO, FIJAR_STOCK, CONSULTAR, LISTAR, NOTIFICAR, ENVIAR CORREO, SI ... ENTONCES
            </span>
            <div className="motor-btn-group">
              <button
                type="button"
                className="motor-back-btn"
                onClick={() => {
                  setScript("");
                  setRespuesta(null);
                }}
              >
                Limpiar
              </button>
              <button
                type="button"
                className="motor-run-btn"
                disabled={ejecutando || !script.trim()}
                onClick={handleEjecutar}
              >
                {ejecutando ? "Ejecutando..." : "Ejecutar"}
              </button>
            </div>
          </div>

          {respuesta && (
            <div className={`motor-status-banner ${respuesta.exito ? "ok" : "error"}`}>
              {respuesta.exito ? (
                <>
                  <strong>Ejecución exitosa.</strong> IR original:{" "}
                  {respuesta.irOriginal?.length || 0} instrucciones · IR optimizado:{" "}
                  {respuesta.irOptimizado?.length || 0} instrucciones (
                  {respuesta.instruccionesEliminadas || 0} eliminadas).
                </>
              ) : (
                <>
                  <strong>Error en fase {respuesta.faseError}:</strong> {respuesta.mensajeError}
                </>
              )}
            </div>
          )}
        </div>
      </div>

      <div className="motor-card">
        <div className="motor-tabs">
          {[
            ["resultado", "Resultado y VM"],
            ["tokens", "1. Tokens"],
            ["ast", "2. AST"],
            ["semantico", "3. Semántico"],
            ["ir", "4-5. IR y Optimización"],
            ["historial", `Historial (${historial.length})`],
            ["notificaciones", `Notificaciones (${notificaciones.length})`],
          ].map(([id, label]) => (
            <button
              key={id}
              className={`motor-pill ${tabActiva === id ? "active" : ""}`}
              onClick={() => setTabActiva(id)}
            >
              {label}
            </button>
          ))}
        </div>

        {tabActiva === "resultado" && (
          <div>
            {!respuesta ? (
              <p className="motor-empty">Ejecuta una o más instrucciones para ver la salida del motor.</p>
            ) : !respuesta.exito ? (
              <div className="motor-output-item">
                <strong>Fase fallida:</strong> {respuesta.faseError} — {respuesta.mensajeError}
              </div>
            ) : (
              <div className="motor-output-list">
                {(respuesta.resultados || []).map((r, idx) => (
                  <div key={idx} className="motor-output-item">
                    <strong>[{r.operacion}]</strong> {r.mensaje || JSON.stringify(r)}
                    {Array.isArray(r.elementos) && r.elementos.length > 0 && (
                      <pre className="motor-pre" style={{ marginTop: 8 }}>
                        {JSON.stringify(r.elementos, null, 2)}
                      </pre>
                    )}
                  </div>
                ))}
                {respuesta.trazasEjecucion?.length > 0 && (
                  <div>
                    <p className="motor-hint" style={{ margin: "10px 0 6px" }}>
                      Trazas de la Máquina Virtual:
                    </p>
                    <pre className="motor-pre">{respuesta.trazasEjecucion.join("\n")}</pre>
                  </div>
                )}
              </div>
            )}
          </div>
        )}

        {tabActiva === "tokens" && (
          <div>
            {!respuesta?.tokens ? (
              <p className="motor-empty">Sin tokens generados aún.</p>
            ) : (
              <table className="motor-table">
                <thead>
                  <tr>
                    <th>#</th>
                    <th>Tipo de token</th>
                    <th>Lexema</th>
                    <th>Línea</th>
                    <th>Columna</th>
                  </tr>
                </thead>
                <tbody>
                  {respuesta.tokens.map((t, idx) => (
                    <tr key={idx}>
                      <td>{idx + 1}</td>
                      <td><code>{t.tipo}</code></td>
                      <td><code>{t.lexema === "\n" ? "\\n" : t.lexema || "EOF"}</code></td>
                      <td>{t.linea}</td>
                      <td>{t.columna}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        )}

        {tabActiva === "ast" && (
          <pre className="motor-pre">
            {respuesta?.ast ? JSON.stringify(respuesta.ast, null, 2) : "Sin AST generado aún."}
          </pre>
        )}

        {tabActiva === "semantico" && (
          <div className="motor-output-list">
            {!respuesta?.validacionesSemanticas?.length ? (
              <p className="motor-empty">Sin validaciones semánticas registradas aún.</p>
            ) : (
              <>
                {respuesta.validacionesSemanticas.map((v, i) => (
                  <div key={i} className="motor-output-item">{v}</div>
                ))}
                <pre className="motor-pre">
                  {JSON.stringify(respuesta.accionesSemanticas, null, 2)}
                </pre>
              </>
            )}
          </div>
        )}

        {tabActiva === "ir" && (
          <div>
            {!respuesta?.irOriginal ? (
              <p className="motor-empty">Sin código intermedio generado aún.</p>
            ) : (
              <>
                <div className="motor-ir-compare">
                  <div>
                    <p className="motor-hint" style={{ marginBottom: 6 }}>
                      IR Original ({respuesta.irOriginal.length} instrucciones)
                    </p>
                    <pre className="motor-pre">{respuesta.irOriginal.join("\n")}</pre>
                  </div>
                  <div>
                    <p className="motor-hint" style={{ marginBottom: 6 }}>
                      IR Optimizado ({respuesta.irOptimizado.length} instrucciones)
                    </p>
                    <pre className="motor-pre">{respuesta.irOptimizado.join("\n")}</pre>
                  </div>
                </div>
                <div className="motor-output-list" style={{ marginTop: 12 }}>
                  {(respuesta.optimizacionesAplicadas || []).length === 0 ? (
                    <div className="motor-output-item">
                      No se detectaron instrucciones redundantes ni asignaciones sobrescritas en este script.
                    </div>
                  ) : (
                    respuesta.optimizacionesAplicadas.map((opt, idx) => (
                      <div key={idx} className="motor-output-item">{opt}</div>
                    ))
                  )}
                </div>
              </>
            )}
          </div>
        )}

        {tabActiva === "historial" && (
          <table className="motor-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Script</th>
                <th>Estado</th>
                <th>IR (Orig → Opt)</th>
                <th>Resumen</th>
              </tr>
            </thead>
            <tbody>
              {historial.length === 0 ? (
                <tr><td colSpan={5} className="motor-empty">Sin ejecuciones registradas.</td></tr>
              ) : (
                historial.map((h) => (
                  <tr key={h.id}>
                    <td>{h.id}</td>
                    <td><code>{h.script}</code></td>
                    <td>{h.exito ? "OK" : `ERROR (${h.faseError})`}</td>
                    <td>{h.instruccionesOriginales} → {h.instruccionesOptimizadas}</td>
                    <td>{h.resumen}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        )}

        {tabActiva === "notificaciones" && (
          <div className="motor-output-list">
            {notificaciones.length === 0 ? (
              <p className="motor-empty">No hay notificaciones registradas con NOTIFICAR.</p>
            ) : (
              notificaciones.map((n) => (
                <div key={n.id} className="motor-output-item">
                  <strong>#{n.id}</strong> — {n.mensaje}
                </div>
              ))
            )}
          </div>
        )}
      </div>
    </div>
  );
}
