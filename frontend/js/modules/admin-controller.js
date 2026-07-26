import { getRepository } from "../repositories/index.js?v=20260721.4";
import { el, clear, formatDate, formatMoney, formatTime, icon } from "../utils/dom.js";
import { showAlert, toast } from "../components/notifications.js";
import { confirmAction } from "../components/dialog.js";
import { openFormDialog } from "../components/form-dialog.js";
import { receiptPreviewButton } from "../components/receipt-image-preview.js";
import { renderMetrics, renderMetricsLoading, badge, packageCard, displayError } from "./view-helpers.js?v=20260721.2";

const repository = getRepository();
let Chart;
let reportCharts = [];

export async function initAdminInicio(session) {
  const metrics = document.getElementById("admin-metrics");
  const activity = document.getElementById("admin-activity");
  const alert = document.getElementById("view-alert");
  renderMetricsLoading(metrics, 5);
  activity?.replaceChildren(el("div", { className: "cluster" }, [el("span", { className: "loader", "aria-hidden": "true" }), el("span", { text: "Cargando actividad reciente." })]));
  try {
    const [data, classes, proofs] = await Promise.all([
      repository.getDashboard("administrador", session.user.id),
      repository.listClasses({ role: "administrador" }).catch(() => []),
      repository.listProofs().catch(() => [])
    ]);
    renderMetrics(metrics, [
      { label: "Estudiantes", value: data.estudiantes ?? 0 },
      { label: "Docentes", value: data.docentes ?? 0 },
      { label: "Paquetes activos", value: data.paquetes ?? 0 },
      { label: "Clases registradas", value: data.sesiones ?? 0 },
      { label: "Comprobantes en revisión", value: data.comprobantesEnRevision ?? 0 }
    ]);
    clear(activity);
    activity?.setAttribute("aria-busy", "false");
    const recent = recentAdminActivity({ classes, proofs });
    if (!recent.length) {
      activity?.append(el("div", { className: "empty-state" }, el("p", { text: "Sin actividad reciente." })));
      return;
    }
    const list = el("ul", { className: "list-cards" });
    for (const item of recent) {
      const details = item.detalles?.length
        ? el("dl", { className: "activity-details" }, item.detalles.flatMap(detail => [
          el("dt", { text: detail.etiqueta }),
          el("dd", { text: detail.valor })
        ]))
        : null;
      list.append(el("li", { className: "activity-item" }, [
        el("div", { className: "cluster" }, [el("strong", { text: item.tipo }), badge(item.estado)]),
        details ?? el("p", { text: item.descripcion }),
        el("small", { text: formatDate(item.fecha) })
      ]));
    }
    activity?.append(list);
  } catch (error) {
    metrics?.setAttribute("aria-busy", "false");
    activity?.setAttribute("aria-busy", "false");
    displayError(alert, error);
  }
}

function recentAdminActivity({ classes = [], proofs = [] }) {
  return [
    ...classes.map(item => ({
      tipo: "Clase",
      estado: item.estado,
      detalles: [
        { etiqueta: "Alumno", valor: item.estudianteNombre ?? "Sin asignar" },
        { etiqueta: "Nivel", valor: item.nivelNombre ?? item.nivel?.nombre ?? "Sin asignar" },
        { etiqueta: "Materia", valor: item.materiaNombre ?? item.materia ?? "Sin asignar" },
        { etiqueta: "Docente", valor: item.docenteNombre ?? "Sin asignar" }
      ],
      fecha: item.actualizadoEn ?? item.creadoEn ?? item.fechaInicio
    })),
    ...proofs.map(item => ({
      tipo: "Comprobante",
      estado: item.estado,
      detalles: [
        { etiqueta: "Alumno", valor: item.estudianteNombre ?? "Sin asignar" },
        { etiqueta: "Archivo", valor: item.archivoNombre ?? "Archivo" },
        { etiqueta: "Compra", valor: `#${item.compraId}` }
      ],
      fecha: item.creadoEn
    }))
  ]
    .filter(item => item.fecha)
    .sort((a, b) => timestamp(b.fecha) - timestamp(a.fecha))
    .slice(0, 6);
}

function timestamp(value) {
  if (typeof value === "number") return value < 1e12 ? value * 1000 : value;
  const parsed = new Date(value).getTime();
  return Number.isFinite(parsed) ? parsed : 0;
}

