import api from "./api";

export async function ejecutarComandos(script) {
  const { data } = await api.post("/api/motor/ejecutar", { script });
  return data;
}

export async function obtenerSimbolos() {
  const { data } = await api.get("/api/motor/simbolos");
  return data;
}

export async function obtenerHistorialComandos() {
  const { data } = await api.get("/api/motor/historial");
  return data;
}

export async function obtenerNotificacionesSistema() {
  const { data } = await api.get("/api/motor/notificaciones");
  return data;
}
