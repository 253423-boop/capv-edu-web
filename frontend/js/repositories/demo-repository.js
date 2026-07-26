const now = new Date();
const future = days => new Date(now.getTime() + days * 86400000).toISOString();
const past = days => new Date(now.getTime() - days * 86400000).toISOString();

const users = [
  { id: "1", nombre: "Administrador Demo", correo: "admin@capvedu.demo", rol: "administrador" },
  { id: "2", nombre: "Mario Gomez", correo: "docente@capvedu.demo", rol: "docente" },
  { id: "3", nombre: "Giovanni Perez", correo: "estudiante@capvedu.demo", rol: "estudiante" }
];

let levels = [{ id: 1, nombre: "Secundaria", activo: true }, { id: 2, nombre: "Preparatoria", activo: true }];
let subjects = [
  { id: 1, nombre: "Matematicas", niveles: [{ id: 1, nombre: "Secundaria" }, { id: 2, nombre: "Preparatoria" }] },
  { id: 2, nombre: "Fisica", niveles: [{ id: 2, nombre: "Preparatoria" }] }
];
let packages = [
  { id: 1, nombre: "Paquete Esencial", descripcion: "Sesiones para reforzar temas clave.", sesiones: 4, duracionDias: 30, precio: 850, activo: true },
  { id: 2, nombre: "Paquete Avanzado", descripcion: "Acompanamiento continuo y personalizado.", sesiones: 12, duracionDias: 60, precio: 2200, activo: true }
];
let teachers = [{
  id: 2, usuarioId: "2", nombreCompleto: "Mario Gomez", correo: "docente@capvedu.demo", estado: "activo", promedioCalificacion: 4.8,
  materias: [{ materiaId: 1, nivelId: 2, materiaNombre: "Matematicas", nivelNombre: "Preparatoria" }, { materiaId: 2, nivelId: 2, materiaNombre: "Fisica", nivelNombre: "Preparatoria" }]
}];
let students = [{ id: 3, usuarioId: "3", nombreCompleto: "Giovanni Perez", correo: "estudiante@capvedu.demo", estado: "activo", paqueteActivo: true, sesionesTotales: 12, sesionesDisponibles: 9 }];
let purchase = { id: 1, paqueteId: 2, paqueteNombre: "Paquete Avanzado", sesionesSnapshot: 12, precioSnapshot: 2200, estado: "activa" };
let availabilities = [{ id: 1, docenteId: 2, docenteNombre: "Mario Gomez", libre: true, fechaInicio: future(2), fechaFin: future(2) }];
let classes = [{
  id: 1, estado: "confirmada", fechaInicio: future(2), fechaFin: future(2), estudianteNombre: "Giovanni Perez", docenteNombre: "Mario Gomez",
  materiaNombre: "Fisica", nivelNombre: "Preparatoria", paqueteNombre: "Paquete Avanzado", urlSesion: "https://meet.google.com/abc-defg-hij"
}, {
  id: 2, estado: "completada", fechaInicio: past(8), fechaFin: past(8), inicioReal: past(8), finReal: past(8), estudianteNombre: "Giovanni Perez", docenteNombre: "Mario Gomez",
  materiaNombre: "Matematicas", nivelNombre: "Preparatoria", paqueteNombre: "Paquete Avanzado", calificacion: 5
}];
let proofs = [{ id: 1, compraId: 1, archivoNombre: "comprobante-demo.png", tamanoBytes: 184000, estado: "aprobado", estudianteNombre: "Giovanni Perez" }];
let ratings = [{ id: 1, claseId: 2, estudianteNombre: "Giovanni Perez", docenteNombre: "Mario Gomez", estrellas: 5, comentario: "Explica con claridad.", creadoEn: past(7) }];
let transfer = { banco: "Banco demostrativo", titular: "CAPV EDU", cuenta: "000000000000000000", clabe: "000000000000000000" };

const copy = value => structuredClone(value);
const nextId = list => Math.max(0, ...list.map(item => Number(item.id))) + 1;
const currentUser = () => users.find(user => user.rol === "estudiante");

export class DemoRepository {
  async login({ correo, contrasena }) {
    const user = users.find(item => item.correo === String(correo).trim().toLowerCase());
    if (!user || contrasena !== "Demo2026!") throw new Error("Usa una de las credenciales del modo demostración.");
    return { ...copy(user), token: "demo-token", expiresInSeconds: 8 * 60 * 60 };
  }