export async function initAdminDocentes() {
  const container = document.getElementById("teacher-list");
  const metrics = document.getElementById("teacher-metrics");
  const empty = document.getElementById("teacher-empty");
  const search = document.getElementById("teacher-search");
  const alert = document.getElementById("view-alert");
  let items = [];

  async function load() {
    renderMetricsLoading(metrics, 4);
    container?.setAttribute("aria-busy", "true");
    try {
      const [teachers, dashboard] = await Promise.all([
        repository.listTeachers(),
        repository.getDashboard("administrador")
      ]);
      items = teachers;
      const bajasLogicas = Math.max(0, Number(dashboard.docentes ?? items.length) - items.length);
      renderMetrics(metrics, peopleMetrics(items, "Docentes", bajasLogicas));
      render();
    }
    catch (error) { metrics?.setAttribute("aria-busy", "false"); displayError(alert, error); }
    finally { container?.setAttribute("aria-busy", "false"); }
  }
  function render() {
    const term = search?.value?.trim().toLowerCase() ?? "";
    const filtered = items.filter(item => `${item.nombreCompleto} ${item.correo}`.toLowerCase().includes(term));
    clear(container);
    if (empty) empty.hidden = filtered.length > 0;
    for (const item of filtered) {
      const actions = personActions({ item, type: "docente", alert, reload: load });
      const row = el("tr");
      for (const [label, node] of [
        ["Nombre", el("span", { text: item.nombreCompleto ?? "—" })],
        ["Correo", el("span", { text: item.correo ?? "—" })],
        ["Materias", el("span", { text: assignmentNames(item.materias, "materiaNombre") || "Sin asignar" })],
        ["Niveles", el("span", { text: assignmentNames(item.materias, "nivelNombre") || "Sin asignar" })],
        ["Calificación", el("span", { className: "rating-score" }, [el("span", { className: "star-glyph", text: "★" }), ` ${Number(item.promedioCalificacion ?? 0).toFixed(1)}`])],
        ["Estado", badge(item.estado)],
        ["Acciones", actions]
      ]) row.append(el("td", { dataset: { label } }, node));
      container?.append(row);
    }
  }
  search?.addEventListener("input", render);
  document.getElementById("add-teacher-button")?.addEventListener("click", async () => {
    try {
      const subjects = await repository.listSubjects();
      const assignmentOptions = subjects.flatMap(subject => (subject.niveles ?? []).map(level => ({
        value: `${subject.id}:${level.id}`,
        label: `${subject.nombre} · ${level.nombre}`
      })));
      const values = await openFormDialog({
        title: "Agregar docente", description: "Captura los datos y asignaciones académicas.", submitText: "Guardar docente",
        fields: [
          { name: "nombre", label: "Nombre completo", required: true },
          { name: "correo", label: "Correo", type: "email", required: true },
          { name: "contrasena", label: "Contraseña", type: "password", minLength: 8, required: true, placeholder: "Mínimo 8 caracteres" },
          { name: "asignaciones", label: "Asignaciones materia-nivel", type: "select", multiple: true, required: true, options: assignmentOptions }
        ]
      });
      if (!values) return;
      await repository.createTeacher(values);
      toast("Docente agregado con éxito.", "success");
      showAlert(alert, "Docente agregado con éxito.", "success");
      await load();
    } catch (error) { displayError(alert, error); }
  });
  await load();
}

export async function initAdminEstudiantes() {
  const body = document.getElementById("student-table-body");
  const metrics = document.getElementById("student-metrics");
  const empty = document.getElementById("student-empty");
  const search = document.getElementById("student-search");
  const alert = document.getElementById("view-alert");
  let items = [];
  async function load() {
    renderMetricsLoading(metrics, 4);
    body?.setAttribute("aria-busy", "true");
    try {
      const [students, dashboard] = await Promise.all([
        repository.listStudents(),
        repository.getDashboard("administrador")
      ]);
      items = students;
      const bajasLogicas = Math.max(0, Number(dashboard.estudiantes ?? items.length) - items.length);
      renderMetrics(metrics, studentMetrics(items, bajasLogicas));
      render();
    }
    catch (error) { metrics?.setAttribute("aria-busy", "false"); displayError(alert, error); }
    finally { body?.setAttribute("aria-busy", "false"); }
  }
  function render() {
    const term = search?.value?.trim().toLowerCase() ?? "";
    const filtered = items.filter(item => `${item.nombreCompleto} ${item.correo}`.toLowerCase().includes(term));
    clear(body);
    if (empty) empty.hidden = filtered.length > 0;
    for (const item of filtered) {
      const actions = personActions({ item, type: "estudiante", alert, reload: load });
      const row = el("tr");
      for (const [label, node] of [
        ["Nombre", el("span", { text: item.nombreCompleto })], ["Correo", el("span", { text: item.correo })],
        ["ID usuario", el("span", { text: String(item.id) })], ["Estado", studentPackageStatus(item)], ["Acciones", actions]
      ]) row.append(el("td", { dataset: { label } }, node));
      body?.append(row);
    }
  }
  search?.addEventListener("input", render);
  await load();
}

function peopleMetrics(items, label, bajasLogicas = 0) {
  return [
    { label, value: items.length + bajasLogicas },
    { label: "Activas", value: items.filter(item => item.estado === "activo").length },
    { label: "Inactivas", value: items.filter(item => item.estado === "inactivo").length },
    { label: "Baja lógica", value: items.filter(item => item.estado === "baja").length + bajasLogicas }
  ];
}

