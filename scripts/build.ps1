param([string[]]$GradleArgs = @('build', '--console=plain'))
$ErrorActionPreference = 'Stop'
$taskJava = (Get-Command java -ErrorAction Stop).Source
if ((& $taskJava --version | Out-String) -notmatch '(?m)^(openjdk|java) 25\.') {
    throw 'Install Java 25 and put its bin directory on PATH.'
}
Push-Location (Split-Path $PSScriptRoot -Parent)
$taskPreviousJavaHome = $env:JAVA_HOME
try {
    $env:JAVA_HOME = Split-Path (Split-Path $taskJava -Parent) -Parent
    & $taskJava '--enable-native-access=ALL-UNNAMED' '-classpath' 'gradle/wrapper/gradle-wrapper.jar' 'org.gradle.wrapper.GradleWrapperMain' @GradleArgs
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed with exit code $LASTEXITCODE" }
} finally {
    $env:JAVA_HOME = $taskPreviousJavaHome
    Pop-Location
}
