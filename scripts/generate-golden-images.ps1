# Genereaza imaginile de referinta (golden images) pentru testul GL.
# Ruleaza testul RenderContentTest cu -DupdateGolden=true, pentru toate
# cele 3 marimi fixe: 16:9 (512x288), 4:3 (512x384), patrat (256x256).
# Imaginile ajung in src/test/resources/renderEngine/:
#   golden-triangle-16x9.png, golden-triangle-4x3.png, golden-triangle-1x1.png
# Verifica-le cu ochii, apoi da-le commit - abia dupa aia testul GL compara in CI.
# Folosire (din radacina proiectului, PowerShell):
#   .\scripts\generate-golden-images.ps1

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot\..

if (Test-Path .\gradlew.bat) {
    .\gradlew.bat test --tests "*RenderContentTest*" -DupdateGolden=true
} else {
    gradle test --tests "*RenderContentTest*" -DupdateGolden=true
}

Write-Host ""
Write-Host "Gata. Imagini generate in src\test\resources\renderEngine\:"
Get-ChildItem src\test\resources\renderEngine\golden-triangle-*.png | ForEach-Object { Write-Host "  $($_.FullName)" }
Write-Host "Verifica-le, apoi: git add src\test\resources\renderEngine\golden-triangle-*.png ; git commit -m 'Add golden images for GL test' ; git push"
