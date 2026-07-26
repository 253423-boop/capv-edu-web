import { getRepository } from "../repositories/index.js";
import { el, clear, formatDate } from "../utils/dom.js";
import { showAlert, toast } from "../components/notifications.js";
import { confirmAction } from "../components/dialog.js";
import { openFormDialog } from "../components/form-dialog.js";
import { renderMetrics, renderMetricsLoading, classCard, badge, displayError, durationMinutes } from "./view-helpers.js";

const repository = getRepository();

export async function initDocenteInicio(session) {
  const metrics = document.getElementById("teacher-metrics");
  const next = document.getElementById("teacher-next-activity");
  const alert = document.getElementById("view-alert");
  renderMetricsLoading(metrics, 4);
  next?.setAttribute("aria-busy", "true");
  try {
    const data = await repository.getDashboard("docente", session.user.id);
    renderMetrics(metrics, [
      { label: "Horarios disponibles", value: (data.proximosBloques ?? []).filter(item => item.libre).length },
      { label: "Solicitudes pendientes", value: data.solicitudesPendientes?.length ?? 0 },
      { label: "Clases recientes", value: data.ultimasClases?.length ?? 0 },
      { label: "Calificación promedio", value: data.promedioCalificacion?.toFixed?.(1) ?? "—" }
    ]);
    clear(next);
    const nextItem = data.claseActual ?? data.solicitudesPendientes?.[0] ?? null;
    if (!nextItem) next.append(el("p", { text: "No hay actividad próxima." }));
    else next.append(el("div", { className: "stack-sm" }, [
      el("p", { text: `Alumno: ${nextItem.estudianteNombre ?? "Sin asignar"}` }),
      el("p", { text: `Nivel: ${nextItem.nivelNombre ?? "Sin asignar"}` }),
      el("p", { text: `Materia: ${nextItem.materiaNombre ?? "Sin asignar"}` }),
      el("p", { text: nextItem.fechaInicio ? formatDate(nextItem.fechaInicio) : "Sin horario" }),
      badge(nextItem.estado)
    ]));
  } catch (error) { displayError(alert, error); }
  finally { next?.setAttribute("aria-busy", "false"); }
}

export async function initDocenteHorarios(session) {
  const list = document.getElementById("availability-list");
  const empty = document.getElementById("availability-empty");
  const form = document.getElementById("availability-form");
  const alert = document.getElementById("view-alert");
  async function load() {
    list?.setAttribute("aria-busy", "true");
    try {
      const items = await repository.listMyAvailabilities();
      clear(list); empty.hidden = items.length > 0;
      for (const item of items) {
        const remove = el("button", { type: "button", className: "btn btn-danger", disabled: !item.libre }, "Eliminar");
        remove.addEventListener("click", async () => {
          const ok = await confirmAction({ title: "Eliminar horario", description: "Solo los bloques libres pueden eliminarse.", confirmText: "Eliminar", danger: true });
          if (!ok) return;
          try { await repository.deleteAvailability(session.user.id, item.id); toast("Horario eliminado con éxito.", "success"); await load(); }
          catch (error) { displayError(alert, error); }
        });
        list.append(el("md-outlined-card", { className: "card stack-sm" }, [
          el("div", { className: "cluster" }, [el("strong", { text: formatDate(item.fechaInicio) }), badge(item.libre ? "disponible" : "reservada")]),
          el("p", { text: `Finaliza ${formatDate(item.fechaFin)}` }),
          remove
        ]));
      }
    } catch (error) { displayError(alert, error); }
    finally { list?.setAttribute("aria-busy", "false"); }
  }

  form?.addEventListener("submit", async event => {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(form));
    if (!values.fecha || !values.inicio || !values.fin) {
      showAlert(alert, "Completa fecha, hora inicial y hora final.", "danger");
      return;
    }
    const start = new Date(`${values.fecha}T${values.inicio}:00`);
    const end = new Date(`${values.fecha}T${values.fin}:00`);
    try {
      await repository.createAvailability(session.user.id, { inicio: start.toISOString(), fin: end.toISOString() });
      showAlert(alert, "Horario agregado correctamente.", "success");
      form.reset(); await load();
    } catch (error) { displayError(alert, error); }
  });

  const dateInput = document.getElementById("availability-date");
  if (dateInput) dateInput.min = new Date().toISOString().slice(0, 10);
  await load();
}

