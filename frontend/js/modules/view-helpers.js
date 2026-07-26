import { el, clear, formatDate, formatMoney, toDate } from "../utils/dom.js";

export function renderMetrics(container, metrics) {
  if (!container) return;
  clear(container);
  for (const metric of metrics ?? []) {
    container.append(el("md-outlined-card", { className: `card metric-card${metric.className ? ` ${metric.className}` : ""}` }, [
      el("span", { className: "muted", text: metric.label }),
      el("strong", { className: "metric-value", text: String(metric.value) })
    ]));
  }
  container?.setAttribute("aria-busy", "false");
}

export function renderMetricsLoading(container, count = 4) {
  if (!container) return;
  clear(container);
  container?.setAttribute("aria-busy", "true");
  for (let index = 0; index < count; index += 1) {
    container.append(el("md-outlined-card", { className: "card metric-card" }, [
      el("span", { className: "loader", "aria-hidden": "true" }),
      el("span", { className: "muted", text: "Cargando indicador" })
    ]));
  }
}

export function badge(status) {
  const normalized = String(status ?? "sin_estado");
  const type = ["activo","activa","aprobado","confirmada","completada","disponible"].includes(normalized)
    ? "success" : ["rechazado","rechazada","baja","cancelada"].includes(normalized)
      ? "danger" : ["pendiente","en_revision","solicitada","en_curso"].includes(normalized)
        ? "warning" : "";
  const chip = el("md-assist-chip", { className: `status-chip${type ? ` status-chip-${type}` : ""}`, label: normalized.replaceAll("_", " ") });
  return chip;
}

export function infoList(items) {
  const list = el("ul", { className: "list-cards" });
  for (const item of items ?? []) {
    list.append(el("li", {}, el("md-outlined-card", { className: "card list-card-item" }, [
      el("strong", { text: item.title ?? item.tipo ?? "Actividad" }),
      el("p", { text: item.description ?? item.descripcion ?? "" }),
      el("small", { text: item.date ? formatDate(item.date) : item.fecha ? formatDate(item.fecha) : "" })
    ])));
  }
  return list;
}

export function packageCard(item, actionButton = null) {
  const duration = item.duracionMinutos
    ? `${item.sesiones} sesiones de ${item.duracionMinutos} minutos`
    : `${item.sesiones} sesiones · vigencia ${item.duracionDias ?? 0} días`;
  const children = [
    el("div", { className: "cluster" }, [el("h2", { text: item.nombre }), badge(item.activo ? "activo" : "inactivo")]),
    el("p", { text: item.descripcion }),
    el("strong", { text: formatMoney(item.precio) }),
    el("p", { text: duration })
  ];
  if (actionButton) children.push(actionButton);
  return el("md-outlined-card", { className: "card package-card" }, children);
}

export function classCard(item, actions = []) {
  const date = item.fechaInicio ? formatDate(item.fechaInicio) : "Sin horario";
  const subject = item.materiaNombre ?? item.materia ?? item.paqueteNombre ?? "Clase";
  const level = item.nivelNombre ?? item.nivel ?? item.nivel?.nombre ?? item.nivel?.nivelNombre ?? "Nivel asignado";
  const student = item.estudianteNombre ?? item.estudiante ?? "—";
  const teacher = item.docenteNombre ?? item.docente ?? "—";
  return el("md-outlined-card", { className: "card class-card" }, [
    el("div", { className: "cluster" }, [el("h2", { text: subject }), badge(item.estado)]),
    el("p", { text: `${level} · ${date}` }),
    el("p", { text: `Estudiante: ${student} · Docente: ${teacher}` }),
    el("div", { className: "cluster" }, actions)
  ]);
}

export function displayError(alertNode, error) {
  const fieldMessages = Object.entries(error?.fields ?? {})
    .map(([field, message]) => `${fieldLabel(field)}: ${message}`);
  const message = [error?.message ?? "No fue posible completar la operación.", ...fieldMessages].join(" ");
  if (alertNode) {
    alertNode.replaceChildren(el("div", { className: "alert alert-danger", role: "alert", text: message }));
  }
  console.error(error);
}

function fieldLabel(field) {
  return ({
    nombreCompleto: "Nombre completo",
    correo: "Correo",
    contrasena: "Contraseña",
    asignaciones: "Asignaciones"
  })[field] ?? field;
}

export function durationMinutes(start, end) {
  if (!start || !end) return "—";
  return `${Math.max(0, Math.round((toDate(end) - toDate(start)) / 60000))} min`;
}
