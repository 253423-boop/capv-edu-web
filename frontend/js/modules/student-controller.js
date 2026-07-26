import { getRepository } from "../repositories/index.js";
import { MAX_PROOF_SIZE, ALLOWED_PROOF_TYPES } from "../config.js";
import { el, clear, formatDate, formatMoney } from "../utils/dom.js";
import { validateProof } from "../validators/common.js";
import { showAlert, toast } from "../components/notifications.js";
import { confirmAction } from "../components/dialog.js";
import { openFormDialog } from "../components/form-dialog.js";
import { receiptPreviewButton } from "../components/receipt-image-preview.js";
import { renderMetrics, renderMetricsLoading, packageCard, classCard, badge, displayError } from "./view-helpers.js";

const repository = getRepository();

export async function initEstudianteInicio(session) {
  const metrics = document.getElementById("student-metrics");
  const next = document.getElementById("next-class");
  const alert = document.getElementById("view-alert");
  renderMetricsLoading(metrics, 4);
  next?.setAttribute("aria-busy", "true");
  try {
    const data = await repository.getDashboard("estudiante", session.user.id);
    renderMetrics(metrics, [
      { label: "Sesiones disponibles", value: data.saldoSesiones ?? 0 },
      { label: "Paquete", value: data.paqueteActivo?.paqueteNombre ?? "Sin paquete", className: "student-package-metric" },
      { label: "Clases activas", value: data.proximaClase ? 1 : 0 }
    ]);
    clear(next);
    if (!data.proximaClase) {
      next.append(el("div", { className: "empty-state" }, [
        el("p", { text: "No tienes una clase próxima." }),
        el("a", { className: "btn btn-primary", href: "#/estudiante/clases" }, "Ver mis clases")
      ]));
    } else {
      next.append(el("div", { className: "stack-sm" }, [
        el("p", { text: `Profesor: ${data.proximaClase.docenteNombre ?? "Sin asignar"}` }),
        el("p", { text: `Nivel: ${data.proximaClase.nivelNombre ?? "Sin asignar"}` }),
        el("p", { text: `Materia: ${data.proximaClase.materiaNombre ?? "Sin asignar"}` }),
        el("p", { text: formatDate(data.proximaClase.fechaInicio) }),
        badge(data.proximaClase.estado)
      ]));
    }
  } catch (error) { displayError(alert, error); }
  finally { next?.setAttribute("aria-busy", "false"); }
}

export async function initEstudiantePaquetes(session) {
  const container = document.getElementById("student-package-list");
  const empty = document.getElementById("student-package-empty");
  const alert = document.getElementById("view-alert");
  container?.setAttribute("aria-busy", "true");
  try {
    const [items, current] = await Promise.all([
      repository.listPackages({ activeOnly: true }),
      repository.getCurrentPurchase(session.user.id)
    ]);
    clear(container); empty.hidden = items.length > 0;
    for (const item of items) {
      const isCurrent = String(current?.paqueteId) === String(item.id);
      const hasActivePurchase = current?.estado === "activa";
      const button = el("button", {
        className: "btn btn-primary", type: "button",
        disabled: isCurrent || hasActivePurchase
      }, isCurrent ? `Paquete actual: ${current.estado.replaceAll("_"," ")}` : (hasActivePurchase ? "No disponible" : "Seleccionar paquete"));
      button.addEventListener("click", async () => {
        const ok = await confirmAction({
          title: "Confirmar selección de paquete",
          description: `${item.nombre}: ${item.sesiones} sesiones por ${formatMoney(item.precio)}. Se generará una compra pendiente.`,
          confirmText: "Confirmar selección"
        });
        if (!ok) return;
        try {
          await repository.selectPackage(session.user.id, item.id);
          toast("Paquete seleccionado. Continúa con el comprobante.", "success");
          location.hash = "#/estudiante/comprobante";
        } catch (error) { displayError(alert, error); }
      });
      container.append(packageCard(item, button));
    }
  } catch (error) { displayError(alert, error); }
  finally { container?.setAttribute("aria-busy", "false"); }
}

