import { API_BASE_URL, REQUEST_TIMEOUT_MS } from "../config.js";
import { getSession, endSession } from "../auth/session.js";
import { AppError } from "../core/app-error.js";

export async function http(path, options = {}) {
  return request(path, options, async response => {
    const payload = response.status === 204 ? null : await response.json().catch(() => null);
    return payload?.data ?? payload;
  });
}

export async function httpBlob(path, options = {}) {
  return request(path, options, response => response.blob(), "image/jpeg,image/png");
}

async function request(path, options, readResponse, accept = "application/json") {
  const controller = new AbortController();
  const timeout = globalThis.setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);
  const session = getSession();
  const headers = new Headers(options.headers ?? {});
  if (!(options.body instanceof FormData) && options.body != null) headers.set("Content-Type", "application/json");
  if (!headers.has("Accept")) headers.set("Accept", accept);
  if (session?.token) headers.set("Authorization", `Bearer ${session.token}`);
  try {
    const response = await fetch(`${API_BASE_URL}${path}`, { ...options, headers, signal: controller.signal });
    if (!response.ok) {
      const payload = await response.json().catch(() => null);
      if (response.status === 401) {
        endSession();
        if (location.hash !== "#/login") location.hash = "#/login";
      }
      const details = payload?.error ?? {};
      const fields = details.fields ?? payload?.errors ?? {};
      throw new AppError(
        details.code ?? payload?.code ?? `HTTP_${response.status}`,
        details.message ?? payload?.message ?? statusMessage(response.status),
        response.status,
        fields
      );
    }
    return readResponse(response);
  } catch (error) {
    if (error.name === "AbortError") throw new AppError("TIMEOUT", "La solicitud tardó demasiado. Intenta de nuevo.", 408);
    if (error instanceof AppError) throw error;
    throw new AppError("NETWORK_ERROR", "No fue posible conectar con el servidor.", 0);
  } finally {
    globalThis.clearTimeout(timeout);
  }
}

function statusMessage(status) {
  return ({
    401: "Tu sesión expiró. Inicia sesión de nuevo.",
    403: "No tienes permisos para realizar esta acción.",
    404: "No se encontraron datos para esta solicitud.",
    409: "La operación entra en conflicto con el estado actual.",
    422: "Revisa los campos enviados.",
    500: "El servidor no pudo completar la operación. Intenta de nuevo."
  })[status] ?? "No fue posible completar la solicitud.";
}
