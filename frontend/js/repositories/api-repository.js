import { http, httpBlob } from "../services/http-client.js";
import { AppError } from "../core/app-error.js";

const json = value => JSON.stringify(value);
const asItems = value => value?.items ?? value ?? [];
const toNumber = value => Number(value);

function userFromToken(response) {
  const user = response.usuario;
  return {
    id: String(user.userId),
    nombre: user.displayName,
    correo: user.email,
    rol: String(user.role).toLowerCase(),
    estado: "activo",
    token: response.accessToken,
    refreshToken: response.refreshToken,
    expiresInSeconds: response.expiresInSeconds
  };
}

function assignmentPayload(payload) {
  if (payload.asignaciones?.length) {
    return payload.asignaciones.map(value => {
      const [materiaId, nivelId] = String(value).split(":").map(toNumber);
      return { materiaId, nivelId };
    });
  }
  const materias = payload.materiasIds ?? [];
  const niveles = payload.nivelesIds ?? [];
  return materias.flatMap(materiaId => niveles.map(nivelId => ({ materiaId: toNumber(materiaId), nivelId: toNumber(nivelId) })));
}

function emptyOnForbidden(error) {
  if (error instanceof AppError && error.status === 403) return [];
  throw error;
}

export class ApiRepository {
  async login(payload) {
    return userFromToken(await http("/auth/login", { method: "POST", body: json(payload) }));
  }

  async registerStudent(payload) {
    await http("/auth/registro", {
      method: "POST",
      body: json({ nombreCompleto: payload.nombre, correo: payload.correo, contrasena: payload.contrasena })
    });
    return this.login({ correo: payload.correo, contrasena: payload.contrasena });
  }

  recoverPassword(payload) { return http("/auth/recuperar", { method: "POST", body: json(payload) }); }

  getDashboard(role) {
    if (role === "estudiante") return http("/estudiantes/me/dashboard");
    if (role === "docente") return http("/docentes/me/dashboard");
    return http("/reportes/dashboard?rol=ADMINISTRADOR");
  }

  async listTeachers() {
    return asItems(await http("/docentes?page=1&pageSize=100"))
      .map(item => ({ ...item, materias: Array.isArray(item.materias) ? item.materias : [] }));
  }
  createTeacher(payload) {
    return http("/docentes", {
      method: "POST",
      body: json({ nombreCompleto: payload.nombre, correo: payload.correo, contrasena: payload.contrasena, asignaciones: assignmentPayload(payload) })
    });
  }
  updateTeacher(id, payload) {
    return http(`/docentes/${id}`, {
      method: "PATCH",
      body: json({ nombreCompleto: payload.nombre, asignaciones: assignmentPayload(payload) })
    });
  }

  async listStudents() { return asItems(await http("/estudiantes?page=1&pageSize=100")); }
  updateStudent(id, payload) { return http(`/estudiantes/${id}`, { method: "PATCH", body: json({ nombreCompleto: payload.nombre }) }); }
  setUserStatus(userId, status) { return http(`/usuarios/${userId}/estado`, { method: "PATCH", body: json({ estado: status }) }); }
  deleteUser(userId) { return http(`/usuarios/${userId}`, { method: "DELETE" }); }

  async listLevels() { return asItems(await http("/niveles")); }
  createLevel(payload) { return http("/niveles", { method: "POST", body: json(payload) }); }
  deleteLevel(id) { return http(`/niveles/${id}`, { method: "DELETE" }); }
  async listSubjects() { return asItems(await http("/materias")); }
  createSubject(payload) { return http("/materias", { method: "POST", body: json({ nombre: payload.nombre, nivelIds: payload.nivelesIds.map(toNumber) }) }); }
  deleteSubject(id) { return http(`/materias/${id}`, { method: "DELETE" }); }