export async function initEstudianteComprobante(session) {
  const summary = document.getElementById("purchase-summary");
  const status = document.getElementById("proof-status");
  const form = document.getElementById("proof-form");
  const alert = document.getElementById("view-alert");
  let current = null;

  async function load() {
    summary?.setAttribute("aria-busy", "true");
    try {
      const [purchase, packages, proofs, transfer] = await Promise.all([
        repository.getCurrentPurchase(session.user.id),
        repository.listPackages(),
        repository.listMyProofs(),
        repository.getTransferData()
      ]);
      current = purchase;
      clear(summary); clear(status);
      const currentProofs = proofs.filter(proof => String(proof.compraId) === String(current?.id));
      const hasBlockingProof = currentProofs.some(proof => proof.estado === "pendiente" || proof.estado === "aprobado");
      if (proofs.length > 0) {
        status.append(el("div", { className: "stack-sm" }, proofs.map(proof => el("div", { className: "stack-sm" }, [
          el("strong", { text: proof.archivoNombre }),
          el("p", { text: `Comprobante #${proof.id}` }),
          badge(proof.estado),
          receiptPreviewButton(proof, id => repository.getProofImage(id), error => displayError(alert, error)),
          proof.motivoRechazo ? el("p", { className: "text-danger", text: proof.motivoRechazo }) : null
        ].filter(Boolean)))));
      } else {
        status.append(el("p", { text: "Aún no has enviado un comprobante." }));
      }
      if (!current) {
        summary.append(el("div", { className: "empty-state" }, [
          el("p", { text: "No hay una compra pendiente." }),
          el("a", { className: "btn btn-primary", href: "#/estudiante/paquetes" }, "Consultar paquetes")
        ]));
        form.hidden = true;
        return;
      }
      const pack = packages.find(item => String(item.id) === String(current.paqueteId));
      summary.append(
        el("h3", { text: pack?.nombre ?? current.paqueteNombre ?? "Paquete" }),
        el("p", { text: `${current.sesionesSnapshot ?? pack?.sesiones ?? 0} sesiones · ${formatMoney(current.precioSnapshot ?? pack?.precio)}` }),
        el("p", { text: `Banco: ${transfer.banco}` }),
        el("p", { text: `Titular: ${transfer.titular}` }),
        el("p", { text: `Cuenta CLABE: ${transfer.clabe}` }),
        badge(current.estado)
      );
      form.hidden = !["pendiente", "rechazada", "rechazado"].includes(current.estado) || hasBlockingProof;
    } catch (error) { displayError(alert, error); }
    finally { summary?.setAttribute("aria-busy", "false"); }
  }

  form?.addEventListener("submit", async event => {
    event.preventDefault();
    const file = document.getElementById("proof-file").files[0];
    const message = validateProof(file, ALLOWED_PROOF_TYPES, MAX_PROOF_SIZE);
    const input = document.getElementById("proof-file");
    document.getElementById("proof-file-error").textContent = message;
    input.setAttribute("aria-invalid", message ? "true" : "false");
    if (message) {
      showAlert(alert, message, "danger");
      return;
    }
    const button = form.querySelector("[type=submit]");
    button.disabled = true; button.textContent = "Enviando…";
    try {
      await repository.uploadProof(session.user.id, {
        nombreArchivo: file.name, mime: file.type, tamanio: file.size, file
      });
      showAlert(alert, "Comprobante enviado. Su estado es en revisión.", "success");
      form.reset();
      await load();
    } catch (error) { displayError(alert, error); }
    finally { button.disabled = false; button.textContent = "Enviar comprobante"; }
  });
  await load();
}