function studentPackageStatus(item) {
  if (!item.paqueteActivo) return badge("inactivo");
  const total = Math.max(1, Number(item.sesionesTotales ?? 0));
  const available = Math.max(0, Math.min(total, Number(item.sesionesDisponibles ?? 0)));
  const progress = Math.round((available / total) * 100);
  const fill = el("span", { className: "student-package-progress-fill" });
  fill.style.width = `${progress}%`;
  return el("div", { className: "student-package-progress", role: "progressbar", "aria-valuemin": "0", "aria-valuemax": String(total), "aria-valuenow": String(available), "aria-label": `Sesiones disponibles: ${available} de ${total}` }, [
    fill,
    el("span", { className: "student-package-progress-label", text: `${available}/${total}` })
  ]);
}

function studentMetrics(items, bajasLogicas = 0) {
  return [
    { label: "Estudiantes", value: items.length + bajasLogicas },
    { label: "Con paquete", value: items.filter(item => item.paqueteActivo).length },
    { label: "Sin paquete", value: items.filter(item => !item.paqueteActivo).length },
    { label: "Baja lógica", value: items.filter(item => item.estado === "baja").length + bajasLogicas }
  ];
}

function assignmentNames(assignments, key) {
  const list = Array.isArray(assignments) ? assignments : [];
  return [...new Set(list.map(item => item?.[key]).filter(Boolean))].join(", ");
}

function personActions({ item, type, alert, reload }) {
  const actions = el("span", { className: "row-action-menu" });
  const userId = item.usuarioId ?? (type === "estudiante" ? item.id : null);
  const menuId = `person-actions-${type}-${item.id}`;
  const trigger = el("md-icon-button", { id: `${menuId}-button`, type: "button", "aria-label": `Acciones de ${item.nombreCompleto ?? type}`, "aria-haspopup": "menu" }, icon("dots-vertical"));
  const menu = el("md-menu", { id: menuId, positioning: "popover", anchor: `${menuId}-button` });
  const edit = menuItem("Editar");
  edit.addEventListener("click", async () => {
    menu.open = false;
    if (type === "docente") await editTeacher(item, alert, reload);
    else await editStudent(item, alert, reload);
  });
  menu.append(edit);

  if (type === "docente") {
    const next = item.estado === "activo" ? "inactivo" : "activo";
    const toggle = menuItem(next === "inactivo" ? "Desactivar" : "Reactivar", !userId || item.estado === "baja");
    toggle.addEventListener("click", async () => {
      menu.open = false;
      const ok = await confirmAction({
        title: next === "inactivo" ? `Desactivar ${type}` : `Reactivar ${type}`,
        description: "La desactivación es reversible y no elimina el historial.",
        confirmText: "Continuar"
      });
      if (!ok) return;
      try {
        await repository.setUserStatus(userId, next);
        toast("Estado actualizado.", "success");
        showAlert(alert, "Estado actualizado.", "success");
        await reload();
      } catch (error) { displayError(alert, error); }
    });
    menu.append(toggle);
  }

  const remove = menuItem("Dar de baja", !userId || item.estado === "baja");
  remove.addEventListener("click", async () => {
    menu.open = false;
    const ok = await confirmAction({
      title: `Dar de baja ${type}`,
      description: "La baja es lógica, conserva el historial y retira la cuenta de operaciones activas.",
      confirmText: "Dar de baja",
      danger: true
    });
    if (!ok) return;
    try {
      await repository.deleteUser(userId);
      toast(`${type[0].toUpperCase()}${type.slice(1)} dado de baja.`, "success");
      showAlert(alert, `${type[0].toUpperCase()}${type.slice(1)} dado de baja.`, "success");
      await reload();
    } catch (error) { displayError(alert, error); }
  });
  menu.append(remove);

  trigger.addEventListener("click", event => {
    event.stopPropagation();
    menu.open = !menu.open;
  });
  actions.append(trigger, menu);
  return actions;
}

function menuItem(label, disabled = false) {
  return el("md-menu-item", { disabled }, el("div", { slot: "headline", text: label }));
}

async function editTeacher(item, alert, reload) {
  try {
    const subjects = await repository.listSubjects();
    const assignmentOptions = subjects.flatMap(subject => (subject.niveles ?? []).map(level => ({
      value: `${subject.id}:${level.id}`,
      label: `${subject.nombre} · ${level.nombre}`
    })));
    const currentAssignments = (item.materias ?? [])
      .map(assignment => `${assignment.materiaId}:${assignment.nivelId}`);
    const values = await openFormDialog({
      title: "Editar docente",
      description: "Actualiza el nombre y sus asignaciones académicas.",
      submitText: "Guardar cambios",
      fields: [
        { name: "nombre", label: "Nombre completo", required: true, value: item.nombreCompleto ?? "" },
        { name: "asignaciones", label: "Asignaciones materia-nivel", type: "select", multiple: true, required: true, options: assignmentOptions, value: currentAssignments }
      ]
    });
    if (!values) return;
    await repository.updateTeacher(item.id, values);
    toast("Docente actualizado.", "success");
    showAlert(alert, "Docente actualizado correctamente.", "success");
    await reload();
  } catch (error) { displayError(alert, error); }
}

