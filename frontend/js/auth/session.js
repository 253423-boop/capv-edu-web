import { STORAGE_PREFIX } from "../config.js";

const SESSION_KEY = `${STORAGE_PREFIX}:session`;

const VALID_ROLES = new Set(["administrador", "estudiante", "docente"]);

export function getSession() {
  const session = loadSession();
  if (!session) return null;
  if (!isValidSession(session)) {
    clearSession();
    return null;
  }
  if (session.expiresAt && new Date(session.expiresAt).getTime() <= Date.now()) {
    clearSession();
    return null;
  }
  return session;
}

export function setSession(user, token = user?.token ?? "demo-token") {
  const ttl = Number(user?.expiresInSeconds ?? 8 * 60 * 60);
  const expiresAt = new Date(Date.now() + ttl * 1000).toISOString();
  return saveSession({ user, token, expiresAt });
}

export function endSession() {
  clearSession();
}

export function homeForRole(role) {
  return ({
    administrador: "#/admin/inicio",
    estudiante: "#/estudiante/inicio",
    docente: "#/docente/inicio"
  })[role] ?? "#/login";
}

function isValidSession(session) {
  return Boolean(
    session &&
    typeof session.token === "string" &&
    session.token.trim() &&
    session.user &&
    typeof session.user.id === "string" &&
    typeof session.user.nombre === "string" &&
    typeof session.user.correo === "string" &&
    VALID_ROLES.has(session.user.rol) &&
    typeof session.expiresAt === "string" &&
    Number.isFinite(new Date(session.expiresAt).getTime())
  );
}

function loadSession() {
  const raw = sessionStorage.getItem(SESSION_KEY);
  if (!raw) return null;
  try { return JSON.parse(raw); } catch { clearSession(); return null; }
}

function saveSession(session) {
  sessionStorage.setItem(SESSION_KEY, JSON.stringify(session));
  return session;
}

function clearSession() {
  sessionStorage.removeItem(SESSION_KEY);
}
