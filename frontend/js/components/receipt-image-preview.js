import { el } from "../utils/dom.js";

export function receiptPreviewButton(receipt, loadImage, onError) {
  const button = el("button", { type: "button", className: "btn btn-secondary" }, "Ver imagen");
  button.addEventListener("click", async () => {
    button.disabled = true;
    button.textContent = "Cargando…";
    try {
      openReceiptImage(receipt, await loadImage(receipt.id));
    } catch (error) {
      onError(error);
    } finally {
      button.disabled = false;
      button.textContent = "Ver imagen";
    }
  });
  return button;
}

function openReceiptImage(receipt, image) {
  const objectUrl = URL.createObjectURL(image);
  const dialog = document.createElement("md-dialog");
  dialog.className = "app-dialog receipt-preview-dialog";
  const close = el("md-text-button", { type: "button" }, "Cerrar");
  const download = el("a", {
    className: "btn btn-secondary",
    href: objectUrl,
    download: receipt.archivoNombre
  }, "Descargar");
  const imageElement = el("img", {
    className: "receipt-preview-image",
    src: objectUrl,
    alt: `Vista previa de ${receipt.archivoNombre}`
  });

  dialog.append(
    el("div", { slot: "headline", text: `Comprobante #${receipt.id}` }),
    el("div", { slot: "content", className: "dialog-content receipt-preview-content" }, [
      imageElement,
      el("div", { className: "dialog-action-row" }, [download, close])
    ])
  );
  document.body.append(dialog);

  const dispose = () => {
    URL.revokeObjectURL(objectUrl);
    dialog.remove();
  };
  close.addEventListener("click", () => dialog.close?.());
  dialog.addEventListener("cancel", event => {
    event.preventDefault();
    dialog.close?.();
  });
  dialog.addEventListener("closed", dispose, { once: true });
  dialog.show?.();
  close.focus();
}
