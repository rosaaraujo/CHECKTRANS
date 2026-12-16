param(
    [Parameter(Mandatory = $true)][string]$Servidor,
    [string]$Usuario = 'ubuntu',
    [int]$Puerto = 22,
    [string]$Clave = "$HOME\.ssh\checktrans_copias",
    [string]$HostsConocidos = "$HOME\.ssh\known_hosts",
    [string]$Destino = "$HOME\checktrans-copias",
    [ValidateRange(1, 1000)][int]$Conservar = 30
)

$ErrorActionPreference = 'Stop'

function Write-Registro([string]$Texto) {
    $linea = '{0:yyyy-MM-dd HH:mm:ss}  {1}' -f (Get-Date), $Texto
    Add-Content -LiteralPath (Join-Path $Destino 'registro.txt') -Value $linea -Encoding UTF8
    Write-Output $linea
}

function Receive-Copia([string]$Ruta) {
    $inicio = New-Object System.Diagnostics.ProcessStartInfo
    $inicio.FileName = Join-Path $env:SystemRoot 'System32\OpenSSH\ssh.exe'
    $inicio.Arguments = @(
        '-T', '-p', $Puerto, '-i', "`"$Clave`"",
        '-o', 'BatchMode=yes', '-o', 'IdentitiesOnly=yes', '-o', 'StrictHostKeyChecking=yes',
        '-o', "UserKnownHostsFile=`"$($HostsConocidos -replace '\\', '/')`"",
        '-o', 'ConnectTimeout=20', '-o', 'ServerAliveInterval=15', '-o', 'ServerAliveCountMax=4',
        "$Usuario@$Servidor"
    ) -join ' '
    $inicio.UseShellExecute = $false
    $inicio.CreateNoWindow = $true
    $inicio.RedirectStandardInput = $true
    $inicio.RedirectStandardOutput = $true
    $inicio.RedirectStandardError = $true

    $proceso = [System.Diagnostics.Process]::Start($inicio)
    $proceso.StandardInput.Close()
    $errores = $proceso.StandardError.ReadToEndAsync()
    $archivo = [System.IO.File]::Create($Ruta)
    try {
        $proceso.StandardOutput.BaseStream.CopyTo($archivo)
    } finally {
        $archivo.Dispose()
    }
    $proceso.WaitForExit()
    if ($proceso.ExitCode -ne 0) {
        throw "ssh ha terminado con el codigo $($proceso.ExitCode): $($errores.Result.Trim())"
    }
}

function Test-Copia([string]$Ruta) {
    $bytes = [System.IO.File]::ReadAllBytes($Ruta)
    if ($bytes.Length -lt 18 -or $bytes[0] -ne 0x1f -or $bytes[1] -ne 0x8b) {
        throw 'el archivo recibido no es una copia comprimida'
    }
    $esperado = [System.BitConverter]::ToUInt32($bytes, $bytes.Length - 4)
    $entrada = New-Object System.IO.MemoryStream(, $bytes)
    $gzip = New-Object System.IO.Compression.GZipStream($entrada, [System.IO.Compression.CompressionMode]::Decompress)
    $salida = New-Object System.IO.MemoryStream
    try {
        $gzip.CopyTo($salida)
        if (($salida.Length % 4294967296) -ne $esperado) {
            throw 'la copia esta incompleta'
        }
        if ([System.Text.Encoding]::ASCII.GetString($salida.GetBuffer(), 0, 5) -ne 'PGDMP') {
            throw 'el contenido no es un volcado de Postgres'
        }
    } finally {
        $gzip.Dispose()
        $salida.Dispose()
    }
}

New-Item -ItemType Directory -Force -Path $Destino | Out-Null
$temporal = Join-Path $Destino 'descarga.tmp'

try {
    Receive-Copia $temporal
    Test-Copia $temporal

    $copias = @(Get-ChildItem -LiteralPath $Destino -Filter 'checktrans-*.dump.gz' | Sort-Object Name -Descending)
    $huella = (Get-FileHash -LiteralPath $temporal).Hash
    if ($copias.Count -gt 0 -and (Get-FileHash -LiteralPath $copias[0].FullName).Hash -eq $huella) {
        Write-Registro "AVISO: el VPS no tiene ninguna copia posterior a $($copias[0].Name)"
        exit 2
    }

    $nombre = 'checktrans-{0:yyyy-MM-dd_HHmmss}.dump.gz' -f (Get-Date)
    Move-Item -LiteralPath $temporal -Destination (Join-Path $Destino $nombre)
    $copias | Select-Object -Skip ($Conservar - 1) | Remove-Item -Force
    Write-Registro "OK: $nombre ($([math]::Round((Get-Item -LiteralPath (Join-Path $Destino $nombre)).Length / 1KB)) KB)"
} catch {
    Write-Registro "ERROR: $($_.Exception.Message)"
    exit 1
} finally {
    if (Test-Path -LiteralPath $temporal) {
        Remove-Item -LiteralPath $temporal -Force
    }
}
