[CmdletBinding()]
param(
    [string]$PgHost = 'localhost',
    [int]$Port = 5432,
    [string]$Database = 'descanso_by_gi',
    [string]$Username
)

$ErrorActionPreference = 'Stop'

if ([string]::IsNullOrWhiteSpace($Username)) {
    $Username = Read-Host 'Usuario de PostgreSQL'
}

if ([string]::IsNullOrWhiteSpace($Username)) {
    throw 'Tenés que indicar el usuario de PostgreSQL.'
}

# Busca pg_dump en PATH y usa la instalación habitual de PostgreSQL 18 como alternativa.
$pgDumpCommand = Get-Command 'pg_dump.exe' -ErrorAction SilentlyContinue
if ($pgDumpCommand) {
    $pgDump = $pgDumpCommand.Source
} else {
    $pgDump = 'C:\Program Files\PostgreSQL\18\bin\pg_dump.exe'
}

if (-not (Test-Path -LiteralPath $pgDump)) {
    throw "No se encontró pg_dump. Instalá las herramientas de PostgreSQL o agregá pg_dump.exe al PATH."
}

# Guarda el archivo dentro del repositorio para que pueda entregarse junto al proyecto.
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$dumpDirectory = Join-Path $repoRoot 'database\dumps'
New-Item -ItemType Directory -Path $dumpDirectory -Force | Out-Null

$timestamp = Get-Date -Format 'yyyyMMdd_HHmmss'
$dumpPath = Join-Path $dumpDirectory "descanso_by_gi_$timestamp.sql"

# El dump incluye el esquema y el catálogo. Las tablas que pueden contener datos personales
# o pedidos reales se conservan en el esquema, pero se exportan vacías.
$pgDumpArguments = @(
    "--host=$PgHost"
    "--port=$Port"
    "--username=$Username"
    "--dbname=$Database"
    '--format=plain'
    '--schema=public'
    '--no-owner'
    '--no-privileges'
    '--password'
    '--exclude-table-data=public.usuarios'
    '--exclude-table-data=public.carritos'
    '--exclude-table-data=public.items_carrito'
    '--exclude-table-data=public.pedidos'
    '--exclude-table-data=public.detalles_pedido'
    "--file=$dumpPath"
)

Write-Host "Generando dump de '$Database' en: $dumpPath"
Write-Host 'pg_dump va a solicitar la contraseña; no queda guardada en el script.'

try {
    & $pgDump @pgDumpArguments
    if ($LASTEXITCODE -ne 0) {
        throw "pg_dump terminó con código $LASTEXITCODE."
    }

    $dumpFile = Get-Item -LiteralPath $dumpPath
    if ($dumpFile.Length -eq 0) {
        throw 'pg_dump generó un archivo vacío.'
    }

    # Una base vacía ya tiene public. Supabase puede exportar opciones de columna
    # que la distribución estándar de PostgreSQL no reconoce.
    $sql = [IO.File]::ReadAllText($dumpPath)
    $sql = $sql.Replace('CREATE SCHEMA public;', 'CREATE SCHEMA IF NOT EXISTS public;')
    $sql = [regex]::Replace($sql, '(?m)^ALTER TABLE ONLY public\.[^\r\n]+ SET \(pg_attver=\d+\);\r?\n', '')
    # Incluye los índices del modelo incluso si se genera desde una base anterior a su despliegue.
    $indices = @(
        'CREATE INDEX IF NOT EXISTS idx_productos_marca ON public.productos USING btree (marca_id);'
        'CREATE INDEX IF NOT EXISTS idx_productos_categoria ON public.productos USING btree (categoria_id);'
        'CREATE INDEX IF NOT EXISTS idx_imagenes_producto ON public.imagenes USING btree (producto_id);'
        'CREATE INDEX IF NOT EXISTS idx_carritos_usuario ON public.carritos USING btree (usuario_id);'
        'CREATE INDEX IF NOT EXISTS idx_items_carrito ON public.items_carrito USING btree (carrito_id);'
        'CREATE INDEX IF NOT EXISTS idx_items_producto ON public.items_carrito USING btree (producto_id);'
        'CREATE INDEX IF NOT EXISTS idx_pedidos_usuario ON public.pedidos USING btree (usuario_id);'
        'CREATE INDEX IF NOT EXISTS idx_detalles_pedido ON public.detalles_pedido USING btree (pedido_id);'
        'CREATE INDEX IF NOT EXISTS idx_detalles_producto ON public.detalles_pedido USING btree (producto_id);'
    )
    $marcaFinDump = '-- PostgreSQL database dump complete'
    $posicionFinDump = $sql.IndexOf($marcaFinDump, [StringComparison]::Ordinal)
    if ($posicionFinDump -lt 0) {
        throw 'No se encontró el marcador final del dump para incorporar los índices.'
    }
    foreach ($indice in $indices) {
        $nombreIndice = [regex]::Match($indice, '^CREATE INDEX IF NOT EXISTS ([a-z0-9_]+)').Groups[1].Value
        $patronExistente = '(?m)^CREATE INDEX(?: IF NOT EXISTS)? ' + [regex]::Escape($nombreIndice) + '\b'
        if (-not [regex]::IsMatch($sql, $patronExistente)) {
            $bloque = $indice + [Environment]::NewLine + [Environment]::NewLine
            $sql = $sql.Insert($posicionFinDump, $bloque)
            $posicionFinDump += $bloque.Length
        }
    }
    [IO.File]::WriteAllText($dumpPath, $sql)

    Write-Host "Dump creado correctamente ($([math]::Round($dumpFile.Length / 1MB, 2)) MB)."
} catch {
    Remove-Item -LiteralPath $dumpPath -Force -ErrorAction SilentlyContinue
    throw
}