async function editStudent(item, alert, reload) {
  try {
    const values = await openFormDialog({
      title: "Editar estudiante",
      description: "Actualiza el nombre del estudiante.",
      submitText: "Guardar cambios",
      fields: [
        { name: "nombre", label: "Nombre completo", required: true, value: item.nombreCompleto ?? "" }
      ]
    });
    if (!values) return;
    await repository.updateStudent(item.id, values);
    toast("Estudiante actualizado.", "success");
    showAlert(alert, "Estudiante actualizado correctamente.", "success");
    await reload();
  } catch (error) { displayError(alert, error); }
}

export async function initAdminAcademico() {
  const levelList = document.getElementById("level-list");
  const levelEmpty = document.getElementById("level-empty");
  const options = document.getElementById("subject-level-options");
  const alert = document.getElementById("view-alert");
  let levels = [], subjects = [];

  function renderAcademicTree() {
    clear(levelList);
    for (const level of levels) {
      const levelSubjects = subjects.filter(subject => (subject.niveles ?? []).some(item => String(item.id) === String(level.id)));
      const removeLevel = el("button", { type: "button", className: "btn btn-danger" }, "Eliminar");
      removeLevel.addEventListener("click", async event => {
        event.preventDefault();
        event.stopPropagation();
        const ok = await confirmAction({ title: "Eliminar nivel", description: `${level.nombre} dejará de estar disponible. Las materias seguirán asignadas a sus demás niveles.`, confirmText: "Eliminar", danger: true });
        if (!ok) return;
        try { await repository.deleteLevel(level.id); showAlert(alert, "Nivel eliminado correctamente.", "success"); await load(); }
        catch (error) { displayError(alert, error); }
      });

      const subjectNodes = levelSubjects.length
        ? levelSubjects.map(subject => renderSubjectTreeItem(subject))
        : [el("li", { className: "academic-tree-empty" }, el("p", { text: "Sin materias asignadas." }))];

      levelList?.append(el("details", { className: "academic-tree-node", open: true, role: "treeitem" }, [
        el("summary", { className: "academic-tree-summary" }, [
          el("div", { className: "academic-tree-title" }, [
            el("strong", { text: level.nombre }),
            badge(level.activo ? "activo" : "inactivo"),
            el("span", { className: "academic-tree-count", text: `${levelSubjects.length} ${levelSubjects.length === 1 ? "materia" : "materias"}` })
          ]),
          el("span", { className: "align-end" }, removeLevel)
        ]),
        el("ul", { className: "academic-tree-children", role: "group" }, subjectNodes)
      ]));
    }
    if (levelEmpty) levelEmpty.hidden = levels.length > 0;
  }

  function renderSubjectTreeItem(subject) {
    const remove = el("button", { type: "button", className: "btn btn-danger" }, "Eliminar");
    remove.addEventListener("click", async () => {
      const ok = await confirmAction({ title: "Eliminar materia", description: `Se eliminará ${subject.nombre} de todos los niveles solo si no tiene relaciones activas.`, confirmText: "Eliminar", danger: true });
      if (!ok) return;
      try { await repository.deleteSubject(subject.id); showAlert(alert, "Materia eliminada correctamente.", "success"); await load(); }
      catch (error) { displayError(alert, error); }
    });
    return el("li", { className: "academic-tree-subject" }, [
      el("div", { className: "cluster" }, [
        el("strong", { text: subject.nombre }),
        el("span", { className: "align-end" }, remove)
      ])
    ]);
  }

  async function load() {
    levelList?.setAttribute("aria-busy", "true");
    try {
      [levels, subjects] = await Promise.all([repository.listLevels(), repository.listSubjects()]);
      clear(options);
      for (const level of levels) {
        const id = `level-option-${level.id}`;
        options?.append(el("label", { htmlFor: id, className: "cluster" }, [el("input", { id, type: "checkbox", name: "nivelesIds", value: level.id }), el("span", { text: level.nombre })]));
      }
      renderAcademicTree();
    } catch (error) { displayError(alert, error); }
    finally {
      levelList?.setAttribute("aria-busy", "false");
    }
  }
  document.getElementById("level-form")?.addEventListener("submit", async event => {
    event.preventDefault();
    const input = document.getElementById("level-name");
    const errorNode = document.getElementById("level-name-error");
    const value = input.value.trim();
    input.setAttribute("aria-invalid", value ? "false" : "true");
    errorNode.textContent = value ? "" : "Ingresa el nombre del nivel.";
    if (!value) { showAlert(alert, "Corrige los campos marcados antes de continuar.", "danger"); return; }
    const button = event.currentTarget.querySelector("[type=submit]");
    button.disabled = true; button.textContent = "Agregando…";
    try { await repository.createLevel({ nombre: value }); input.value = ""; showAlert(alert, "Nivel académico creado con éxito.", "success"); await load(); }
    catch (error) { errorNode.textContent = error.fields?.nombre ?? ""; if (errorNode.textContent) input.setAttribute("aria-invalid", "true"); displayError(alert, error); }
    finally { button.disabled = false; button.textContent = "Agregar"; }
  });
  document.getElementById("subject-form")?.addEventListener("submit", async event => {
    event.preventDefault();
    const form = event.currentTarget;
    const name = document.getElementById("subject-name");
    const selected = checkedValues(form, "nivelesIds");
    const nameError = document.getElementById("subject-name-error");
    const levelsError = document.getElementById("subject-levels-error");
    const value = name.value.trim();
    name.setAttribute("aria-invalid", value ? "false" : "true");
    nameError.textContent = value ? "" : "Ingresa el nombre de la materia.";
    levelsError.textContent = selected.length ? "" : "Selecciona al menos un nivel.";
    if (!value || !selected.length) { showAlert(alert, "Corrige los campos marcados antes de continuar.", "danger"); return; }
    const button = form.querySelector("[type=submit]");
    button.disabled = true; button.textContent = "Agregando…";
    try { await repository.createSubject({ nombre: value, nivelesIds: selected }); form.reset(); name.value = ""; showAlert(alert, "Materia agregada con éxito.", "success"); await load(); }
    catch (error) {
      nameError.textContent = error.fields?.nombre ?? "";
      levelsError.textContent = error.fields?.nivelIds ?? error.fields?.nivelesIds ?? "";
      if (nameError.textContent) name.setAttribute("aria-invalid", "true");
      displayError(alert, error);
    }
    finally { button.disabled = false; button.textContent = "Agregar"; }
  });
  await load();
}

