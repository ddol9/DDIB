param(
    [string]$Script = "full-seat-stress-test.js",
    [int]$MaxVUs = 200
)

$k6Dir = Split-Path -Parent $MyInvocation.MyCommand.Path

function Clear-Redis {
    Write-Host "`n[Redis] 좌석 데이터 초기화 중..." -ForegroundColor Yellow
    $keys = wsl redis-cli KEYS "performance:1:option:1:occupied:seats"
    if ($keys) {
        $keys | ForEach-Object {
            wsl redis-cli DEL $_.Trim() | Out-Null
        }
    }
    $keys = wsl redis-cli KEYS "performance:1:option:1:*:occupied:seats"
    if ($keys) {
        $keys | ForEach-Object {
            wsl redis-cli DEL $_.Trim() | Out-Null
        }
    }
    $keys = wsl redis-cli KEYS "performance:1:option:1:sold:seats"
    if ($keys) {
        $keys | ForEach-Object {
            wsl redis-cli DEL $_.Trim() | Out-Null
        }
    }
    $keys = wsl redis-cli KEYS "performance:1:option:1:*:sold:seats"
    if ($keys) {
        $keys | ForEach-Object {
            wsl redis-cli DEL $_.Trim() | Out-Null
        }
    }
    # seat:lock 키 전부 삭제
    $keys = wsl redis-cli KEYS "performance:1:option:1:seat:lock:*"
    if ($keys) {
        $keys | ForEach-Object {
            wsl redis-cli DEL $_.Trim() | Out-Null
        }
    }
    $keys = wsl redis-cli KEYS "performance:1:option:1:*:seat:lock:*"
    if ($keys) {
        $keys | ForEach-Object {
            wsl redis-cli DEL $_.Trim() | Out-Null
        }
    }
    # user 관련 키 삭제
    $userKeys = wsl redis-cli KEYS "user:*:performance:1:option:1:*"
    if ($userKeys) {
        $userKeys | ForEach-Object {
            wsl redis-cli DEL $_.Trim() | Out-Null
        }
    }
    $userKeys = wsl redis-cli KEYS "user:*:performance:1:option:1:*:*"
    if ($userKeys) {
        $userKeys | ForEach-Object {
            wsl redis-cli DEL $_.Trim() | Out-Null
        }
    }
    # 대기열 ZSET 삭제
    wsl redis-cli DEL "queue:waiting:performance:1:option:1" | Out-Null
    # goingToPayment 플래그 삭제
    $paymentKeys = wsl redis-cli KEYS "user:*:goingToPayment"
    if ($paymentKeys) {
        $paymentKeys | ForEach-Object {
            wsl redis-cli DEL $_.Trim() | Out-Null
        }
    }
    $paymentKeys = wsl redis-cli KEYS "user:*:performance:1:option:1:*:goingToPayment"
    if ($paymentKeys) {
        $paymentKeys | ForEach-Object {
            wsl redis-cli DEL $_.Trim() | Out-Null
        }
    }
    Write-Host "[Redis] 초기화 완료" -ForegroundColor Green
}

# 테스트 전 초기화
Clear-Redis

# k6 실행
Write-Host "`n[k6] $Script 실행 (MAX_VUS=$MaxVUs)" -ForegroundColor Cyan
k6 run -e MAX_VUS=$MaxVUs "$k6Dir\$Script"

# 테스트 후 초기화
Clear-Redis

Write-Host "`n[완료] 테스트 종료 및 Redis 정리 완료" -ForegroundColor Green
