# Reglas de negocio

## Identidad y cuentas

- RN-01: solo el rol `ESTUDIANTE` puede registrarse públicamente.
- RN-02: una cuenta docente solo puede ser creada o habilitada por un administrador.
- RN-03: `correo_normalizado` debe ser único y compararse en minúsculas.
- RN-04: la contraseña debe tener mínimo 8 caracteres y persistirse con BCrypt.
- RN-05: cuentas desactivadas o con baja lógica no pueden autenticarse.
- RN-06: la baja lógica no elimina pagos, reservas, sesiones ni calificaciones.

## Catálogos académicos

- RN-07: un nivel y una materia activos no pueden repetirse por nombre normalizado.
- RN-08: una materia puede asociarse con varios niveles.
- RN-09: un docente puede asociarse con varias combinaciones materia–nivel.

## Paquetes y comprobantes

- RN-10: seleccionar un paquete crea una compra `pendiente`.
- RN-11: solo un comprobante en `pendiente` o `en_revision` puede resolverse.
- RN-12: aprobar activa la compra y asigna exactamente las sesiones del paquete.
- RN-13: rechazar permite una nueva carga sin borrar el historial anterior.
- RN-14: comprobantes permitidos: JPG, JPEG o PNG, máximo 5 MB.
- RN-15: el precio y número de sesiones se copian como snapshot en la compra.

## Disponibilidad y reservas

- RN-16: solo se publican bloques futuros con inicio anterior al fin.
- RN-17: un docente no puede publicar bloques traslapados.
- RN-18: un bloque reservado no puede eliminarse.
- RN-19: el estudiante requiere paquete activo y saldo mayor a cero.
- RN-20: un bloque solo puede vincularse a una reserva no cancelada.
- RN-21: estados: `solicitada`, `aceptada`, `rechazada`, `cancelada`, `en_curso`, `completada`.
- RN-22: cada transición debe validarse con una máquina de estados explícita.

## Clase y calificación

- RN-23: solo una reserva aceptada puede iniciar.
- RN-24: una clase iniciada no puede iniciarse nuevamente.
- RN-25: solo una clase `en_curso` puede finalizar.
- RN-26: al finalizar se descuenta un crédito dentro de la misma transacción.
- RN-27: solo sesiones completadas pueden calificarse.
- RN-28: máximo una calificación por estudiante y sesión.
- RN-29: puntuación entera entre 1 y 5.
- RN-30: reportes se calculan desde consultas reales, nunca desde constantes HTML.
