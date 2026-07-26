$schemaPath = Join-Path $PSScriptRoot '..\data_base\01_estructura.sql'
$outputPath = 'C:\Users\Ivanna\OneDrive\Desktop\CAPV_EDU_MODELO_DATOS.xlsx'
$sql = Get-Content -LiteralPath $schemaPath -Raw

$descriptions = @{
  ROLES='Catálogo de roles de acceso del sistema.'; USUARIOS='Cuenta principal para autenticación, identidad y estado.'
  ESTUDIANTES='Perfil de estudiante asociado a una cuenta.'; DOCENTES='Perfil de docente asociado a una cuenta.'
  NIVELES_ACADEMICOS='Catálogo de niveles escolares.'; MATERIAS='Catálogo de materias académicas.'
  MATERIA_NIVEL='Asociación entre materias y niveles académicos.'; DOCENTE_MATERIA_NIVEL='Competencia de un docente para una materia y nivel.'
  PAQUETES='Oferta comercial de sesiones y precio.'; DATOS_TRANSFERENCIA='Datos bancarios vigentes para transferencias.'
  COMPRAS='Compra de paquete realizada por un estudiante, con snapshots históricos.'; COMPROBANTES_PAGO='Metadatos y revisión de comprobantes de pago.'
  SALDOS_SESION='Saldo de sesiones otorgado por una compra.'; DISPONIBILIDADES_DOCENTE='Bloques de horario disponibles de un docente.'
  CLASES='Clase solicitada, confirmada, cursada o finalizada.'; CONTROLES_CLASE='Registro de inicio y finalización de una clase.'
  MOVIMIENTOS_SALDO='Asignaciones, consumos, reposiciones o ajustes de saldo.'; CALIFICACIONES='Evaluación de una clase por el estudiante.'
  REFRESH_TOKENS='Tokens de renovación almacenados como hash.'; PASSWORD_RESET_TOKENS='Tokens de recuperación almacenados como hash.'
  HISTORIAL_ESTADOS='Historial genérico de cambios de estado.'; AUDITORIA='Registro de acciones, resultados y contexto de solicitudes.'
}

$tableDefinitions = [regex]::Matches($sql, '(?ms)CREATE TABLE\s+([A-Z_]+)\s*\((.*?)\)\s*ENGINE=InnoDB;')
$tables = @()
foreach ($match in $tableDefinitions) {
  $name = $match.Groups[1].Value
  $body = $match.Groups[2].Value
  $columns = @()
  foreach ($line in ($body -split "`n")) {
    $trimmed = $line.Trim()
    if ($trimmed -match '^([a-z][a-z0-9_]*)\s+([A-Z]+(?:\([^)]*\))?(?:\s+UNSIGNED)?)') {
      $columns += [pscustomobject]@{ Name=$matches[1]; Type=$matches[2]; Definition=$trimmed.TrimEnd(',') }
    }
  }
  $foreignKeys = @()
  foreach ($fk in [regex]::Matches($body, 'FOREIGN KEY\s*\(([^)]+)\)\s*REFERENCES\s+([A-Z_]+)\s*\(([^)]+)\)')) {
    $foreignKeys += [pscustomobject]@{ Local=$fk.Groups[1].Value; Parent=$fk.Groups[2].Value; ParentColumns=$fk.Groups[3].Value }
  }
  $tables += [pscustomobject]@{ Name=$name; Body=$body; Columns=$columns; ForeignKeys=$foreignKeys }
}

$excel = New-Object -ComObject Excel.Application
$excel.Visible = $false
$excel.DisplayAlerts = $false
$book = $excel.Workbooks.Add()
$sheetEntities = $book.Worksheets.Item(1); $sheetEntities.Name='Entidades'
$sheetRelations = $book.Worksheets.Add(); $sheetRelations.Name='Relaciones'
$sheetAttributes = $book.Worksheets.Add(); $sheetAttributes.Name='Atributos'

function Format-Sheet($sheet, $headers) {
  for ($i=0; $i -lt $headers.Count; $i++) { $sheet.Cells.Item(1,$i+1) = $headers[$i] }
  $header = $sheet.Range($sheet.Cells.Item(1,1), $sheet.Cells.Item(1,$headers.Count))
  $header.Font.Bold = $true; $header.Font.Color = 16777215; $header.Interior.Color = 4194304
  $header.HorizontalAlignment = -4108; $header.VerticalAlignment = -4108
  $sheet.Rows.Item(1).RowHeight = 30
  $sheet.Cells.WrapText = $true
  $sheet.Cells.VerticalAlignment = -4160
}