export async function initDocenteClases(session) {
  const container = document.getElementById("teacher-class-list");
  const empty = document.getElementById("teacher-class-empty");
  const alert = document.getElementById("view-alert");

  async function load() {
    container?.setAttribute("aria-busy", "true");
    try {
      const items = await repository.listClasses({ role: "docente", userId: session.user.id });
      clear(container); empty.hidden = items.length > 0;
      for (const item of items) {
        const actions = [];
        if (item.estado === "solicitada") {
          const accept = el("button", { type: "button", className: "btn btn-primary" }, "Aceptar");
          const reject = el("button", { type: "button", className: "btn btn-danger" }, "Rechazar");
          accept.addEventListener("click", async () => {
            const values = await openFormDialog({
              title: "Aceptar clase",
              description: "Agrega el enlace de Google Meet, Zoom u otra plataforma para compartirlo con el estudiante.",
              submitText: "Confirmar clase",
              fields: [{ name: "urlSesion", label: "Enlace de la clase", type: "url", placeholder: "https://meet.google.com/...", required: true }]
            });
            if (!values) return;
            try { await repository.updateClassStatus(session.user.id, item.id, "confirmada", { urlSesion: values.urlSesion }); toast("Clase confirmada.", "success"); await load(); }
            catch (error) { displayError(alert, error); }
          });
          reject.addEventListener("click", async () => {
            const ok = await confirmAction({ title: "Rechazar clase", description: "El bloque volverá a estar disponible.", confirmText: "Rechazar", danger: true });
            if (!ok) return;
            try { await repository.updateClassStatus(session.user.id, item.id, "rechazada"); toast("Clase rechazada.", "success"); await load(); }
            catch (error) { displayError(alert, error); }
          });
          actions.push(accept, reject);
        }
        container.append(classCard(item, actions));
      }
    } catch (error) { displayError(alert, error); }
    finally { container?.setAttribute("aria-busy", "false"); }
  }
  await load();
}

