# Script kiểm tra google-services.json
Write-Host "Checking google-services.json..." -ForegroundColor Green
Write-Host ""

$filePath = "app\google-services.json"

if (Test-Path $filePath) {
    $content = Get-Content $filePath -Raw | ConvertFrom-Json
    
    Write-Host "Project ID: $($content.project_info.project_id)" -ForegroundColor Cyan
    Write-Host "Package Name: $($content.client[0].client_info.android_client_info.package_name)" -ForegroundColor Cyan
    Write-Host ""
    
    $oauthClients = $content.client[0].oauth_client
    
    if ($oauthClients.Count -eq 0) {
        Write-Host "❌ oauth_client is EMPTY!" -ForegroundColor Red
        Write-Host ""
        Write-Host "Possible solutions:" -ForegroundColor Yellow
        Write-Host "1. Make sure Email/Password is ENABLED in Firebase Console" -ForegroundColor White
        Write-Host "2. Wait 5-10 minutes after enabling" -ForegroundColor White
        Write-Host "3. Try deleting and recreating the app in Firebase" -ForegroundColor White
        Write-Host "4. Check if SHA-1 matches the one in Firebase Console" -ForegroundColor White
    } else {
        Write-Host "✅ oauth_client has $($oauthClients.Count) entry/entries" -ForegroundColor Green
        foreach ($client in $oauthClients) {
            Write-Host "  - Client Type: $($client.client_type)" -ForegroundColor Cyan
            if ($client.android_info) {
                Write-Host "    Package: $($client.android_info.package_name)" -ForegroundColor Cyan
                Write-Host "    Certificate Hash: $($client.android_info.certificate_hash)" -ForegroundColor Cyan
            }
        }
    }
    
    Write-Host ""
    Write-Host "Full oauth_client content:" -ForegroundColor Yellow
    $oauthClients | ConvertTo-Json -Depth 10
} else {
    Write-Host "❌ File not found: $filePath" -ForegroundColor Red
}














