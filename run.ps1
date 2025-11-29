# run.ps1 — Windows PowerShell helper to compile and run the project
# Usage: Open PowerShell in project root and run: .\run.ps1

# Ensure Java (javac/java) is on PATH
$ErrorActionPreference = 'Stop'

$OutDir = "out"
if (-Not (Test-Path $OutDir)) {
    Write-Host "Creating output directory '$OutDir'..."
    New-Item -ItemType Directory -Path $OutDir | Out-Null
}

Write-Host "Collecting .java files under 'src'..."
$files = Get-ChildItem -Path src -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
if ($files.Count -eq 0) {
    Write-Error "No Java source files found under 'src'."
    exit 1
}

Write-Host "Compiling $($files.Count) java files..."
& javac -d $OutDir @files
if ($LASTEXITCODE -ne 0) {
    Write-Error "javac failed with exit code $LASTEXITCODE"
    exit $LASTEXITCODE
}

Write-Host "Running application..."
# On Windows the classpath separator is ';' not ':'
& java -cp "$OutDir;res" main.Main