function checkedValues(root, name) {
  return [...root.querySelectorAll(`[name="${name}"]`)]
    .filter(input => input.checked)
    .map(input => String(input.value));
}

export async function initAdminPaquetes() {
  const container = document.getElementById("admin-package-list");
  const empty = document.getElementById("admin-package-empty");
  const alert = document.getElementById("view-alert");
  async function load() {
    container?.setAttribute("aria-busy", "true");
    try {
      const items = await repository.listPackages();
      clear(container);
       if (empty) empty.hidden = items.length > 0;
       for (const item of items) {
        const edit = el("button", { className: "btn btn-secondary", type: "button" }, "Editar");
        edit.addEventListener("click", async () => {
          const values = await openFormDialog({
            title: "Editar paquete", description: "Actualiza la oferta disponible para los estudiantes.", submitText: "Guardar cambios",
            fields: [
              { name: "nombre", label: "Nombre", required: true, value: item.nombre },
              { name: "descripcion", label: "Descripción", type: "textarea", value: item.descripcion },
              { name: "sesiones", label: "Número de sesiones", type: "number", min: 1, required: true, value: item.sesiones },
              { name: "duracionDias", label: "Vigencia en días", type: "number", min: 1, required: true, value: item.duracionDias },
              { name: "precio", label: "Precio MXN", type: "number", min: .01, step: .01, required: true, value: item.precio }
            ]
          });
          if (!values) return;
          try { await repository.updatePackage(item.id, values); toast("Paquete actualizado.", "success"); showAlert(alert, "Paquete actualizado.", "success"); await load(); }
          catch (error) { displayError(alert, error); }
        });
        const status = el("button", { className: item.activo ? "btn btn-danger" : "btn btn-secondary", type: "button" }, item.activo ? "Desactivar" : "Reactivar");
        status.addEventListener("click", async () => {
          const ok = await confirmAction({ title: "Confirmar estado", description: "El cambio controla si el paquete aparece en el portal del estudiante.", confirmText: "Continuar", danger: item.activo });
          if (!ok) return;
          try { await repository.setPackageActive(item.id, !item.activo); toast("Paquete actualizado.", "success"); showAlert(alert, "Paquete actualizado.", "success"); await load(); }
          catch (error) { displayError(alert, error); }
        });
        const remove = el("button", { className: "btn btn-danger", type: "button" }, "Eliminar");
        remove.addEventListener("click", async () => {
          const ok = await confirmAction({
            title: "Eliminar paquete",
            description: `Se retirará ${item.nombre} del catálogo. Las compras anteriores conservarán su historial.`,
            confirmText: "Eliminar",
            danger: true
          });
          if (!ok) return;
          try { await repository.deletePackage(item.id); toast("Paquete eliminado.", "success"); showAlert(alert, "Paquete eliminado correctamente.", "success"); await load(); }
          catch (error) { displayError(alert, error); }
        });
        container?.append(packageCard(item, el("div", { className: "cluster" }, [edit, status, remove])));
      }
    } catch (error) { displayError(alert, error); }
    finally { container?.setAttribute("aria-busy", "false"); }
  }
  document.getElementById("add-package-button")?.addEventListener("click", async () => {
    const values = await openFormDialog({
      title: "Crear paquete", description: "Todos los valores deben ser mayores que cero.", submitText: "Guardar paquete",
      fields: [
        { name: "nombre", label: "Nombre", required: true },
        { name: "descripcion", label: "Descripción", type: "textarea" },
          { name: "sesiones", label: "Número de sesiones", type: "number", min: 1, required: true },
          { name: "duracionDias", label: "Vigencia en días", type: "number", min: 1, required: true },
        { name: "precio", label: "Precio MXN", type: "number", min: .01, step: .01, required: true }
      ]
    });
    if (!values) return;
    try { await repository.createPackage(values); toast("Paquete agregado correctamente.", "success"); showAlert(alert, "Paquete agregado correctamente.", "success"); await load(); }
    catch (error) { displayError(alert, error); }
  });
  await load();
}