  async listPackages({ activeOnly = false } = {}) { return asItems(await http(`/paquetes?activos=${activeOnly}`)); }
  createPackage(payload) { return http("/paquetes", { method: "POST", body: json({ ...payload, duracionDias: Number(payload.duracionDias ?? 60) }) }); }
  updatePackage(id, payload) {
    return http(`/paquetes/${id}`, {
      method: "PATCH",
      body: json({
        ...payload,
        precio: Number(payload.precio),
        sesiones: Number(payload.sesiones),
        duracionDias: Number(payload.duracionDias)
      })
    });
  }
  setPackageActive(id, active) { return http(`/paquetes/${id}/estado`, { method: "PATCH", body: json({ activo: active }) }); }
  deletePackage(id) { return http(`/paquetes/${id}`, { method: "DELETE" }); }

  listProofs() { return http("/comprobantes"); }
  listMyProofs() { return http("/estudiantes/me/comprobantes"); }
  getProofImage(id) { return httpBlob(`/comprobantes/${id}/archivo`); }
  reviewProof(id, estado, motivo) { return http(`/comprobantes/${id}/revision`, { method: "PATCH", body: json({ estado, motivo }) }); }
  getCurrentPurchase() { return http("/estudiantes/me/compra-actual").catch(error => error instanceof AppError && error.status === 404 ? null : Promise.reject(error)); }
  selectPackage(_userId, packageId) { return http("/estudiantes/me/compras", { method: "POST", body: json({ paqueteId: toNumber(packageId) }) }); }
  uploadProof(_userId, metadata) {
    const form = new FormData();
    form.append("archivo", metadata.file, metadata.file.name);
    return http("/estudiantes/me/comprobantes", { method: "POST", body: form });
  }
  getTransferData() { return http("/datos-transferencia"); }
  updateTransferData(payload) { return http("/datos-transferencia", { method: "PUT", body: json(payload) }); }

  async listAvailabilities({ teacherId = "", availableOnly = false } = {}) {
    const query = new URLSearchParams();
    if (teacherId) query.set("docenteId", teacherId);
    if (availableOnly) query.set("soloDisponibles", "true");
    const path = query.toString() ? `/disponibilidades?${query}` : "/disponibilidades";
    const response = await http(path).catch(error => {
      if (error instanceof AppError && error.status === 403) return http("/docentes/me/disponibilidades");
      throw error;
    });
    return asItems(response);
  }
  async listMyAvailabilities() { return asItems(await http("/docentes/me/disponibilidades")); }
  createAvailability(_userId, payload) { return http("/docentes/me/disponibilidades", { method: "POST", body: json({ fechaInicio: payload.inicio, fechaFin: payload.fin }) }); }
  deleteAvailability(_userId, id) { return http(`/docentes/me/disponibilidades/${id}`, { method: "DELETE" }); }

  listClasses({ role = "estudiante" } = {}) { return http(role === "administrador" ? "/clases" : "/clases/me"); }
  createClass(_userId, payload) { return http("/clases", { method: "POST", body: json({ disponibilidadId: toNumber(payload.disponibilidadId) }) }); }
  updateClassStatus(_userId, id, status, { urlSesion } = {}) { return http(`/clases/${id}/estado`, { method: "PATCH", body: json({ estado: status, urlSesion }) }); }

  getCurrentClass() { return http("/docentes/me/clase-actual"); }
  startClass(_userId, classId) { return http(`/clases/${classId}/iniciar`, { method: "POST" }); }
  finishClass(_userId, classId) { return http(`/clases/${classId}/finalizar`, { method: "POST" }); }

  listRatings() { return http("/calificaciones").catch(error => error instanceof AppError && error.status === 403 ? http("/calificaciones/me").catch(emptyOnForbidden) : Promise.reject(error)); }
  listMyRatings() { return http("/calificaciones/me"); }
  createRating(_userId, payload) { return http("/calificaciones", { method: "POST", body: json({ claseId: toNumber(payload.classId), estrellas: payload.stars, comentario: payload.comment }) }); }
  listHistory() { return http("/usuarios/me/historial"); }

  async getReports({ desde, hasta } = {}) {
    const query = new URLSearchParams();
    if (desde) query.set("desde", desde);
    if (hasta) query.set("hasta", hasta);
    return http(`/reportes/resumen${query.size ? `?${query}` : ""}`);
  }
}
