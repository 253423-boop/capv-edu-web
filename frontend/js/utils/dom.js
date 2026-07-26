export function qs(selector, root = document) {
  return root.querySelector(selector);
}

export function qsa(selector, root = document) {
  return [...root.querySelectorAll(selector)];
}

export function el(tag, options = {}, children = []) {
  const node = document.createElement(materialTag(tag, options));
  if (tag === "textarea") node.setAttribute("type", "textarea");
  for (const [key, value] of Object.entries(options)) {
    if (value == null || value === false) continue;
    if (key === "className") node.className = value;
    else if (key === "text" && node.tagName === "MD-SELECT-OPTION") setMaterialOptionText(node, value);
    else if (key === "text") node.textContent = value;
    else if (key === "dataset") Object.assign(node.dataset, value);
    else if (key.startsWith("aria-")) node.setAttribute(key, value);
    else if (typeof value === "boolean") node.setAttribute(key, "");
    else if (key in node) node[key] = value;
    else node.setAttribute(key, value);
  }
  const items = Array.isArray(children) ? children : [children];
  for (const child of items) {
    if (child == null) continue;
    node.append(isTextMaterialButton(node) && typeof child === "string" ? child.trimStart() : child);
  }
  return node;
}

function isTextMaterialButton(node) {
  return ["MD-FILLED-BUTTON", "MD-OUTLINED-BUTTON", "MD-TEXT-BUTTON"].includes(node.tagName);
}

function materialTag(tag, options) {
  if (tag === "button") {
    const className = String(options.className ?? "");
    if (className.includes("nav-icon-btn")) return "md-icon-button";
    if (className.includes("btn-primary") || className.includes("btn-danger")) return "md-filled-button";
    if (className.includes("btn-secondary")) return "md-outlined-button";
    if (className.includes("btn-link")) return "md-text-button";
  }
  if (tag === "input" && options.type === "checkbox") return "md-checkbox";
  if (tag === "input" && String(options.className ?? "").includes("input") && options.type !== "file") return "md-outlined-text-field";
  if (tag === "select" && String(options.className ?? "").includes("select") && !options.multiple) return "md-outlined-select";
  if (tag === "option") return "md-select-option";
  if (tag === "textarea") return "md-outlined-text-field";
  return tag;
}

function setMaterialOptionText(option, value) {
  option.replaceChildren();
  option.append(el("div", { slot: "headline", text: value }));
}

export function clear(node) {
  node?.replaceChildren();
}

export function setBusy(node, busy) {
  if (!node) return;
  node.setAttribute("aria-busy", String(Boolean(busy)));
}

export function formatDate(iso, options = {}) {
  if (!iso) return "—";
  return new Intl.DateTimeFormat("es-MX", { dateStyle: "medium", timeStyle: options.time === false ? undefined : "short" }).format(toDate(iso));
}

export function formatTime(iso) {
  if (!iso) return "—";
  return new Intl.DateTimeFormat("es-MX", { timeStyle: "short" }).format(toDate(iso));
}

export function formatMoney(value) {
  return new Intl.NumberFormat("es-MX", { style: "currency", currency: "MXN" }).format(Number(value ?? 0));
}

export function fieldErrors(form, errors) {
  for (const input of form.elements) {
    if (!input.name) continue;
    const message = errors[input.name] ?? "";
    input.setAttribute("aria-invalid", message ? "true" : "false");
    if (input.tagName?.startsWith("MD-")) {
      input.error = Boolean(message);
      input.errorText = message;
    }
    const target = document.getElementById(`${input.id}-error`);
    if (target) {
      target.textContent = input.tagName?.startsWith("MD-") ? "" : message;
      target.hidden = input.tagName?.startsWith("MD-") || !message;
    }
  }
}

export function escapeCsv(value) {
  const text = String(value ?? "");
  return `"${text.replaceAll('"', '""')}"`;
}

export function icon(name) {
  const customIcons = ["students"];
  const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
  svg.setAttribute("class", "icon");
  svg.setAttribute("aria-hidden", "true");
  svg.setAttribute("width", "20");
  svg.setAttribute("height", "20");
  const use = document.createElementNS("http://www.w3.org/2000/svg", "use");
  const iconHref = customIcons.includes(name)
    ? `./assets/icons/${name}.svg`
    : `./assets/icons/tabler-sprite.svg#tabler-${name}`;

  use.setAttribute("href", iconHref);
  use.setAttributeNS("http://www.w3.org/1999/xlink", "xlink:href", iconHref);
  svg.append(use);
  return svg;
}

export function toDate(value) {
  if (typeof value === "number") return new Date((value < 1e12 ? value * 1000 : value));
  return new Date(value);
}