export async function initAdminComprobantes() {
  const body = document.getElementById("proof-table-body");
  const empty = document.getElementById("proof-empty");
  const filter = document.getElementById("proof-filter");
  const alert = document.getElementById("view-alert");
  const transferSummary = document.getElementById("transfer-data-summary");
  const editTransfer = document.getElementById("edit-transfer-data");
  let items = [];
  let transfer = null;
  async function load() {
    body?.setAttribute("aria-busy", "true");
    try {
      [items, transfer] = await Promise.all([repository.listProofs(), repository.getTransferData()]);
      transferSummary.replaceChildren(...[
        ["Banco", transfer.banco],
        ["Titular", transfer.titular],
        ["Cuenta CLABE", transfer.clabe]
      ].map(([label, value]) => el("div", {}, [el("dt", { text: label }), el("dd", { text: value })])));
      render();
    }
    catch (error) { displayError(alert, error); }
    finally { body?.setAttribute("aria-busy", "false"); }
  }
  function render() {
    const filtered = items.filter(item => !filter.value || item.estado === filter.value);
    clear(body);
    if (empty) empty.hidden = filtered.length > 0;
    for (const item of filtered) {
      const actions = el("div", { className: "cluster" });
      actions.append(receiptPreviewButton(item, id => repository.getProofImage(id), error => displayError(alert, error)));
      if (item.estado === "pendiente") {
        const approve = el("button", { type: "button", className: "btn btn-primary" }, "Aprobar");
        const reject = el("button", { type: "button", className: "btn btn-danger" }, "Rechazar");
        approve.addEventListener("click", async () => {
          const ok = await confirmAction({ title: "Aprobar comprobante", description: "Se activará el paquete y se asignarán sus sesiones.", confirmText: "Aprobar" });
          if (!ok) return;
          try { await repository.reviewProof(item.id, "aprobado"); toast("Comprobante aprobado.", "success"); showAlert(alert, "Comprobante aprobado. Se asignaron los créditos del paquete.", "success"); await load(); }
          catch (error) { displayError(alert, error); }
        });
        reject.addEventListener("click", async () => {
          const reason = await openFormDialog({ title: "Rechazar comprobante", description: "Indica un motivo comprensible para el estudiante.", submitText: "Rechazar", fields: [{ name: "motivo", label: "Motivo", type: "textarea", required: true }] });
          if (!reason) return;
          try { await repository.reviewProof(item.id, "rechazado", reason.motivo); toast("Comprobante rechazado.", "success"); showAlert(alert, "Comprobante rechazado. El estudiante puede reenviarlo.", "success"); await load(); }
          catch (error) { displayError(alert, error); }
        });
        actions.append(approve, reject);
      }
      const row = el("tr");
      for (const [label, node] of [
        ["Comprobante", el("span", { text: `#${item.id}` })], ["Archivo", el("span", { text: item.archivoNombre })],
        ["Tamaño", el("span", { text: `${Math.round(Number(item.tamanoBytes ?? 0) / 1024)} KB` })], ["Estado", badge(item.estado)],
        ["Acciones", actions]
      ]) row.append(el("td", { dataset: { label } }, node));
      body?.append(row);
    }
  }
  filter?.addEventListener("change", render);
  editTransfer?.addEventListener("click", async () => {
    const values = await openFormDialog({
      title: "Editar datos bancarios",
      description: "Estos datos se mostrarán a los estudiantes al realizar una compra.",
      submitText: "Guardar datos",
      fields: [
        { name: "banco", label: "Banco", required: true, value: transfer?.banco ?? "" },
        { name: "titular", label: "Titular de la cuenta", required: true, value: transfer?.titular ?? "" },
        { name: "clabe", label: "Cuenta CLABE", required: true, value: transfer?.clabe ?? "" }
      ]
    });
    if (!values) return;
    try {
      await repository.updateTransferData({ ...values, cuenta: values.clabe });
      toast("Datos bancarios actualizados.", "success");
      showAlert(alert, "Los nuevos datos bancarios ya están disponibles para los estudiantes.", "success");
      await load();
    } catch (error) { displayError(alert, error); }
  });
  await load();
}