Format-Sheet $sheetEntities @('#','ENTIDAD ID','ENTIDAD NOMBRE','ENTIDAD DESCRIPCIÓN','ENTIDAD ATRIBUTOS')
$row=2; $entityId=1
foreach ($table in $tables) {
  $attributes = ($table.Columns | ForEach-Object { $_.Name }) -join ', '
  $sheetEntities.Cells.Item($row,1)=$entityId; $sheetEntities.Cells.Item($row,2)=$entityId
  $sheetEntities.Cells.Item($row,3)=$table.Name; $sheetEntities.Cells.Item($row,4)=$descriptions[$table.Name]
  $sheetEntities.Cells.Item($row,5)=$attributes
  $row++; $entityId++
}

Format-Sheet $sheetRelations @('#','RELACIÓN ID','RELACIÓN NOMBRE','RELACIÓN TIPO','ENTIDAD ANTECEDENTE','ENTIDAD CONSECUENTE','RELACIÓN DESCRIPCIÓN','RELACIÓN ATRIBUTOS')
$row=2; $relationId=1
foreach ($table in $tables) {
  foreach ($fk in $table.ForeignKeys) {
    $sheetRelations.Cells.Item($row,1)=$relationId; $sheetRelations.Cells.Item($row,2)=$relationId
    $sheetRelations.Cells.Item($row,3)='Tiene'; $sheetRelations.Cells.Item($row,4)='Uno-a-muchos'
    $sheetRelations.Cells.Item($row,5)=$fk.Parent; $sheetRelations.Cells.Item($row,6)=$table.Name
    $sheetRelations.Cells.Item($row,7)="Una fila de $($fk.Parent) puede relacionarse con varias filas de $($table.Name); cada fila de $($table.Name) referencia una fila de $($fk.Parent)."
    $sheetRelations.Cells.Item($row,8)="FK local: $($fk.Local) -> $($fk.Parent).$($fk.ParentColumns)"
    $row++; $relationId++
  }
}

Format-Sheet $sheetAttributes @('#','ENTIDAD ID','ENTIDAD NOMBRE','ENTIDAD ATRIBUTO','DESCRIPCIÓN','TIPO DE DATOS','RANGO / REGLAS')
$row=2; $entityId=1
foreach ($table in $tables) {
  foreach ($column in $table.Columns) {
    $description = if ($column.Name -eq 'id') { 'Identificador único de la fila.' } elseif ($column.Name -match '_id$') { 'Identificador de la entidad relacionada o referencia interna.' } elseif ($column.Name -match 'estado') { 'Estado controlado por reglas CHECK del esquema.' } elseif ($column.Name -match 'creado_en|actualizado_en|_en$') { 'Fecha y hora del evento o registro.' } else { "Atributo $($column.Name) de la entidad $($table.Name)." }
    $rules = $column.Definition -replace "^$($column.Name)\s+", ''
    $sheetAttributes.Cells.Item($row,1)=$row-1; $sheetAttributes.Cells.Item($row,2)=$entityId
    $sheetAttributes.Cells.Item($row,3)=$table.Name; $sheetAttributes.Cells.Item($row,4)=$column.Name
    $sheetAttributes.Cells.Item($row,5)=$description; $sheetAttributes.Cells.Item($row,6)=$column.Type
    $sheetAttributes.Cells.Item($row,7)=$rules
    $row++
  }
  $entityId++
}

foreach ($sheet in @($sheetEntities,$sheetRelations,$sheetAttributes)) {
  $sheet.UsedRange.Borders.LineStyle = 1
  $sheet.UsedRange.Columns.AutoFit() | Out-Null
  $sheet.Columns.Item(4).ColumnWidth = 28
  $sheet.Columns.Item(5).ColumnWidth = 46
  if ($sheet.Name -eq 'Relaciones') { $sheet.Columns.Item(7).ColumnWidth=50; $sheet.Columns.Item(8).ColumnWidth=40 }
  if ($sheet.Name -eq 'Atributos') { $sheet.Columns.Item(5).ColumnWidth=45; $sheet.Columns.Item(7).ColumnWidth=55 }
  $sheet.Application.ActiveWindow.SplitRow = 1; $sheet.Application.ActiveWindow.FreezePanes = $true
}

$book.SaveAs($outputPath, 51)
$book.Close($true); $excel.Quit()
