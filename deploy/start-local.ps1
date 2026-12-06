$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $secretDirectory = Join-Path (Get-Location) 'deploy/secrets/local'
    New-Item -ItemType Directory -Force -Path $secretDirectory | Out-Null
    $random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        foreach ($name in 'postgres_password', 'db_app_password', 'db_migration_password', 'redis_password') {
            $path = Join-Path $secretDirectory $name
            if (-not (Test-Path -LiteralPath $path)) {
                $bytes = New-Object byte[] 32
                $random.GetBytes($bytes)
                $secret = [BitConverter]::ToString($bytes).Replace('-', '').ToLowerInvariant()
                [IO.File]::WriteAllText($path, $secret)
            }
        }
    } finally {
        $random.Dispose()
    }

    docker compose --env-file deploy/local.env -f compose.yaml -f compose.local.yaml up -d --build --wait --wait-timeout 180
    if ($LASTEXITCODE -ne 0) {
        throw "Docker Compose failed with exit code $LASTEXITCODE."
    }
} finally {
    Pop-Location
}