export async function initAdminClases() {
  const metrics = document.getElementById("class-metrics");
  const classBody = document.getElementById("admin-class-table");
  const empty = document.getElementById("class-empty");
  const alert = document.getElementById("view-alert");
  renderMetricsLoading(metrics, 4);
  classBody?.setAttribute("aria-busy", "true");
  try {
    const classes = await repository.listClasses({ role: "administrador", userId: null });
    renderMetrics(metrics, [
      { label: "Clases", value: classes.length },
      { label: "Solicitadas", value: classes.filter(x => ["pendiente", "solicitada"].includes(x.estado)).length },
      { label: "En curso", value: classes.filter(x => x.estado === "en_curso").length },
      { label: "Completadas", value: classes.filter(x => x.estado === "completada").length }
    ]);
    clear(classBody);
    if (empty) empty.hidden = classes.length > 0;
    for (const item of classes) {
      const row = el("tr");
      const cells = [
        formatDate(item.fechaInicio, { time: false }), formatTime(item.fechaInicio),
        item.estudianteNombre, item.docenteNombre, item.paqueteNombre
      ];
      for (const [i, value] of cells.entries()) row.append(el("td", { dataset: { label: ["Fecha","Hora","Estudiante","Docente","Paquete"][i] }, text: value }));
      row.append(el("td", { dataset: { label: "Estado" } }, badge(item.estado)));
      classBody?.append(row);
    }
  } catch (error) { displayError(alert, error); }
  finally { classBody?.setAttribute("aria-busy", "false"); }
}

export async function initAdminCalificaciones() {
  const summary = document.getElementById("rating-summary");
  const list = document.getElementById("rating-list");
  const alert = document.getElementById("view-alert");
  summary?.setAttribute("aria-busy", "true");
  list?.setAttribute("aria-busy", "true");
  try {
    const [teachers, ratings] = await Promise.all([repository.listTeachers(), repository.listRatings()]);
    clear(summary); clear(list);
    for (const teacher of teachers) summary?.append(el("md-outlined-card", { className: "card metric-card rating-summary-card" }, [
      el("strong", { text: teacher.nombreCompleto }),
      el("span", { className: "metric-value rating-score" }, [el("span", { className: "star-glyph", "aria-hidden": "true", text: "★" }), ` ${Number(teacher.promedioCalificacion ?? 0).toFixed(1)}`])
    ]));
    if (!ratings.length) list?.append(el("p", { text: "Sin calificaciones registradas." }));
    for (const item of ratings) list?.append(el("article", { className: "rating-entry" }, [
      el("div", { className: "rating-entry-header" }, [
        el("strong", { text: item.docenteNombre ?? "Docente" }),
        starRating(item.estrellas)
      ]),
      el("p", { text: item.comentario || "Sin comentario" }), el("small", { text: `Por ${item.estudianteNombre ?? "estudiante"} · ${formatDate(item.creadoEn)}` })
    ]));
  } catch (error) { displayError(alert, error); }
  finally { summary?.setAttribute("aria-busy", "false"); list?.setAttribute("aria-busy", "false"); }
}

function starRating(value) {
  const count = Math.max(0, Math.min(5, Number(value) || 0));
  return el("span", { className: "star-rating", "aria-label": `${count} de 5 estrellas` },
    Array.from({ length: 5 }, (_, index) => el("span", {
      className: index < count ? "star-glyph star-filled" : "star-glyph star-empty",
      "aria-hidden": "true",
      text: index < count ? "★" : "☆"
    }))
  );
}

export async function initAdminReportes() {
  const metrics = document.getElementById("report-metrics");
  const form = document.getElementById("report-filter");
  const from = document.getElementById("report-from");
  const to = document.getElementById("report-to");
  const alert = document.getElementById("view-alert");
  const today = new Date();
  const monthAgo = new Date(today);
  monthAgo.setDate(today.getDate() - 29);
  from.value = dateInputValue(monthAgo);
  to.value = dateInputValue(today);
  try { await loadChart(); }
  catch (error) { displayError(alert, error); return; }

  async function load() {
    metrics?.setAttribute("aria-busy", "true");
    try {
      reportCharts.forEach(chart => chart.destroy());
      reportCharts = [];
      const data = await repository.getReports(reportRange(from.value, to.value));
      const stateTotals = new Map(data.clasesEstado.map(item => [item.estado, Number(item.total ?? 0)]));
      renderMetrics(metrics, [
        { label: "Estudiantes", value: data.operativos.estudiantes ?? 0 },
        { label: "Docentes", value: data.operativos.docentes ?? 0 },
        { label: "Paquetes activos", value: data.operativos.paquetes_activos ?? 0 },
        { label: "Clases registradas", value: data.operativos.clases_registradas ?? 0 }
      ]);
      renderReportCharts(data, stateTotals);
    } catch (error) { displayError(alert, error); }
    finally { metrics?.setAttribute("aria-busy", "false"); }
  }

  form?.addEventListener("submit", event => {
    event.preventDefault();
    if (!form.reportValidity()) return;
    if (from.value > to.value) {
      showAlert(alert, "La fecha Desde no puede ser posterior a Hasta.", "danger");
      return;
    }
    clear(alert);
    load();
  });
  await load();
}

async function loadChart() {
  if (Chart) return;
  const module = await import("chart.js");
  Chart = module.Chart;
  Chart.register(...module.registerables);
}