async function openReservationDialog(session, onReserved, alert) {
  try {
    const [dashboard, current, levels, subjects, slots] = await Promise.all([
      repository.getDashboard("estudiante", session.user.id),
      repository.getCurrentPurchase(session.user.id),
      repository.listLevels(),
      repository.listSubjects(),
      repository.listAvailabilities({ availableOnly: true })
    ]);
    if (!current || current.estado !== "activa" || Number(dashboard.saldoSesiones ?? 0) < 1) {
      showAlert(alert, !current || current.estado !== "activa" ? "Necesitas un paquete activo antes de reservar." : "No tienes sesiones disponibles.", "danger");
      return;
    }

    const dialog = document.createElement("md-dialog");
    dialog.className = "app-dialog";
    const form = el("form", { slot: "content", className: "dialog-body stack" });
    const dialogAlert = el("div", { "aria-live": "polite" });
    const levelField = dialogSelect("nivelId", "Nivel");
    const subjectField = dialogSelect("materiaId", "Materia");
    const teacherField = dialogSelect("docenteId", "Docente");
    const slotField = dialogSelect("disponibilidadId", "Horario");
    const levelSelect = levelField.querySelector("md-outlined-select");
    const subjectSelect = subjectField.querySelector("md-outlined-select");
    const teacherSelect = teacherField.querySelector("md-outlined-select");
    const slotSelect = slotField.querySelector("md-outlined-select");

    const setOptions = (select, items, label) => {
      clear(select);
      select.append(el("option", { value: "", text: `Selecciona ${label}` }));
      for (const item of items) select.append(el("option", { value: item.id, text: item.nombre ?? item.label }));
    };
    const updateSlots = () => {
      const available = slots.filter(item => String(item.docenteId) === String(teacherSelect.value));
      clear(slotSelect);
      slotSelect.append(el("option", { value: "", text: "Selecciona un horario" }));
      for (const item of available) slotSelect.append(el("option", { value: item.id, text: formatDate(item.fechaInicio) }));
    };
    const updateTeachers = () => {
      const teachers = [...new Map(slots.map(item => [String(item.docenteId), { id: item.docenteId, nombre: item.docenteNombre }])).values()];
      setOptions(teacherSelect, teachers, "un docente");
      updateSlots();
    };
    const updateSubjects = () => {
      const available = subjects.filter(item => (item.niveles ?? []).some(level => String(level.id) === String(levelSelect.value)));
      setOptions(subjectSelect, available, "una materia");
      updateTeachers();
    };

    setOptions(levelSelect, levels, "un nivel");
    setOptions(subjectSelect, [], "una materia");
    setOptions(teacherSelect, [], "un docente");
    setOptions(slotSelect, [], "un horario");
    levelSelect.addEventListener("change", updateSubjects);
    subjectSelect.addEventListener("change", updateTeachers);
    teacherSelect.addEventListener("change", updateSlots);

    const cancel = el("md-text-button", { type: "button" }, "Cancelar");
    const submit = el("md-filled-button", { type: "submit" }, "Reservar clase");
    cancel.addEventListener("click", () => dialog.close?.());
    form.append(dialogAlert, levelField, subjectField, teacherField, slotField, el("div", { className: "dialog-action-row" }, [cancel, submit]));
    dialog.append(el("div", { slot: "headline", text: "Reservar clase" }), form);
    document.body.append(dialog);
    dialog.addEventListener("closed", () => dialog.remove(), { once: true });
    dialog.addEventListener("cancel", event => { event.preventDefault(); dialog.close?.(); });
    form.addEventListener("submit", async event => {
      event.preventDefault();
      if (!form.reportValidity()) return;
      try {
        submit.disabled = true;
        await repository.createClass(session.user.id, {
          nivelId: levelSelect.value,
          materiaId: subjectSelect.value,
          docenteId: teacherSelect.value,
          disponibilidadId: slotSelect.value
        });
        dialog.close?.();
        toast("Clase reservada con éxito. Espera la respuesta del docente.", "success");
        await onReserved();
      } catch (error) { displayError(dialogAlert, error); }
      finally { submit.disabled = false; }
    });
    dialog.show?.();
  } catch (error) { displayError(alert, error); }
}

function dialogSelect(name, label) {
  const select = document.createElement("md-outlined-select");
  select.className = "select";
  select.name = name;
  select.label = label;
  select.required = true;
  return el("div", { className: "field" }, [el("label", { text: label }), select]);
}

