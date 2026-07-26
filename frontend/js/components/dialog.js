import { el } from "../utils/dom.js";

export function confirmAction({ title, description, confirmText = "Confirmar", danger = false }) {
  return new Promise(resolve => {
    const dialog = document.createElement("md-dialog");
    dialog.className = danger ? "app-dialog danger-dialog" : "app-dialog";
    const cancel = el("md-text-button", { type: "button" }, "Cancelar");
    const confirm = el("md-filled-button", { type: "button", className: danger ? "danger-action" : "" }, confirmText);
    dialog.append(
      el("div", { slot: "headline", text: title }),
      el("div", { slot: "content", className: "dialog-content" }, [
        el("p", { text: description }),
        el("div", { className: "dialog-action-row" }, [cancel, confirm])
      ])
    );
    document.body.append(dialog);
    const finish = value => {
      dialog.close?.();
      dialog.remove();
      resolve(value);
    };
    cancel.addEventListener("click", () => finish(false));
    confirm.addEventListener("click", () => finish(true));
    dialog.addEventListener("cancel", event => { event.preventDefault(); finish(false); }, { once: true });
    dialog.show?.();
    confirm.focus();
  });
}