function renderReportCharts(data, stateTotals) {
  const subjects = data.demandaMateria.map(item => [item.materia, Number(item.total_clases ?? 0)]);
  const levels = data.demandaNivel.map(item => [item.nivel_academico, Number(item.total_clases ?? 0)]);
  const schedules = data.horarios.slice(0, 10).map(item => [scheduleLabel(item), Number(item.total_clases ?? 0)]);
  const approvedPackages = data.paquetesSeleccionados.map(item => [item.paquete, Number(item.compras_aprobadas ?? 0)]);
  const teacherClasses = data.docentesClases.map(item => [item.docente, Number(item.clases_completadas ?? 0)]);
  const teacherRatings = data.docentesCalificados.map(item => [item.docente, Number(item.promedio_calificacion ?? 0), Number(item.total_calificaciones ?? 0)]);
  const completion = ["completada", "rechazada", "cancelada", "no_asistio"].map(state => [state, stateTotals.get(state) ?? 0]);

  createReportChart("subject-demand-chart", barConfig(subjects, true, "Clases"), subjects);
  createReportChart("level-demand-chart", barConfig(levels, true, "Clases"), levels);
  createReportChart("schedule-demand-chart", barConfig(schedules, false, "Clases"), schedules);
  createReportChart("package-approved-chart", barConfig(approvedPackages, true, "Compras aprobadas"), approvedPackages);
  createReportChart("teacher-classes-chart", barConfig(teacherClasses, true, "Completadas"), teacherClasses);
  createReportChart("teacher-rating-chart", ratingConfig(teacherRatings), teacherRatings.map(item => [item[0], `${item[1].toFixed(2)} (${item[2]} evaluaciones)`]));
  createReportChart("completion-chart", barConfig(completion, true, "Clases"), completion);
}

function createReportChart(containerId, config, entries) {
  const container = document.getElementById(containerId);
  if (!container) return;
  clear(container);
  const hasData = entries.some(([, value]) => Number.parseFloat(value) > 0);
  if (!hasData) {
    container.append(el("p", { className: "empty-chart", text: "No hay datos para el periodo seleccionado." }), reportTable(entries));
    return;
  }
  const frame = el("div", { className: "chart-canvas-frame" });
  const canvas = el("canvas", { role: "img", "aria-label": config.options?.plugins?.title?.text ?? "Gráfica de reporte" });
  frame.append(canvas);
  container.append(frame, reportTable(entries));
  reportCharts.push(new Chart(canvas, config));
}

function reportTable(entries) {
  const details = el("details", { className: "chart-data-table" });
  const body = el("tbody");
  for (const [label, value] of entries) body.append(el("tr", {}, [el("th", { scope: "row", text: String(label).replaceAll("_", " ") }), el("td", { text: String(value) })]));
  details.append(el("summary", { text: "Ver datos de la gráfica" }), el("div", { className: "table-wrap" }, el("table", { className: "table-responsive" }, [el("thead", {}, el("tr", {}, [el("th", { text: "Categoría" }), el("th", { text: "Valor" })])), body])));
  return details;
}

function baseChartOptions() {
  return {
    responsive: true,
    maintainAspectRatio: false,
    animation: false,
    interaction: { mode: "index", intersect: false },
    plugins: { legend: { position: "bottom", labels: { usePointStyle: true, boxWidth: 10 } } }
  };
}

function barConfig(entries, horizontal, label) {
  return {
    type: "bar",
    data: { labels: entries.map(item => item[0]), datasets: [{ label, data: entries.map(item => item[1]), backgroundColor: "#2563EB", borderRadius: 7 }] },
    options: { ...baseChartOptions(), indexAxis: horizontal ? "y" : "x", scales: { x: { beginAtZero: true, ticks: { precision: 0 } }, y: { beginAtZero: true, ticks: { precision: 0 } } } }
  };
}

function ratingConfig(entries) {
  return {
    type: "bar",
    data: { labels: entries.map(item => item[0]), datasets: [{ label: "Promedio", data: entries.map(item => item[1]), backgroundColor: "#F59E0B", borderRadius: 7 }] },
    options: {
      ...baseChartOptions(),
      scales: { y: { beginAtZero: true, max: 5, ticks: { stepSize: 1 } } },
      plugins: { ...baseChartOptions().plugins, tooltip: { callbacks: { afterLabel: context => `${entries[context.dataIndex][2]} evaluaciones` } } }
    }
  };
}

function scheduleLabel(item) {
  const days = ["", "Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb"];
  return `${days[Number(item.numero_dia_semana)] ?? "Día"} ${String(item.hora_inicio).padStart(2, "0")}:00`;
}

function reportRange(from, to) {
  const until = new Date(`${to}T00:00:00`);
  until.setDate(until.getDate() + 1);
  return { desde: new Date(`${from}T00:00:00`).toISOString(), hasta: until.toISOString() };
}

function dateInputValue(date) {
  const offset = date.getTimezoneOffset();
  return new Date(date.getTime() - offset * 60000).toISOString().slice(0, 10);
}