  async registerStudent(payload) {
    const user = { id: String(nextId(users)), nombre: payload.nombre, correo: payload.correo, rol: "estudiante" };
    users.push(user);
    students.push({ id: Number(user.id), usuarioId: user.id, nombreCompleto: user.nombre, correo: user.correo, estado: "activo", paqueteActivo: false, sesionesTotales: 0, sesionesDisponibles: 0 });
    return { ...copy(user), token: "demo-token", expiresInSeconds: 8 * 60 * 60 };
  }

  async recoverPassword() { return null; }

  async getDashboard(role) {
    if (role === "estudiante") return copy({ saldoSesiones: 9, paqueteActivo: { paqueteNombre: purchase.paqueteNombre }, proximaClase: classes[0] });
    if (role === "docente") return copy({ proximosBloques: availabilities, solicitudesPendientes: classes.filter(item => item.estado === "solicitada"), ultimasClases: classes, promedioCalificacion: 4.8, claseActual: classes[0] });
    return { estudiantes: students.length, docentes: teachers.length, paquetes: packages.filter(item => item.activo).length, sesiones: classes.length, comprobantesEnRevision: proofs.filter(item => item.estado === "pendiente").length };
  }

  async listTeachers() { return copy(teachers); }
  async createTeacher(payload) {
    teachers.push({ id: nextId(teachers), usuarioId: String(nextId(users)), nombreCompleto: payload.nombre, correo: payload.correo, estado: "activo", promedioCalificacion: 0, materias: assignments(payload.asignaciones) });
  }
  async updateTeacher(id, payload) { const item = teachers.find(row => String(row.id) === String(id)); if (item) Object.assign(item, { nombreCompleto: payload.nombre, materias: assignments(payload.asignaciones) }); }
  async listStudents() { return copy(students); }
  async updateStudent(id, payload) { const item = students.find(row => String(row.id) === String(id)); if (item) item.nombreCompleto = payload.nombre; }
  async setUserStatus(userId, status) { const item = [...teachers, ...students].find(row => String(row.usuarioId) === String(userId) || String(row.id) === String(userId)); if (item) item.estado = status; }
  async deleteUser(userId) { await this.setUserStatus(userId, "baja"); }

  async listLevels() { return copy(levels); }
  async createLevel({ nombre }) { levels.push({ id: nextId(levels), nombre, activo: true }); }
  async deleteLevel(id) { levels = levels.filter(item => String(item.id) !== String(id)); subjects.forEach(subject => { subject.niveles = subject.niveles.filter(level => String(level.id) !== String(id)); }); }
  async listSubjects() { return copy(subjects); }
  async createSubject({ nombre, nivelesIds }) { subjects.push({ id: nextId(subjects), nombre, niveles: levels.filter(level => nivelesIds.map(String).includes(String(level.id))) }); }
  async deleteSubject(id) { subjects = subjects.filter(item => String(item.id) !== String(id)); }

  async listPackages({ activeOnly = false } = {}) { return copy(activeOnly ? packages.filter(item => item.activo) : packages); }
  async createPackage(payload) { packages.push({ id: nextId(packages), ...payload, precio: Number(payload.precio), sesiones: Number(payload.sesiones), duracionDias: Number(payload.duracionDias), activo: true }); }
  async updatePackage(id, payload) { const item = packages.find(row => String(row.id) === String(id)); if (item) Object.assign(item, payload, { precio: Number(payload.precio), sesiones: Number(payload.sesiones) }); }
  async setPackageActive(id, active) { const item = packages.find(row => String(row.id) === String(id)); if (item) item.activo = active; }
  async deletePackage(id) { packages = packages.filter(item => String(item.id) !== String(id)); }

  async listProofs() { return copy(proofs); }
  async listMyProofs() { return copy(proofs); }
  async getProofImage() { return new Blob(["<svg xmlns='http://www.w3.org/2000/svg' width='640' height='420'><rect width='100%' height='100%' fill='#f8fafc'/><text x='50%' y='50%' text-anchor='middle' font-size='28' fill='#1d4ed8'>Comprobante de demostración</text></svg>"], { type: "image/svg+xml" }); }
  async reviewProof(id, estado, motivo = "") { const item = proofs.find(row => String(row.id) === String(id)); if (item) Object.assign(item, { estado, motivoRechazo: motivo }); }
  async getCurrentPurchase() { return copy(purchase); }
  async selectPackage(_userId, packageId) { const item = packages.find(row => String(row.id) === String(packageId)); if (item) purchase = { id: nextId(proofs) + 1, paqueteId: item.id, paqueteNombre: item.nombre, sesionesSnapshot: item.sesiones, precioSnapshot: item.precio, estado: "pendiente" }; }
  async uploadProof(_userId, metadata) { proofs.push({ id: nextId(proofs), compraId: purchase.id, archivoNombre: metadata.file.name, tamanoBytes: metadata.file.size, estado: "pendiente", estudianteNombre: currentUser().nombre }); }
  async getTransferData() { return copy(transfer); }
  async updateTransferData(payload) { transfer = { ...transfer, ...payload }; }

