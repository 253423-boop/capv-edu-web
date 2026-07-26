export const routes = [
  { path: "/login", template: "auth/login.html", public: true, controller: "login" },
  { path: "/registro", template: "auth/registro.html", public: true, controller: "registro" },
  { path: "/recuperar-contrasena", template: "auth/recuperar-contrasena.html", public: true, controller: "recuperar" },

  { path: "/admin/inicio", template: "admin/inicio.html", role: "administrador", controller: "adminInicio" },
  { path: "/admin/docentes", template: "admin/docentes.html", role: "administrador", controller: "adminDocentes" },
  { path: "/admin/estudiantes", template: "admin/estudiantes.html", role: "administrador", controller: "adminEstudiantes" },
  { path: "/admin/niveles-materias", template: "admin/niveles-materias.html", role: "administrador", controller: "adminAcademico" },
  { path: "/admin/paquetes", template: "admin/paquetes.html", role: "administrador", controller: "adminPaquetes" },
  { path: "/admin/comprobantes", template: "admin/comprobantes.html", role: "administrador", controller: "adminComprobantes" },
  { path: "/admin/clases", template: "admin/clases.html", role: "administrador", controller: "adminClases" },
  { path: "/admin/calificaciones", template: "admin/calificaciones.html", role: "administrador", controller: "adminCalificaciones" },
  { path: "/admin/reportes", template: "admin/reportes.html", role: "administrador", controller: "adminReportes" },

  { path: "/estudiante/inicio", template: "estudiante/inicio.html", role: "estudiante", controller: "estudianteInicio" },
  { path: "/estudiante/paquetes", template: "estudiante/paquetes.html", role: "estudiante", controller: "estudiantePaquetes" },
  { path: "/estudiante/comprobante", template: "estudiante/comprobante.html", role: "estudiante", controller: "estudianteComprobante" },
  { path: "/estudiante/clases", template: "estudiante/clases.html", role: "estudiante", controller: "estudianteClases" },
  { path: "/estudiante/historial", template: "estudiante/historial.html", role: "estudiante", controller: "estudianteHistorial" },

  { path: "/docente/inicio", template: "docente/inicio.html", role: "docente", controller: "docenteInicio" },
  { path: "/docente/horarios", template: "docente/horarios.html", role: "docente", controller: "docenteHorarios" },
  { path: "/docente/clases", template: "docente/clases.html", role: "docente", controller: "docenteClases" },
  { path: "/docente/control-clase", template: "docente/control-clase.html", role: "docente", controller: "docenteControlClase" },
  { path: "/docente/historial", template: "docente/historial.html", role: "docente", controller: "docenteHistorial" },

  { path: "/acceso-denegado", template: "system/acceso-denegado.html", public: true, controller: "system" },
  { path: "/404", template: "system/404.html", public: true, controller: "system" }
];

export const navigation = {
  administrador: [
    ["Inicio", "#/admin/inicio", "home"], ["Docentes", "#/admin/docentes", "user"],
    ["Estudiantes", "#/admin/estudiantes", "school"], ["Niveles y materias", "#/admin/niveles-materias", "layers-difference"],
    ["Paquetes", "#/admin/paquetes", "package"], ["Comprobantes", "#/admin/comprobantes", "file-check"],
    ["Clases", "#/admin/clases", "calendar-event"], ["Calificaciones", "#/admin/calificaciones", "star"],
    ["Reportes", "#/admin/reportes", "chart-bar"]
  ],
  estudiante: [
    ["Inicio", "#/estudiante/inicio", "home"], ["Paquetes", "#/estudiante/paquetes", "package"],
    ["Mi comprobante", "#/estudiante/comprobante", "file-upload"],
    ["Mis clases", "#/estudiante/clases", "book"], ["Historial", "#/estudiante/historial", "history"]
  ],
  docente: [
    ["Inicio", "#/docente/inicio", "home"], ["Horarios", "#/docente/horarios", "calendar-event"],
    ["Mis clases", "#/docente/clases", "file-check"], ["Control de clase", "#/docente/control-clase", "player-play"],
    ["Historial", "#/docente/historial", "history"]
  ]
};
