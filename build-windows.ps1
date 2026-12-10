$ErrorActionPreference = "Stop"

$versao = "1.0.0"
$nome = "SPED Compare"

foreach ($ferramenta in @("java", "jpackage")) {
    if (-not (Get-Command $ferramenta -ErrorAction SilentlyContinue)) {
        throw "$ferramenta nao encontrado no PATH. Instale o JDK 25 e reabra o terminal."
    }
}
if (-not (Get-Command "candle" -ErrorAction SilentlyContinue) -and -not (Get-Command "wix" -ErrorAction SilentlyContinue)) {
    throw "WiX Toolset nao encontrado no PATH. Necessario para gerar o .exe."
}

.\mvnw.cmd clean package
if ($LASTEXITCODE -ne 0) { throw "Build Maven falhou." }

$argumentos = @(
    "--type", "exe",
    "--name", $nome,
    "--app-version", $versao,
    "--vendor", "Nicolabs",
    "--description", "Conferencia do SPED Fiscal com os relatorios de entradas e saidas",
    "--input", "target\libs",
    "--main-jar", "sped-compare.jar",
    "--main-class", "sped.compare.app.Launcher",
    "--java-options", "--enable-native-access=ALL-UNNAMED",
    "--java-options", "-Xmx1g",
    "--win-menu",
    "--win-shortcut",
    "--win-dir-chooser",
    "--win-per-user-install",
    "--dest", "target\installer"
)
if (Test-Path "src\main\resources\icon.ico") {
    $argumentos += @("--icon", "src\main\resources\icon.ico")
}

jpackage @argumentos
if ($LASTEXITCODE -ne 0) { throw "jpackage falhou." }

Write-Host "Instalador gerado em target\installer"
