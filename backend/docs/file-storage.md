# Estrategia de comprobantes

## Local

`FILE_STORAGE=local` y `UPLOAD_DIR=uploads`. Se guarda en:

`uploads/{compraId}/{uuid}`

En la base solo se conserva `storage_key`, nombre original, MIME, tamaño y hash SHA-256.

## AWS S3

`FILE_STORAGE=s3`, bucket privado y prefijo configurable. El rol de Elastic Beanstalk requiere exclusivamente:

- `s3:PutObject`
- `s3:GetObject`
- `s3:DeleteObject`

sobre el prefijo de comprobantes. Activar cifrado, bloqueo de acceso público, ciclo de vida y logs de auditoría.

## Regla de migración

Controllers y services dependen de `FileStorage`; solo `AppServices` decide entre `LocalFileStorage` y `S3FileStorage`.