export async function initEstudianteClases(session) {
  const container = document.getElementById("student-class-list");
  const empty = document.getElementById("student-class-empty");
  const alert = document.getElementById("view-alert");
  async function load() {
    container?.setAttribute("aria-busy", "true");
    try {
      const [classes, ratings] = await Promise.all([
        repository.listClasses({ role: "estudiante", userId: session.user.id }),
        repository.listMyRatings()
      ]);
      clear(container); empty.hidden = classes.length > 0;
      for (const item of classes) {
        const actions = [];
        const rated = ratings.some(row => String(row.claseId) === String(item.id));
        const meetingUrl = validMeetingUrl(item.urlSesion);
        if (meetingUrl && ["confirmada", "en_curso"].includes(item.estado)) {
          actions.push(el("md-filled-button", {
            href: meetingUrl, target: "_blank", rel: "noopener noreferrer"
          }, "Unirse a clase"));
        } else if (["confirmada", "en_curso"].includes(item.estado)) {
          actions.push(el("button", {
            type: "button", className: "btn btn-secondary", disabled: true,
            title: "El docente aún no ha compartido el enlace de la clase"
          }, "En espera de enlace de Meet o Zoom"));
        }
        if (item.estado === "completada" && !rated) {
          const rate = el("button", { type: "button", className: "btn btn-primary" }, "Calificar docente");
          rate.addEventListener("click", async () => {
            const values = await openFormDialog({
              title: "Calificar docente", description: "Selecciona de 1 a 5 y agrega un comentario opcional.", submitText: "Enviar calificación",
              fields: [
                { name: "stars", label: "Estrellas", type: "number", min: 1, max: 5, step: 1, required: true },
                { name: "comment", label: "Comentario", type: "textarea" }
              ]
            });
            if (!values) return;
            try {
              await repository.createRating(session.user.id, { classId: item.id, stars: Number(values.stars), comment: values.comment });
              toast("Calificación enviada.", "success"); await load();
            } catch (error) { displayError(alert, error); }
          });
          actions.push(rate);
        }
        const card = classCard(item, actions);
        if (item.estado === "en_curso") {
          card.insertBefore(
            el("p", { className: "teacher-joined-notice", role: "status", text: "El docente ya ha ingresado a la reunión." }),
            card.lastElementChild
          );
        }
        container.append(card);
      }
    } catch (error) { displayError(alert, error); }
    finally { container?.setAttribute("aria-busy", "false"); }
  }
  const openReservation = () => openReservationDialog(session, load, alert);
  document.getElementById("reserve-class-button")?.addEventListener("click", openReservation);
  await load();
}

function validMeetingUrl(value) {
  try {
    const url = new URL(String(value ?? "").trim());
    const host = url.hostname.toLowerCase();
    const isGoogleMeet = host === "meet.google.com" && /^\/[a-z]{3}-[a-z]{4}-[a-z]{3}$/i.test(url.pathname);
    const isZoom = host === "zoom.us" || host.endsWith(".zoom.us");
    const isMeetOrZoom = isGoogleMeet || isZoom;
    return ["http:", "https:"].includes(url.protocol) && isMeetOrZoom ? url.href : "";
  } catch {
    return "";
  }
}

export async function initEstudianteHistorial(session) {
  const body = document.getElementById("student-history-body");
  const empty = document.getElementById("student-history-empty");
  const alert = document.getElementById("view-alert");
  body?.setAttribute("aria-busy", "true");
  try {
    const history = await repository.listHistory(session.user.id);
    const items = [
      ...(history.clases ?? []).map(item => ({ fecha: item.finReal ?? item.inicioReal ?? item.actualizadoEn ?? item.creadoEn, tipo: "clase", descripcion: `${item.materiaNombre ?? "Clase"} con ${item.docenteNombre}`, estado: item.estado })),
      ...(history.calificaciones ?? []).map(item => ({ fecha: item.creadoEn, tipo: "calificación", descripcion: `${item.estrellas} estrellas${item.comentario ? `: ${item.comentario}` : ""}`, estado: "completada" }))
    ].sort((a, b) => String(b.fecha).localeCompare(String(a.fecha)));
    clear(body); empty.hidden = items.length > 0;
    for (const item of items) {
      const row = el("tr", { className: "history-row" });
      const values = [
        ["Fecha", el("span", { className: "history-date", text: formatDate(item.fecha) })],
        ["Tipo", el("span", { className: `history-type${item.tipo === "calificación" ? " history-type-rating" : ""}`, text: item.tipo })],
        ["Descripción", el("span", { className: "history-description", text: item.descripcion })]
      ];
      for (const [label, value] of values) row.append(el("td", { dataset: { label } }, value));
      row.append(el("td", { dataset: { label: "Estado" } }, badge(item.estado)));
      body.append(row);
    }
  } catch (error) { displayError(alert, error); }
  finally { body?.setAttribute("aria-busy", "false"); }
}
