param(
    [switch]$IncludeAuth,
    [int]$SearchPort = 8088
)

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$logDir = Join-Path $root "logs"
$pidFile = Join-Path $logDir "local-services.pids"

New-Item -ItemType Directory -Force -Path $logDir | Out-Null
if (Test-Path $pidFile) {
    Remove-Item $pidFile
}

function Test-PortOpen {
    param([int]$Port)
    $connection = Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue
    return $null -ne $connection
}

function Start-JavaService {
    param(
        [string]$Name,
        [string]$Jar,
        [int]$Port,
        [hashtable]$Environment
    )

    if ($Port -gt 0) {
        $connection = Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($null -ne $connection) {
            "$Name=$($connection.OwningProcess)" | Add-Content -Path $pidFile
            Write-Host "$Name already listening on port $Port with PID $($connection.OwningProcess)"
            return
        }
    }

    if (-not (Test-Path $Jar)) {
        throw "Jar not found for ${Name}: $Jar. Run the Maven build first."
    }

    $oldValues = @{}
    foreach ($key in $Environment.Keys) {
        $oldValues[$key] = [Environment]::GetEnvironmentVariable($key, "Process")
        [Environment]::SetEnvironmentVariable($key, [string]$Environment[$key], "Process")
    }

    $stdout = Join-Path $logDir "$Name.out.log"
    $stderr = Join-Path $logDir "$Name.err.log"
    $javaExe = "java"
    if ($env:JAVA_HOME) {
        $candidateJava = Join-Path $env:JAVA_HOME "bin\java.exe"
        if (Test-Path $candidateJava) {
            $javaExe = $candidateJava
        }
    }

    $process = Start-Process -FilePath $javaExe `
        -ArgumentList @("-jar", $Jar) `
        -WorkingDirectory $root `
        -RedirectStandardOutput $stdout `
        -RedirectStandardError $stderr `
        -WindowStyle Hidden `
        -PassThru

    foreach ($key in $Environment.Keys) {
        [Environment]::SetEnvironmentVariable($key, $oldValues[$key], "Process")
    }

    "$Name=$($process.Id)" | Add-Content -Path $pidFile
    Write-Host "$Name started with PID $($process.Id)"
}

$commonEnv = @{
    "JAVA_TOOL_OPTIONS" = "-Dfile.encoding=UTF-8"
    "JWT_SECRET_KEY" = "swa-proj1-jwt-secret"
    "ZIPKIN_ENABLED" = "false"
    "KAFKA_BOOTSTRAP_SERVERS" = "localhost:9092"
    "KAFKA_APPLICATION_RESPONSE_TOPIC" = "application-response-events"
    "SPRING_BOOT_ADMIN_CLIENT_URL" = "http://localhost:9090"
    "EUREKA_ENABLED" = "true"
    "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE" = "http://localhost:8761/eureka/"
}

Start-JavaService "eureka-server" (Join-Path $root "eureka-server\target\eureka-server-0.0.1-SNAPSHOT.jar") 8761 @{
    "JAVA_TOOL_OPTIONS" = "-Dfile.encoding=UTF-8"
    "SERVER_PORT" = "8761"
    "SPRING_BOOT_ADMIN_CLIENT_URL" = "http://localhost:9090"
}

Start-JavaService "admin-server" (Join-Path $root "admin-server\target\admin-server-0.0.1-SNAPSHOT.jar") 9090 @{
    "JAVA_TOOL_OPTIONS" = "-Dfile.encoding=UTF-8"
    "SERVER_PORT" = "9090"
    "ZIPKIN_ENABLED" = "false"
    "EUREKA_ENABLED" = "true"
    "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE" = "http://localhost:8761/eureka/"
}

if ($IncludeAuth) {
    if (-not (Test-PortOpen -Port 3306)) {
        Write-Warning "Auth service requested, but MySQL is not listening on 3306. It will likely fail until MySQL is started."
    }
    Start-JavaService "auth-service" (Join-Path $root "auth-service\target\auth-service-0.0.1-SNAPSHOT.jar") 8070 ($commonEnv + @{
        "MYSQL_URL" = "localhost"
        "MYSQL_PORT" = "3306"
        "MYSQL_DB_NAME" = "auth-db"
        "MYSQL_USERNAME" = "root"
        "MYSQL_PASSWORD" = "root"
    })
}

Start-JavaService "candidate-service" (Join-Path $root "candidate-service\target\candidate-service-0.0.1-SNAPSHOT.jar") 8082 ($commonEnv + @{
    "MONGO_URI" = "mongodb://localhost:27017/candidate-db"
})

Start-JavaService "job-service" (Join-Path $root "job-service\target\job-service-0.0.1-SNAPSHOT.jar") 8083 ($commonEnv + @{
    "MONGO_URI" = "mongodb://localhost:27017/job-db"
})

Start-JavaService "recruiter-service" (Join-Path $root "recruiter-service\target\recruiter-service-0.0.1-SNAPSHOT.jar") 8084 ($commonEnv + @{
    "MONGO_URI" = "mongodb://localhost:27017/recruiter-db"
})

Start-JavaService "application-service" (Join-Path $root "application-service\target\application-service-0.0.1-SNAPSHOT.jar") 8085 ($commonEnv + @{
    "MONGO_URI" = "mongodb://localhost:27017/application-db"
})

Start-JavaService "search-service-elastic" (Join-Path $root "search-service-elastic\target\search-service-elastic-0.0.1-SNAPSHOT.jar") $SearchPort ($commonEnv + @{
    "SERVER_PORT" = $SearchPort
    "KAFKA_ENABLE_LISTENERS" = "false"
    "REDIS_HOST" = "localhost"
    "REDIS_PORT" = "6379"
    "REDIS_PASSWORD" = ""
    "ELASTIC_HOST" = "localhost"
    "ELASTIC_PORT" = "9200"
})

Start-JavaService "notification-service" (Join-Path $root "notification-service\target\notification-service-0.0.1-SNAPSHOT.jar") 8087 ($commonEnv + @{
    "KAFKA_ENABLE_LISTENERS" = "false"
    "MAIL_USERNAME" = ""
    "MAIL_PASSWORD" = ""
    "MANAGEMENT_HEALTH_MAIL_ENABLED" = "false"
})

Write-Host "PID file: $pidFile"
Write-Host "Logs: $logDir"
