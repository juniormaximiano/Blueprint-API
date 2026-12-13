param(
    [uri]$BaseUrl = 'http://localhost:8080'
)

$ErrorActionPreference = 'Stop'
if (!$BaseUrl.IsAbsoluteUri -or $BaseUrl.Scheme -notin 'http', 'https') {
    throw 'Use an absolute HTTP or HTTPS base URL for the Blueprint API.'
}

$processes = $BaseUrl.AbsoluteUri.TrimEnd('/') + '/api/v1/processes'
$response = Invoke-WebRequest -Method Post -Uri $processes -TimeoutSec 30 -UseBasicParsing `
    -ContentType 'application/json' `
    -Body '{"title":"OpenAI smoke check","description":"A equipe preenche uma planilha manual e espera a aprovacao do gestor.","type":"compras"}'
$created = [Text.Encoding]::UTF8.GetString($response.RawContentStream.ToArray()) | ConvertFrom-Json

if ($response.StatusCode -ne 201 -or !$created.id -or $created.analysisSource -ne 'LLM') {
    throw "Expected a new LLM analysis. Check the backend configuration and logs. Source received: $($created.analysisSource)"
}

$response = Invoke-WebRequest -Uri "$processes/$($created.id)" -TimeoutSec 15 -UseBasicParsing
$saved = [Text.Encoding]::UTF8.GetString($response.RawContentStream.ToArray()) | ConvertFrom-Json
if ($response.StatusCode -ne 200 -or $saved.id -ne $created.id -or $saved.analysisSource -ne 'LLM' -or
    ($saved | ConvertTo-Json -Depth 5 -Compress) -cne ($created | ConvertTo-Json -Depth 5 -Compress)) {
    throw "The stored result for $($created.id) differs from the LLM analysis."
}

Write-Output "OpenAI analysis created and retrieved successfully: $($created.id)"
