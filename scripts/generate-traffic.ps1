param(
  [string]$BaseUrl = "http://127.0.0.1:8088",
  [int]$DurationSeconds = 90,
  [double]$IntervalSeconds = 1.0,
  [int]$DelayMs = 0
)

$end = (Get-Date).AddSeconds($DurationSeconds)
$count = 0
Write-Host "Generating traffic against $BaseUrl for ${DurationSeconds}s (delayMs=$DelayMs)..."

while ((Get-Date) -lt $end) {
  $count++
  try {
    $menuUrl = if ($DelayMs -gt 0) { "$BaseUrl/api/menu?delayMs=$DelayMs" } else { "$BaseUrl/api/menu" }
    $menu = Invoke-RestMethod -Uri $menuUrl -Method Get -TimeoutSec 10
    if ($count % 4 -eq 0 -and $menu.Count -gt 0) {
      $item = $menu[0]
      $body = @{ items = @($item) } | ConvertTo-Json -Depth 3
      $order = Invoke-RestMethod -Uri "$BaseUrl/api/orders" -Method Post -ContentType "application/json" -Body $body -TimeoutSec 10
      Write-Host "[$count] GET /api/menu + POST /api/orders -> $($order.orderId)"
    } else {
      Write-Host "[$count] GET $menuUrl -> $($menu.Count) items"
    }
  } catch {
    Write-Warning "[$count] Request error: $_"
  }
  Start-Sleep -Milliseconds ([int]($IntervalSeconds * 1000))
}
Write-Host "Completed $count iterations."
