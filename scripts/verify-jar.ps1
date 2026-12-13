param(
    [string]$Jar = (Join-Path $PSScriptRoot '../target/blueprint-api-0.0.1-SNAPSHOT.jar')
)

$ErrorActionPreference = 'Stop'
$jarPath = (Resolve-Path -LiteralPath $Jar).Path
$tempRoot = (Get-Item -LiteralPath ([System.IO.Path]::GetTempPath())).FullName
$runDir = Join-Path $tempRoot ("blueprint-jar-" + [guid]::NewGuid().ToString('N'))
$log = Join-Path $runDir 'application.log'
$errorLog = Join-Path $runDir 'application-error.log'
$process = $null

New-Item -ItemType Directory -Path $runDir | Out-Null
try {
    $start = @{
        FilePath = (Get-Command java).Source
        ArgumentList = @('-jar', ('"' + $jarPath + '"'), '--server.address=127.0.0.1',
            '--server.port=0', '--BLUEPRINT_LLM_API_KEY=', '--blueprint.storage.url=jdbc:h2:file:./data/blueprint')
        WorkingDirectory = $runDir
        RedirectStandardOutput = $log
        RedirectStandardError = $errorLog
        PassThru = $true
    }
    if ($env:OS -eq 'Windows_NT') {
        $start.WindowStyle = 'Hidden'
    }
    $process = Start-Process @start
    $deadline = [DateTime]::UtcNow.AddSeconds(45)
    $port = ''
    while (!$process.HasExited -and [DateTime]::UtcNow -lt $deadline) {
        $match = Select-String -LiteralPath $log -Pattern 'Tomcat started on port (\d+)' | Select-Object -First 1
        if ($match) {
            $port = $match.Matches[0].Groups[1].Value
            break
        }
        Start-Sleep -Milliseconds 250
    }
    if (!$port) {
        throw 'The executable JAR did not start.'
    }

    $baseUrl = "http://127.0.0.1:$port"
    $swagger = Invoke-WebRequest -Uri "$baseUrl/swagger-ui/index.html" -UseBasicParsing -TimeoutSec 10
    $openApi = Invoke-RestMethod -Uri "$baseUrl/v3/api-docs" -TimeoutSec 10
    $created = Invoke-RestMethod -Method Post -Uri "$baseUrl/api/v1/processes" -TimeoutSec 10 `
        -ContentType 'application/json' `
        -Body '{"title":"JAR verification","description":"A equipe preenche uma planilha manual.","type":"compras"}'
    $saved = Invoke-RestMethod -Uri "$baseUrl/api/v1/processes/$($created.id)" -TimeoutSec 10

    if ($swagger.StatusCode -ne 200 -or !$openApi.paths.'/api/v1/processes'.post) {
        throw 'Swagger UI or OpenAPI documentation is unavailable.'
    }
    if (!$created.id -or $saved.id -ne $created.id -or $saved.analysisSource -ne 'LOCAL' -or
        !(Test-Path -LiteralPath (Join-Path $runDir 'data/blueprint.mv.db') -PathType Leaf)) {
        throw 'The executable JAR did not persist the local analysis in H2.'
    }
    Write-Output 'Executable JAR verified with H2 and Swagger.'
} catch {
    Get-Content -LiteralPath $log, $errorLog -Tail 30 -ErrorAction SilentlyContinue
    throw
} finally {
    if ($process -and !$process.HasExited) {
        Stop-Process -Id $process.Id
        $process.WaitForExit()
    }
    $directory = Get-Item -LiteralPath $runDir
    if ($directory.Parent.FullName -eq $tempRoot -and
        $directory.Name -match '^blueprint-jar-[0-9a-f]{32}$') {
        Remove-Item -LiteralPath $directory.FullName -Recurse -Force
    }
}
