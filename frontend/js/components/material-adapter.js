export function upgradeMaterialControls(root = document) {
  upgradeButtons(root);
  upgradeTextFields(root);
  upgradeSelects(root);
}

function upgradeButtons(root) {
  for (const node of [...root.querySelectorAll("button.btn, a.btn")]) {
    if (node.closest("md-filled-button,md-outlined-button,md-text-button,md-icon-button")) continue;
    const className = node.className;
    const tag = className.includes("btn-primary") || className.includes("btn-danger")
      ? "md-filled-button"
      : className.includes("btn-link")
        ? "md-text-button"
        : "md-outlined-button";
    const material = document.createElement(tag);
    copyAttributes(node, material);
    if (node.matches("a[href]")) material.setAttribute("href", node.getAttribute("href"));
    material.className = className;
    material.replaceChildren(...[...node.childNodes].map(child => child.cloneNode(true)));
    node.replaceWith(material);
  }
}

function upgradeTextFields(root) {
  for (const input of [...root.querySelectorAll("input.input, textarea.textarea")]) {
    if (input.type === "file" || input.closest("md-outlined-text-field")) continue;
    const field = document.createElement("md-outlined-text-field");
    copyAttributes(input, field);
    field.className = input.className;
    if (input.tagName === "TEXTAREA") field.setAttribute("type", "textarea");
    const label = input.id ? root.querySelector(`label[for="${CSS.escape(input.id)}"]`) : null;
    if (label?.textContent?.trim()) {
      field.setAttribute("label", label.textContent.trim());
      label.classList.add("sr-only");
    }
    const error = input.id ? root.querySelector(`#${CSS.escape(input.id)}-error`) : null;
    if (error) error.hidden = true;
    input.replaceWith(field);
  }
}

function upgradeSelects(root) {
  for (const select of [...root.querySelectorAll("select.select")]) {
    if (select.multiple || select.closest("md-outlined-select")) continue;
    const field = document.createElement("md-outlined-select");
    copyAttributes(select, field);
    field.className = select.className;
    const label = select.id ? root.querySelector(`label[for="${CSS.escape(select.id)}"]`) : null;
    if (label?.textContent?.trim()) {
      field.setAttribute("label", label.textContent.trim());
      label.classList.add("sr-only");
    }
    for (const option of [...select.options]) {
      field.append(materialOption(option.value, option.textContent, option.selected, option.disabled));
    }
    select.replaceWith(field);
  }
}

function materialOption(value, text, selected = false, disabled = false) {
  const option = document.createElement("md-select-option");
  option.value = value;
  if (selected) option.selected = true;
  if (disabled) option.disabled = true;
  const headline = document.createElement("div");
  headline.slot = "headline";
  headline.textContent = text;
  option.append(headline);
  return option;
}

function copyAttributes(from, to) {
  for (const attr of from.attributes) {
    to.setAttribute(attr.name, attr.value);
  }
  if (from.value != null) to.value = from.value;
  if (from.disabled) to.disabled = true;
  if (from.required) to.required = true;
}
