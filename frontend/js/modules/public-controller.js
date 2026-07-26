import { getRepository } from "../repositories/index.js";
import { setSession, homeForRole } from "../auth/session.js";
import { validateLogin, validateRegistration, isValidEmail, hasErrors } from "../validators/common.js";
import { fieldErrors } from "../utils/dom.js";
import { showAlert } from "../components/notifications.js";
import { IS_DEMO_MODE } from "../config.js";

const repository = getRepository();

export function initLogin() {
  const form = document.getElementById("login-form");
  const alert = document.getElementById("view-alert");
  const demoAccess = document.getElementById("demo-access");
  if (demoAccess) demoAccess.hidden = !IS_DEMO_MODE;
  form?.addEventListener("submit", async event => {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(form));
    const errors = validateLogin(values);
    fieldErrors(form, errors);
    if (hasErrors(errors)) {
      showAlert(alert, "Corrige los campos marcados antes de continuar.", "danger");
      return;
    }
    const button = form.querySelector("[type=submit]");
    setButtonState(button, "login", "Ingresando…", true);
    try {
      const user = await repository.login(values);
      setSession(user);
      showAlert(alert, "Sesión iniciada correctamente.", "success");
      location.hash = homeForRole(user.rol);
    } catch (error) {
      showAlert(alert, error.message, "danger");
      form.querySelector("#login-email")?.setAttribute("aria-invalid", "true");
      form.querySelector("#login-password")?.setAttribute("aria-invalid", "true");
    } finally {
      setButtonState(button, "login", "Ingresar", false);
    }
  });
}

export function initRegistration() {
  const form = document.getElementById("register-form");
  const alert = document.getElementById("view-alert");
  form?.addEventListener("submit", async event => {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(form));
    const errors = validateRegistration(values);
    fieldErrors(form, errors);
    if (hasErrors(errors)) {
      showAlert(alert, "Corrige los campos marcados antes de continuar.", "danger");
      return;
    }
    const button = form.querySelector("[type=submit]");
    setButtonState(button, "user-plus", "Creando…", true);
    try {
      const user = await repository.registerStudent(values);
      setSession(user);
      showAlert(alert, "Registro exitoso. Tu cuenta está lista.", "success");
      location.hash = "#/estudiante/inicio";
    } catch (error) {
      showAlert(alert, error.message, "danger");
      fieldErrors(form, error.fields ?? {});
    } finally {
      setButtonState(button, "user-plus", "Crear cuenta", false);
    }
  });
}

export function initRecovery() {
  const form = document.getElementById("recover-form");
  const alert = document.getElementById("view-alert");
  form?.addEventListener("submit", async event => {
    event.preventDefault();
    const values = Object.fromEntries(new FormData(form));
    const errors = isValidEmail(values.correo) ? {} : { correo: "Ingresa un correo válido." };
    fieldErrors(form, errors);
    if (hasErrors(errors)) {
      showAlert(alert, "Ingresa un correo válido para recuperar tu contraseña.", "danger");
      return;
    }
    const button = form.querySelector("[type=submit]");
    setButtonState(button, "upload", "Enviando…", true);
    try {
      await repository.recoverPassword(values);
      showAlert(alert, "Si el correo está registrado, recibirás un enlace de recuperación.", "success");
      form.reset();
    } catch (error) {
      showAlert(alert, error.message, "danger");
    } finally {
      setButtonState(button, "upload", "Enviar enlace", false);
    }
  });
}

function setButtonState(button, iconName, text, disabled) {
  if (!button) return;
  button.disabled = disabled;
  button.textContent = text;
}
