$schemaPath = Join-Path $PSScriptRoot '..\data_base\01_estructura.sql'
$outputPath = 'C:\Users\Ivanna\OneDrive\Desktop\CAPV_EDU_ENTIDADES_ATRIBUTOS.docx'
$sql = Get-Content -LiteralPath $schemaPath -Raw
$entityDescriptions = @{
  ROLES='Catálogo de roles de acceso.'; USUARIOS='Cuenta principal de autenticación.'; ESTUDIANTES='Perfil de estudiante.'; DOCENTES='Perfil de docente.'
  NIVELES_ACADEMICOS='Catálogo de niveles.'; MATERIAS='Catálogo de materias.'; MATERIA_NIVEL='Relación materia-nivel.'; DOCENTE_MATERIA_NIVEL='Competencia docente.'
  PAQUETES='Oferta de sesiones.'; DATOS_TRANSFERENCIA='Datos bancarios.'; COMPRAS='Compra histórica de paquete.'; COMPROBANTES_PAGO='Comprobante y revisión.'
  SALDOS_SESION='Saldo de sesiones.'; DISPONIBILIDADES_DOCENTE='Horario disponible.'; CLASES='Clase del estudiante.'; CONTROLES_CLASE='Control de clase.'
  MOVIMIENTOS_SALDO='Movimiento de saldo.'; CALIFICACIONES='Evaluación de clase.'; REFRESH_TOKENS='Token de renovación.'; PASSWORD_RESET_TOKENS='Token de recuperación.'
  HISTORIAL_ESTADOS='Cambio de estado.'; AUDITORIA='Registro de auditoría.'
}
$tableDefinitions = [regex]::Matches($sql, '(?ms)CREATE TABLE\s+([A-Z_]+)\s*\((.*?)\)\s*ENGINE=InnoDB;')
$rows = @(); $entityId = 1; $attributeId = 1
foreach ($definition in $tableDefinitions) {
  $entity = $definition.Groups[1].Value; $body = $definition.Groups[2].Value
  foreach ($line in ($body -split "`n")) {
    $text = $line.Trim().TrimEnd(',')
    if ($text -cmatch '^([a-z][a-z0-9_]*)\s+([A-Z]+(?:\([^)]*\))?(?:\s+UNSIGNED)?)') {
      $attribute = $Matches[1]; $type = $Matches[2]
      $description = if ($attribute -eq 'id') { 'Identificador único de la fila.' } elseif ($attribute -match '_id$') { 'Identificador o referencia a una entidad relacionada.' } elseif ($attribute -match 'estado') { 'Estado controlado por reglas del esquema.' } elseif ($attribute -match '_en$') { 'Fecha y hora del evento o registro.' } elseif ($attribute -match 'nombre') { 'Nombre o valor textual de la entidad.' } else { "Atributo $attribute de $entity." }
      $rules = $text -replace "^$attribute\s+", ''
      $rows += [pscustomobject]@{ Number=$attributeId; EntityId=$entityId; Entity=$entity; Attribute=$attribute; Description=$description; Type=$type; Rules=$rules }
      $attributeId++
    }
  }
  $entityId++
}

$word = New-Object -ComObject Word.Application
$word.Visible = $false; $word.DisplayAlerts = 0
$document = $word.Documents.Add()
$section = $document.Sections.Item(1)
$section.PageSetup.Orientation = 1
$section.PageSetup.TopMargin = 36; $section.PageSetup.BottomMargin = 36; $section.PageSetup.LeftMargin = 32; $section.PageSetup.RightMargin = 32
$headers = @('#','ENTIDAD ID','ENTIDAD NOMBRE','ENTIDAD ATRIBUTO','DESCRIPCIÓN','TIPO DE DATOS','RANGO DE VALORES / REGLAS')
$lines = @($headers -join "`t")
foreach ($item in $rows) {
  $values = @($item.Number,$item.EntityId,$item.Entity,$item.Attribute,$item.Description,$item.Type,$item.Rules)
  $lines += (($values | ForEach-Object { ([string]$_).Replace("`t",' ').Replace("`r",' ').Replace("`n",' ') }) -join "`t")
}
$document.Content.Text = "CAPV EDU - Entidades, atributos, tipos de datos y reglas`rFuente: data_base/01_estructura.sql. Cada fila representa un atributo definido en el esquema.`r`r" + ($lines -join "`r")
$titleRange = $document.Range(0,53); $titleRange.Font.Bold = $true; $titleRange.Font.Size = 18; $titleRange.Font.Color = 10826216
$start = $document.Content.Text.IndexOf($headers[0])
$tableRange = $document.Range($start, $document.Content.End - 1)
$table = $tableRange.ConvertToTable(1, $rows.Count + 1, 7)
$table.Borders.Enable = 1; $table.AllowAutoFit = $false
for ($c=1; $c -le $headers.Count; $c++) { $table.Cell(1,$c).Range.Font.Bold = $true; $table.Cell(1,$c).Range.Font.Color = 16777215; $table.Cell(1,$c).Shading.BackgroundPatternColor = 4194304 }
$table.Rows.Item(1).HeadingFormat = -1
$widths = @(24,40,85,105,180,100,190)
for ($c=1; $c -le $widths.Count; $c++) { $table.Columns.Item($c).Width = $widths[$c-1] }
$table.Range.Font.Size = 7
$document.SaveAs2($outputPath,16)
$document.Close(); $word.Quit()
