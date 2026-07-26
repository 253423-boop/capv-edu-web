export function normalizeEmail(value) {
  return String(value ?? "").trim().toLowerCase();
}

export function isValidEmail(value) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(normalizeEmail(value));
}

export function required(value) {
  return String(value ?? "").trim().length > 0;
}

export function validateLogin(values) {
  const errors = {};
  if (!isValidEmail(values.correo)) errors.correo = "Ingresa un correo válido.";
  if (String(values.contrasena ?? "").length < 8) errors.contrasena = "La contraseña debe tener al menos 8 caracteres.";
  return errors;
}

export function validateRegistration(values) {
  const errors = {};
  if (String(values.nombre ?? "").trim().length < 3) errors.nombre = "Ingresa el nombre completo.";
  if (!isValidEmail(values.correo)) errors.correo = "Ingresa un correo válido.";
  if (String(values.contrasena ?? "").length < 8) errors.contrasena = "La contraseña debe tener al menos 8 caracteres.";
  return errors;
}

export function validateProof(file, allowedTypes, maxSize) {
  if (!file) return "Selecciona un archivo.";
  if (!allowedTypes.includes(file.type)) return "Formato no válido. Utiliza JPG, JPEG o PNG.";
  if (file.size > maxSize) return "El archivo supera el máximo de 5 MB.";
  return "";
}

export function hasErrors(errors) {
  return Object.keys(errors).length > 0;
}
