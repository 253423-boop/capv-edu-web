import { el } from "../utils/dom.js";

export function openFormDialog({ title, description = "", submitText = "Guardar", fields = [] }) {
  return new Promise(resolve => {
    const dialog = document.createElement("md-dialog");
    dialog.className = "app-dialog";
    const titleId = `dialog-title-${Date.now()}`;
    const descId = `dialog-desc-${Date.now()}`;
    dialog.setAttribute("aria-labelledby", titleId);
    if (description) dialog.setAttribute("aria-describedby", descId);
    dialog.append(el("div", { slot: "headline", id: titleId, text: title }));
    const form = el("form", { slot: "content", className: "dialog-body" });
    if (description) form.append(el("p", { id: descId, text: description }));

    for (const field of fields) {
      const id = `dialog-${field.name}`;
      const wrapper = el("div", { className: "field" });
      wrapper.append(el("label", { htmlFor: id, text: field.label }));
      let control;
      if (field.type === "select") {
        control = field.multiple
          ? multiCheckboxes({ id, field })
          : el("select", { id, name: field.name, className: "select", label: field.label, required: Boolean(field.required) });
        if (!field.multiple) control.append(el("option", { value: "", text: "Selecciona…" }));
        if (!field.multiple) for (const option of field.options ?? []) control.append(el("option", { value: option.value, text: option.label, selected: isSelected(field.value, option.value) }));
      } else if (field.type === "textarea") {
        control = el("textarea", { id, name: field.name, className: "textarea", label: field.label, required: Boolean(field.required), placeholder: field.placeholder ?? "", value: field.value ?? "" });
      } else {
        control = el("input", {
          id, name: field.name, className: "input", label: field.label, type: field.type ?? "text",
          required: Boolean(field.required), min: field.min ?? "", max: field.max ?? "", minLength: field.minLength ?? "", step: field.step ?? "", placeholder: field.placeholder ?? "", value: field.value ?? ""
        });
      }
      wrapper.append(control);
      form.append(wrapper);
    }

    const cancel = el("md-text-button", { type: "button" }, "Cancelar");
    form.id = `dialog-form-${Date.now()}`;
    const submit = el("md-filled-button", { type: "submit" }, submitText);
    form.append(el("div", { className: "dialog-action-row" }, [cancel, submit]));
    dialog.append(form);
    document.body.append(dialog);

    const finish = value => {
      dialog.close?.();
      dialog.remove();
      resolve(value);
    };
    cancel.addEventListener("click", () => finish(null));
    dialog.addEventListener("cancel", event => { event.preventDefault(); finish(null); }, { once: true });
    form.addEventListener("submit", event => {
      event.preventDefault();
      if (!form.reportValidity()) return;
      const result = {};
      for (const field of fields) {
        const controls = [...form.querySelectorAll(`[name="${field.name}"]`)];
        if (field.multiple) {
          result[field.name] = controls.filter(control => control.checked).map(control => control.value);
          if (field.required && !result[field.name].length) {
            controls[0]?.focus();
            return;
          }
        } else {
          result[field.name] = controls[0].value;
        }
      }
      finish(result);
    });
    dialog.show?.();
    form.querySelector("input,select,textarea,md-outlined-text-field,md-outlined-select")?.focus();
  });
}

function multiCheckboxes({ id, field }) {
  const list = el("div", { className: "dialog-multiselect", role: "group", "aria-label": field.label });
  for (const [index, option] of (field.options ?? []).entries()) {
    const optionId = `${id}-${index}`;
    list.append(el("label", { htmlFor: optionId, className: "dialog-multiselect-option" }, [
      el("input", { id: optionId, type: "checkbox", name: field.name, value: option.value, checked: isSelected(field.value, option.value) }),
      el("span", { text: option.label })
    ]));
  }
  return list;
}

function isSelected(value, optionValue) {
  const values = Array.isArray(value) ? value : value == null ? [] : [value];
  return values.map(String).includes(String(optionValue));
}