  async listAvailabilities({ teacherId = "", availableOnly = false } = {}) { return copy(availabilities.filter(item => (!teacherId || String(item.docenteId) === String(teacherId)) && (!availableOnly || item.libre))); }
  async listMyAvailabilities() { return copy(availabilities); }
  async createAvailability(_userId, payload) { availabilities.push({ id: nextId(availabilities), docenteId: 2, docenteNombre: "Mario Gomez", libre: true, fechaInicio: payload.inicio, fechaFin: payload.fin }); }
  async deleteAvailability(_userId, id) { availabilities = availabilities.filter(item => String(item.id) !== String(id)); }
  async listClasses({ role = "estudiante" } = {}) { return copy(role === "administrador" ? classes : classes); }
  async createClass(_userId, payload) { const slot = availabilities.find(item => String(item.id) === String(payload.disponibilidadId)); if (!slot) return; classes.unshift({ id: nextId(classes), estado: "solicitada", fechaInicio: slot.fechaInicio, fechaFin: slot.fechaFin, estudianteNombre: currentUser().nombre, docenteNombre: slot.docenteNombre, materiaNombre: subjects.find(item => String(item.id) === String(payload.materiaId))?.nombre ?? "Materia", nivelNombre: levels.find(item => String(item.id) === String(payload.nivelId))?.nombre ?? "Nivel", paqueteNombre: purchase.paqueteNombre }); slot.libre = false; }
  async updateClassStatus(_userId, id, estado, { urlSesion } = {}) { const item = classes.find(row => String(row.id) === String(id)); if (item) Object.assign(item, { estado, ...(urlSesion ? { urlSesion } : {}) }); }
  async getCurrentClass() { return copy(classes.find(item => ["confirmada", "en_curso"].includes(item.estado)) ?? null); }
  async startClass(_userId, id) { await this.updateClassStatus(null, id, "en_curso"); }
  async finishClass(_userId, id) { const item = classes.find(row => String(row.id) === String(id)); if (item) Object.assign(item, { estado: "completada", inicioReal: item.fechaInicio, finReal: new Date().toISOString() }); }

  async listRatings() { return copy(ratings); }
  async listMyRatings() { return copy(ratings); }
  async createRating(_userId, payload) { ratings.push({ id: nextId(ratings), claseId: Number(payload.classId), estudianteNombre: currentUser().nombre, docenteNombre: "Mario Gomez", estrellas: Number(payload.stars), comentario: payload.comment ?? "", creadoEn: new Date().toISOString() }); }
  async listHistory() { return copy({ clases: classes, calificaciones: ratings }); }
  async getReports() {
    return copy({ operativos: { estudiantes: students.length, docentes: teachers.length, paquetes_activos: packages.filter(item => item.activo).length, clases_registradas: classes.length }, clasesEstado: [{ estado: "confirmada", total: 1 }, { estado: "completada", total: 1 }], demandaMateria: [{ materia: "Matematicas", total_clases: 3 }, { materia: "Fisica", total_clases: 2 }], demandaNivel: [{ nivel_academico: "Preparatoria", total_clases: 5 }], horarios: [{ numero_dia_semana: 2, hora_inicio: 17, total_clases: 3 }], paquetesSeleccionados: [{ paquete: "Paquete Avanzado", compras_aprobadas: 2 }], docentesClases: [{ docente: "Mario Gomez", clases_completadas: 2 }], docentesCalificados: [{ docente: "Mario Gomez", promedio_calificacion: 4.8, total_calificaciones: 5 }] });
  }
}

function assignments(values = []) {
  return values.map(value => {
    const [materiaId, nivelId] = String(value).split(":");
    const subject = subjects.find(item => String(item.id) === materiaId);
    const level = levels.find(item => String(item.id) === nivelId);
    return { materiaId: Number(materiaId), nivelId: Number(nivelId), materiaNombre: subject?.nombre ?? "Materia", nivelNombre: level?.nombre ?? "Nivel" };
  });
}
