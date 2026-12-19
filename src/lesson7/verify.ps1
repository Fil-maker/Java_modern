# Запуск из PowerShell, в том числе с Maven из IntelliJ IDEA.
$ErrorActionPreference = 'Stop'
$previousJava = $env:JAVA_HOME
Push-Location $PSScriptRoot
try {
    $maven = (Get-Command mvn.cmd -ErrorAction SilentlyContinue).Source
    if (!$maven) {
        $maven = Get-ChildItem "$env:ProgramFiles/JetBrains/*/plugins/maven-plugin/lib/maven3/bin/mvn.cmd" |
            Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName
    }
    if (!$maven) { throw 'Maven not found. Add Maven to PATH or run verify in IntelliJ IDEA.' }
    if (!$env:JAVA_HOME) {
        $jdk = Get-ChildItem "$HOME/.jdks/*/bin/javac.exe" -ErrorAction SilentlyContinue |
            Where-Object { (& $_.FullName -version) -match '^javac (2[1-9]|[3-9][0-9])' } |
            Select-Object -First 1
        if ($jdk) { $env:JAVA_HOME = $jdk.Directory.Parent.FullName }
    }
    & $maven verify @args
    exit $LASTEXITCODE
} finally {
    $env:JAVA_HOME = $previousJava
    Pop-Location
}