export async function initDocenteControlClase(session) {
  const control = document.getElementById("class-control");
  const empty = document.getElementById("class-control-empty");
  const alert = document.getElementById("view-alert");

  async function load() {
    control?.setAttribute("aria-busy", "true");
    try {
      const current = await repository.getCurrentClass(session.user.id);
      clear(control);
      if (!current) {
        control.hidden = true; empty.hidden = false;
        return;
      }
      control.hidden = false; empty.hidden = true;
      const currentClass = current;
        control.append(
          el("div", { className: "cluster" }, [el("h2", { text: currentClass.paqueteNombre ?? "Clase" }), badge(currentClass.estado)]),
          el("p", { text: `Alumno: ${currentClass.estudianteNombre ?? "Sin asignar"}` }),
          el("p", { text: `Nivel: ${currentClass.nivelNombre ?? currentClass.nivel?.nombre ?? "Sin asignar"}` }),
          el("p", { text: `Materia: ${currentClass.materiaNombre ?? currentClass.materia ?? "Sin asignar"}` }),
          el("p", { text: currentClass.fechaInicio ? formatDate(currentClass.fechaInicio) : "Sin horario" })
        );
      if (currentClass.estado === "confirmada") {
        const start = el("button", { type: "button", className: "btn btn-primary" }, "Iniciar clase");
        const noShow = el("button", { type: "button", className: "btn btn-danger" }, "No asistió");
        start.addEventListener("click", async () => {
          let meetingUrl = currentClass.urlSesion;
          let meeting = null;
          if (!meetingUrl) {
            const values = await openFormDialog({
              title: "Agregar enlace de clase",
              description: "Esta clase fue confirmada sin enlace. Agrégalo antes de iniciarla.",
              submitText: "Guardar e iniciar",
              fields: [{ name: "urlSesion", label: "Enlace de la clase", type: "url", placeholder: "https://meet.google.com/...", required: true }]
            });
            if (!values) return;
            meetingUrl = values.urlSesion;
          } else {
            meeting = window.open(meetingUrl, "_blank", "noopener,noreferrer");
          }
          try {
            if (!currentClass.urlSesion) await repository.updateClassStatus(session.user.id, currentClass.id, "confirmada", { urlSesion: meetingUrl });
            await repository.startClass(session.user.id, currentClass.id);
            toast("Clase iniciada.", "success");
            if (!meeting) meeting = window.open(meetingUrl, "_blank", "noopener,noreferrer");
            await load();
          } catch (error) { meeting?.close(); displayError(alert, error); }
        });
        noShow.addEventListener("click", async () => {
          const ok = await confirmAction({ title: "Marcar inasistencia", description: "La clase quedará registrada como no asistida.", confirmText: "No asistió", danger: true });
          if (!ok) return;
          try { await repository.updateClassStatus(session.user.id, currentClass.id, "no_asistio"); toast("Inasistencia registrada.", "success"); await load(); }
          catch (error) { displayError(alert, error); }
        });
        control.append(el("div", { className: "cluster" }, [start, noShow]));
      } else if (currentClass.estado === "en_curso") {
        const finish = el("button", { type: "button", className: "btn btn-primary" }, "Finalizar clase");
        finish.addEventListener("click", async () => {
          const ok = await confirmAction({ title: "Finalizar clase", description: "Se marcará completada y se descontará un crédito.", confirmText: "Finalizar" });
          if (!ok) return;
          try { await repository.finishClass(session.user.id, currentClass.id); toast("Clase finalizada.", "success"); await load(); }
          catch (error) { displayError(alert, error); }
        });
        control.append(finish);
      }
    } catch (error) { displayError(alert, error); }
    finally { control?.setAttribute("aria-busy", "false"); }
  }
  await load();
}

export async function initDocenteHistorial(session) {
  const metrics = document.getElementById("teacher-history-metrics");
  const body = document.getElementById("teacher-history-body");
  const empty = document.getElementById("teacher-history-empty");
  const alert = document.getElementById("view-alert");
  metrics?.setAttribute("aria-busy", "true");
  body?.setAttribute("aria-busy", "true");
  try {
    const history = await repository.listHistory();
    const classes = history.clases ?? [];
    const ratings = history.calificaciones ?? [];
    const sessions = classes.filter(item => item.estado === "completada");
    const average = ratings.length
      ? ratings.reduce((sum, item) => sum + Number(item.estrellas ?? 0), 0) / ratings.length
      : null;
    renderMetrics(metrics, [
      { label: "Clases impartidas", value: sessions.length },
      { label: "Calificaciones recibidas", value: ratings.length },
      { label: "Promedio", value: average === null ? "—" : average.toFixed(1) }
    ]);
    clear(body); empty.hidden = sessions.length > 0;
    for (const item of sessions) {
      const row = el("tr", { className: "history-row" });
      const values = [
        ["Fecha", el("span", { className: "history-date", text: formatDate(item.inicioReal ?? item.fechaInicio) })],
        ["Estudiante", el("span", { className: "history-description", text: item.estudianteNombre })],
        ["Materia", el("span", { className: "history-subject", text: item.materiaNombre })],
        ["Duración", el("span", { className: "history-date", text: durationMinutes(item.inicioReal ?? item.fechaInicio, item.finReal ?? item.fechaFin) })]
      ];
      for (const [label, value] of values) row.append(el("td", { dataset: { label } }, value));
      row.append(el("td", { dataset: { label: "Estado" } }, badge(item.estado)));
      row.append(el("td", { dataset: { label: "Calificación" } }, item.calificacion
        ? el("span", { className: "history-rating", text: `★ ${item.calificacion}` })
        : el("span", { className: "history-date", text: "—" })));
      body.append(row);
    }
  } catch (error) { displayError(alert, error); }
  finally { metrics?.setAttribute("aria-busy", "false"); body?.setAttribute("aria-busy", "false"); }
}
