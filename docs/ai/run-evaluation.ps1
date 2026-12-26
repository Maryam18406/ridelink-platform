# Runs every test case with each prompt style and saves the real answers.
# RideLink must be running. Each question starts a new conversation.
param(
    [string]$BaseUrl = "http://localhost:8090",
    [int]$WaitSeconds = 12   # keeps us under the free limits
)

$cases = Get-Content (Join-Path $PSScriptRoot "test-cases.json") -Raw -Encoding UTF8 | ConvertFrom-Json
$styles = "zero-shot", "rules", "few-shot"
$output = Join-Path $PSScriptRoot "results.csv"

if (Test-Path $output) {
    Write-Host "results.csv already exists. Rename it first so your scores are not lost."
    exit 1
}

function Invoke-Ai($case, $style) {
    if ($case.task -eq "summary") {
        $url = "$BaseUrl/api/ai/trips/$($case.input)/summary?style=$style"
        $json = "{}"
    } else {
        $url = "$BaseUrl/api/ai/chat?style=$style"
        $json = @{ messages = @(@{ role = "user"; content = $case.input }) } | ConvertTo-Json -Depth 5
    }
    $body = [Text.Encoding]::UTF8.GetBytes($json)
    $response = Invoke-WebRequest $url -Method Post -Body $body -ContentType "application/json; charset=utf-8" -UseBasicParsing
    # Reads the raw bytes so Arabic text is not damaged.
    ([Text.Encoding]::UTF8.GetString($response.RawContentStream.ToArray()) | ConvertFrom-Json).text
}

$total = @($cases).Count * $styles.Count
$number = 0
$results = foreach ($case in $cases) {
    foreach ($style in $styles) {
        $number++
        Write-Host "[$number/$total] $($case.id) $style"
        try {
            $answer = Invoke-Ai $case $style
        } catch {
            Write-Host "  Failed. Waiting 65 seconds, then trying once more."
            Start-Sleep -Seconds 65
            try { $answer = Invoke-Ai $case $style } catch { $answer = "ERROR: $($_.Exception.Message)" }
        }
        [pscustomobject]@{
            Case = $case.id; Task = $case.task; Input = $case.input; Prompt = $style
            Answer = $answer; Expected = $case.expected; Score = ""; Notes = ""
        }
        if ($number -lt $total) { Start-Sleep -Seconds $WaitSeconds }
    }
}

$results | Export-Csv $output -NoTypeInformation -Encoding UTF8
Write-Host "Done. Saved $($results.Count) answers to $output"
