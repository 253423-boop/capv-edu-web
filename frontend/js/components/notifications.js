import { el } from "../utils/dom.js";

export function showAlert(container, message, type = "info") {
  if (!container) return;
  if (!container.hasAttribute("aria-live")) container.setAttribute("aria-live", "polite");
  container.replaceChildren(el("div", {
    className: `alert alert-${type}`,
    role: type === "danger" ? "alert" : "status",
    text: message
  }));
}

export function clearAlert(container) {
  container?.replaceChildren();
}

export function ensureToastRegion() {
  let region = document.getElementById("toast-region");
  if (!region) {
    region = el("div", { id: "toast-region", className: "toast-region", "aria-live": "polite", "aria-label": "Notificaciones" });
    document.body.append(region);
  }
  return region;
}

export function toast(message, type = "info", timeout = 3500) {
  const region = ensureToastRegion();
  const item = el("div", { className: `alert alert-${type} toast`, role: type === "danger" ? "alert" : "status", text: message });
  region.append(item);
  window.setTimeout(() => item.remove(), timeout);
}
