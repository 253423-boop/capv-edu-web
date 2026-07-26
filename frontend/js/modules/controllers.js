const controllers = {
  login: () => import("./public-controller.js").then(({ initLogin }) => initLogin()),
  registro: () => import("./public-controller.js").then(({ initRegistration }) => initRegistration()),
  recuperar: () => import("./public-controller.js").then(({ initRecovery }) => initRecovery()),
  system: () => undefined,
  adminInicio: ({ session }) => import("./admin-controller.js?v=20260721.4").then(({ initAdminInicio }) => initAdminInicio(session)),
  adminDocentes: () => import("./admin-controller.js?v=20260721.4").then(({ initAdminDocentes }) => initAdminDocentes()),
  adminEstudiantes: () => import("./admin-controller.js?v=20260721.4").then(({ initAdminEstudiantes }) => initAdminEstudiantes()),
  adminAcademico: () => import("./admin-controller.js?v=20260721.4").then(({ initAdminAcademico }) => initAdminAcademico()),
  adminPaquetes: () => import("./admin-controller.js?v=20260721.4").then(({ initAdminPaquetes }) => initAdminPaquetes()),
  adminComprobantes: () => import("./admin-controller.js?v=20260721.4").then(({ initAdminComprobantes }) => initAdminComprobantes()),
  adminClases: () => import("./admin-controller.js?v=20260721.4").then(({ initAdminClases }) => initAdminClases()),
  adminCalificaciones: () => import("./admin-controller.js?v=20260721.4").then(({ initAdminCalificaciones }) => initAdminCalificaciones()),
  adminReportes: () => import("./admin-controller.js?v=20260721.4").then(({ initAdminReportes }) => initAdminReportes()),
  estudianteInicio: ({ session }) => import("./student-controller.js").then(({ initEstudianteInicio }) => initEstudianteInicio(session)),
  estudiantePaquetes: ({ session }) => import("./student-controller.js").then(({ initEstudiantePaquetes }) => initEstudiantePaquetes(session)),
  estudianteComprobante: ({ session }) => import("./student-controller.js").then(({ initEstudianteComprobante }) => initEstudianteComprobante(session)),
  estudianteClases: ({ session }) => import("./student-controller.js").then(({ initEstudianteClases }) => initEstudianteClases(session)),
  estudianteHistorial: ({ session }) => import("./student-controller.js").then(({ initEstudianteHistorial }) => initEstudianteHistorial(session)),
  docenteInicio: ({ session }) => import("./teacher-controller.js").then(({ initDocenteInicio }) => initDocenteInicio(session)),
  docenteHorarios: ({ session }) => import("./teacher-controller.js").then(({ initDocenteHorarios }) => initDocenteHorarios(session)),
  docenteClases: ({ session }) => import("./teacher-controller.js").then(({ initDocenteClases }) => initDocenteClases(session)),
  docenteControlClase: ({ session }) => import("./teacher-controller.js").then(({ initDocenteControlClase }) => initDocenteControlClase(session)),
  docenteHistorial: ({ session }) => import("./teacher-controller.js").then(({ initDocenteHistorial }) => initDocenteHistorial(session))
};

export async function initializeController(name, context) {
  const controller = controllers[name];
  if (controller) await controller(context);
}
