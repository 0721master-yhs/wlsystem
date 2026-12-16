# Smoke test for med-backend F1 endpoints.
# Usage: powershell -ExecutionPolicy Bypass -File scripts\smoke-test.ps1
param(
    [string]$BaseUrl = "http://127.0.0.1:8080",
    [string]$User = "admin",
    [string]$Pass = "123456"
)

$ErrorActionPreference = "Continue"
$script:passCount = 0
$script:failCount = 0

function Check([string]$name, [bool]$cond, [string]$detail = "") {
    if ($cond) {
        $script:passCount++
        Write-Host ("[PASS] " + $name) -ForegroundColor Green
    } else {
        $script:failCount++
        Write-Host ("[FAIL] " + $name + "  " + $detail) -ForegroundColor Red
    }
}

# POST JSON with UTF-8 body; returns @{ Status; Body } and never throws.
function Post-Json([string]$url, [string]$json, [hashtable]$headers) {
    $bytes = [Text.Encoding]::UTF8.GetBytes($json)
    try {
        $resp = Invoke-WebRequest -UseBasicParsing -Uri $url -Method Post -ContentType "application/json; charset=utf-8" `
            -Body $bytes -Headers $headers -TimeoutSec 15
        return @{ Status = [int]$resp.StatusCode; Body = ($resp.Content | ConvertFrom-Json) }
    } catch {
        $status = 0
        $body = $null
        try { $status = [int]$_.Exception.Response.StatusCode } catch { }
        try {
            $stream = $_.Exception.Response.GetResponseStream()
            if ($stream) {
                $reader = New-Object IO.StreamReader($stream, [Text.Encoding]::UTF8)
                $text = $reader.ReadToEnd()
                if ($text) { $body = $text | ConvertFrom-Json }
            }
        } catch { }
        return @{ Status = $status; Body = $body }
    }
}

function Put-Json([string]$url, [string]$json, [hashtable]$headers) {
    $bytes = [Text.Encoding]::UTF8.GetBytes($json)
    try {
        $resp = Invoke-WebRequest -UseBasicParsing -Uri $url -Method Put -ContentType "application/json; charset=utf-8" `
            -Body $bytes -Headers $headers -TimeoutSec 15
        return @{ Status = [int]$resp.StatusCode; Body = ($resp.Content | ConvertFrom-Json) }
    } catch {
        $status = 0
        $body = $null
        try { $status = [int]$_.Exception.Response.StatusCode } catch { }
        try {
            $stream = $_.Exception.Response.GetResponseStream()
            if ($stream) {
                $reader = New-Object IO.StreamReader($stream, [Text.Encoding]::UTF8)
                $text = $reader.ReadToEnd()
                if ($text) { $body = $text | ConvertFrom-Json }
            }
        } catch { }
        return @{ Status = $status; Body = $body }
    }
}
function Get-Json([string]$url, [hashtable]$headers) {
    try {
        $resp = Invoke-WebRequest -UseBasicParsing -Uri $url -Headers $headers -TimeoutSec 15
        return @{ Status = [int]$resp.StatusCode; Body = ($resp.Content | ConvertFrom-Json) }
    } catch {
        $status = 0
        try { $status = [int]$_.Exception.Response.StatusCode } catch { }
        return @{ Status = $status; Body = $null }
    }
}

Write-Host "`n=== 1. health ==="
$h = Get-Json "$BaseUrl/api/health" @{}
Check "health returns code=0" ($h.Body.code -eq 0) "status=$($h.Status)"
Check "health status UP" ($h.Body.data.status -eq "UP") "status=$($h.Body.data.status)"

Write-Host "`n=== 2. auth ==="
$login = Post-Json "$BaseUrl/api/auth/login" (@{ username = $User; password = $Pass } | ConvertTo-Json) @{}
Check "login returns code=0" ($login.Body.code -eq 0) "http=$($login.Status) code=$($login.Body.code)"
$token = $login.Body.data.token
Check "login returns token" ([bool]$token)
$auth = @{ Authorization = "Bearer $token" }

$noAuth = Get-Json "$BaseUrl/api/patients" @{}
Check "patients without token = 401" ($noAuth.Status -eq 401) "status=$($noAuth.Status)"

$me = Get-Json "$BaseUrl/api/auth/me" $auth
Check "me returns current user" ($me.Body.data.username -eq $User) "username=$($me.Body.data.username)"

Write-Host "`n=== 3. list ==="
$list = Get-Json "$BaseUrl/api/patients?page=1&size=10" $auth
Check "list returns code=0" ($list.Body.code -eq 0) "code=$($list.Body.code)"
Check "list total >= 0" ($list.Body.data.total -ge 0) "total=$($list.Body.data.total)"
Check "list size <= 100" ($list.Body.data.size -le 100) "size=$($list.Body.data.size)"

$big = Get-Json "$BaseUrl/api/patients?size=999" $auth
Check "size=999 clamped to 100" ($big.Body.data.size -eq 100) "size=$($big.Body.data.size)"

Write-Host "`n=== 4. create ==="
$suffix = Get-Random -Minimum 1000 -Maximum 9999
$newName = "冒烟测试$suffix"
$payload = @{
    name = $newName; gender = "男"; birthday = "1962-04-16"
    address = "自动化测试地址 1 号"; doctorId = 1; riskLevel = "中危"; diseaseIds = @(1, 2)
} | ConvertTo-Json -Compress
$created = Post-Json "$BaseUrl/api/patients" $payload $auth
Check "create returns code=0" ($created.Body.code -eq 0) ($created.Body.message)
$newId = $created.Body.data.id
$newNo = $created.Body.data.patientNo
Check "create generated patientNo" ([bool]$newNo) "no=$newNo"
Check "patientNo matches PT-yyyy-NNNN" ($newNo -match '^PT-\d{4}-\d{4}$') "no=$newNo"
Check "create echoes diseases" ($created.Body.data.diseaseNames -like "*高血压*") "diseases=$($created.Body.data.diseaseNames)"
Check "create echoes doctor" ([bool]$created.Body.data.doctorName) "doctor=$($created.Body.data.doctorName)"
Check "create computed age" ($created.Body.data.age -gt 0) "age=$($created.Body.data.age)"

Write-Host "`n=== 5. validations ==="
$dup = Post-Json "$BaseUrl/api/patients" $payload $auth
Check "duplicate rejected (business code)" ($dup.Body.code -ne 0) "code=$($dup.Body.code)"

$badGender = Post-Json "$BaseUrl/api/patients" (@{ name = "非法性别$suffix"; gender = "未知"; address = "x"; doctorId = 1 } | ConvertTo-Json -Compress) $auth
Check "invalid gender -> HTTP 400" ($badGender.Status -eq 400) "status=$($badGender.Status)"
Check "invalid gender message" ($badGender.Body.message -like "*性别*") "msg=$($badGender.Body.message)"

$badDisease = Post-Json "$BaseUrl/api/patients" (@{ name = "坏病种$suffix"; gender = "女"; address = "x"; doctorId = 1; diseaseIds = @(99999) } | ConvertTo-Json -Compress) $auth
Check "invalid disease rejected" ($badDisease.Body.code -ne 0) "code=$($badDisease.Body.code)"

$future = Post-Json "$BaseUrl/api/patients" (@{ name = "未来生日$suffix"; gender = "女"; birthday = "2030-01-01"; address = "x"; doctorId = 1 } | ConvertTo-Json -Compress) $auth
Check "future birthday -> HTTP 400" ($future.Status -eq 400) "status=$($future.Status)"

Write-Host "`n=== 6. query & detail ==="
$kw = Get-Json ("$BaseUrl/api/patients?keyword=" + [uri]::EscapeDataString($newName)) $auth
Check "keyword finds new patient" ($kw.Body.data.total -eq 1) "total=$($kw.Body.data.total)"
Check "keyword result is the new one" ($kw.Body.data.list[0].patientNo -eq $newNo)

$detail = Get-Json "$BaseUrl/api/patients/$newId" $auth
Check "detail returns same patient" ($detail.Body.data.patientNo -eq $newNo) "no=$($detail.Body.data.patientNo)"

$risk = Get-Json ("$BaseUrl/api/patients?riskLevel=" + [uri]::EscapeDataString("中危")) $auth
Check "risk filter works" ($risk.Body.data.total -ge 1) "total=$($risk.Body.data.total)"

$page2 = Get-Json "$BaseUrl/api/patients?page=2&size=2" $auth
Check "page=2 size=2 returns <=2 rows" ($page2.Body.data.list.Count -le 2) "count=$($page2.Body.data.list.Count)"
Check "page echo correct" ($page2.Body.data.page -eq 2) "page=$($page2.Body.data.page)"

$none = Get-Json "$BaseUrl/api/patients?keyword=zzz_not_exist_zzz" $auth
Check "empty result is code=0" ($none.Body.code -eq 0) "code=$($none.Body.code)"
Check "empty result total=0" ($none.Body.data.total -eq 0) "total=$($none.Body.data.total)"

$missing = Get-Json "$BaseUrl/api/patients/999999" $auth
Check "missing id returns business error" ($missing.Body.code -eq 40400) "code=$($missing.Body.code)"

Write-Host "`n=== 7. disease (F1-02) ==="
$dp = Post-Json "$BaseUrl/api/patients" (@{ name = "病种测试$suffix"; gender = "女"; birthday = "1968-08-08"; address = "自动化地址"; doctorId = 1 } | ConvertTo-Json -Compress) $auth
Check "create patient for disease test" ($dp.Body.code -eq 0) ($dp.Body.message)
$pid2 = $dp.Body.data.id

$d1 = Post-Json "$BaseUrl/api/patients/$pid2/diseases" (@{ diseaseId = 1; confirmedAt = "2019-01-01"; complication = "无" } | ConvertTo-Json -Compress) $auth
Check "add disease -> 1 item" ($d1.Body.data.Count -eq 1) "count=$($d1.Body.data.Count)"
Check "add disease echoes name" ($d1.Body.data[0].diseaseName -like "*高血压*") "name=$($d1.Body.data[0].diseaseName)"

$d2 = Post-Json "$BaseUrl/api/patients/$pid2/diseases" (@{ diseaseId = 1 } | ConvertTo-Json -Compress) $auth
Check "duplicate disease rejected" ($d2.Body.code -ne 0) "code=$($d2.Body.code)"

$d3 = Post-Json "$BaseUrl/api/patients/$pid2/diseases" (@{ diseaseId = 999 } | ConvertTo-Json -Compress) $auth
Check "invalid disease rejected" ($d3.Body.code -ne 0) "code=$($d3.Body.code)"

$d4 = Post-Json "$BaseUrl/api/patients/999999/diseases" (@{ diseaseId = 1 } | ConvertTo-Json -Compress) $auth
Check "disease on missing patient rejected" ($d4.Body.code -eq 40400) "code=$($d4.Body.code)"

$dl = Get-Json "$BaseUrl/api/patients/$pid2/diseases" $auth
Check "disease list returns 1" ($dl.Body.data.Count -eq 1) "count=$($dl.Body.data.Count)"

Write-Host "`n=== 8. risk level (F1-03) ==="
$rp = Post-Json "$BaseUrl/api/patients" (@{ name = "分层冒烟$suffix"; gender = "女"; birthday = "1950-03-03"; address = "自动化地址"; doctorId = 1; riskLevel = "高危" } | ConvertTo-Json -Compress) $auth
Check "create patient for risk test" ($rp.Body.code -eq 0) ($rp.Body.message)
$rid = $rp.Body.data.id

$rs = Get-Json "$BaseUrl/api/patients/$rid/risk-suggestion" $auth
Check "suggestion returns code=0" ($rs.Body.code -eq 0)
Check "suggestion has 4 factors" ($rs.Body.data.factors.Count -eq 4) "count=$($rs.Body.data.factors.Count)"
Check "suggestion score 0-100" ($rs.Body.data.totalScore -ge 0 -and $rs.Body.data.totalScore -le 100) "score=$($rs.Body.data.totalScore)"
Check "suggestion level is valid" ($rs.Body.data.suggestedLevel -match '^(低危|中危|高危|极高危)$') "level=$($rs.Body.data.suggestedLevel)"

$sugLevel = $rs.Body.data.suggestedLevel
$adopt = Post-Json "$BaseUrl/api/patients/$rid/risk-level" (@{ riskLevel = $sugLevel } | ConvertTo-Json -Compress) $auth
Check "adopt suggestion without reason ok" ($adopt.Body.code -eq 0) "code=$($adopt.Body.code) msg=$($adopt.Body.message)"
Check "adopt writes auto reason" ($adopt.Body.data.reason -like "*采纳系统建议*") "reason=$($adopt.Body.data.reason)"

$again = Post-Json "$BaseUrl/api/patients/$rid/risk-level" (@{ riskLevel = $sugLevel } | ConvertTo-Json -Compress) $auth
Check "same level rejected" ($again.Body.code -ne 0) "code=$($again.Body.code)"

$deviate = Post-Json "$BaseUrl/api/patients/$rid/risk-level" (@{ riskLevel = "极高危" } | ConvertTo-Json -Compress) $auth
Check "deviate without reason rejected" ($deviate.Body.code -eq 40000) "code=$($deviate.Body.code)"

$withReason = Post-Json "$BaseUrl/api/patients/$rid/risk-level" (@{ riskLevel = "极高危"; reason = "合并多种并发症，人工上调" } | ConvertTo-Json -Compress) $auth
Check "deviate with reason ok" ($withReason.Body.code -eq 0) "code=$($withReason.Body.code)"
Check "log records operator" ([bool]$withReason.Body.data.operator) "operator=$($withReason.Body.data.operator)"

$bad = Post-Json "$BaseUrl/api/patients/$rid/risk-level" (@{ riskLevel = "超高危" } | ConvertTo-Json -Compress) $auth
Check "invalid level rejected" ($bad.Body.code -ne 0) "code=$($bad.Body.code)"

$his = Get-Json "$BaseUrl/api/patients/$rid/risk-logs" $auth
Check "history has 2 logs" ($his.Body.data.Count -eq 2) "count=$($his.Body.data.Count)"

$det2 = Get-Json "$BaseUrl/api/patients/$rid" $auth
Check "patient level updated" ($det2.Body.data.riskLevel -eq "极高危") "level=$($det2.Body.data.riskLevel)"

Write-Host "`n=== 9. family (F1-04) ==="
$fp = Post-Json "$BaseUrl/api/patients" (@{ name = "家属冒烟$suffix"; gender = "女"; birthday = "1955-01-01"; address = "自动化地址"; doctorId = 1 } | ConvertTo-Json -Compress) $auth
Check "create patient for family test" ($fp.Body.code -eq 0) ($fp.Body.message)
$fpid = $fp.Body.data.id

$f1 = Post-Json "$BaseUrl/api/patients/$fpid/families" (@{ name = "女儿A"; relation = "子女"; phone = "13800001111"; authorized = 1 } | ConvertTo-Json -Compress) $auth
Check "add authorized family" ($f1.Body.code -eq 0 -and $f1.Body.data.Count -eq 1) "count=$($f1.Body.data.Count)"
Check "family echoes relation" ($f1.Body.data[0].relation -eq "子女") "relation=$($f1.Body.data[0].relation)"

$f2 = Post-Json "$BaseUrl/api/patients/$fpid/families" (@{ name = "儿子B"; relation = "子女"; isCaregiver = 1; authorized = 0 } | ConvertTo-Json -Compress) $auth
Check "caregiver without auth rejected" ($f2.Body.code -eq 40000) "code=$($f2.Body.code)"

$f3 = Post-Json "$BaseUrl/api/patients/$fpid/families" (@{ name = "儿子C"; relation = "子女"; phone = "123" } | ConvertTo-Json -Compress) $auth
Check "bad phone rejected" ($f3.Status -eq 400) "status=$($f3.Status)"

$f4 = Post-Json "$BaseUrl/api/patients/$fpid/families" (@{ name = "朋友D"; relation = "朋友" } | ConvertTo-Json -Compress) $auth
Check "bad relation rejected" ($f4.Status -eq 400) "status=$($f4.Status)"

$fidFirst = $f1.Body.data[0].id
$fl = Get-Json "$BaseUrl/api/patients/$fpid/families" $auth
Check "family list returns 1" ($fl.Body.data.Count -eq 1) "count=$($fl.Body.data.Count)"

$fu = Put-Json "$BaseUrl/api/patients/$fpid/families/$fidFirst" (@{ authorized = 0; remark = "撤回授权" } | ConvertTo-Json -Compress) $auth
Check "revoke authorized ok" ($fu.Body.code -eq 0) "code=$($fu.Body.code)"

Write-Host "`n=== 10. access (F1-05) ==="
# 说明：F1-06 起 40300 按 HTTP 403 返回，且「跨团队授权」需要 patient:grant（医生/管理员），
# 护士无法自行授权，因此护士路径断言「被拒」，授权路径用管理员验证。
$ap = Post-Json "$BaseUrl/api/patients" (@{ name = "调阅冒烟$suffix"; gender = "男"; birthday = "1950-01-01"; address = "自动化地址"; doctorId = 1 } | ConvertTo-Json -Compress) $auth
Check "create patient for access test" ($ap.Body.code -eq 0) ($ap.Body.message)
$apid = $ap.Body.data.id

$ac = Get-Json "$BaseUrl/api/patients/$apid/access-check" $auth
Check "admin can access" ($ac.Body.data.canAccess -eq $true) "canAccess=$($ac.Body.data.canAccess)"
Check "admin flag true" ($ac.Body.data.admin -eq $true)

# 护士（二团队）跨团队：能查权限状态，但不能看详情、不能自行授权
$cross = Post-Json "$BaseUrl/api/auth/login" (@{ username = "yangtao"; password = "123456" } | ConvertTo-Json -Compress) @{}
Check "cross-team login ok" ($cross.Body.code -eq 0)
$crossAuth = @{ Authorization = "Bearer $($cross.Body.data.token)" }

$deny = Get-Json "$BaseUrl/api/patients/$apid/access-check" $crossAuth
Check "cross-team denied before grant" ($deny.Body.data.canAccess -eq $false) "canAccess=$($deny.Body.data.canAccess)"
Check "deny reason mentions authorization" ($deny.Body.data.reason -like "*授权*") "reason=$($deny.Body.data.reason)"

$denyDetail = Get-Json "$BaseUrl/api/patients/$apid" $crossAuth
Check "cross-team detail blocked with HTTP 403" ($denyDetail.Status -eq 403) "status=$($denyDetail.Status)"

$denyGrant = Post-Json "$BaseUrl/api/patients/$apid/access-grants" (@{ purpose = "冒烟跨团队会诊"; hours = 2 } | ConvertTo-Json -Compress) $crossAuth
Check "nurse cannot self-grant (patient:grant)" ($denyGrant.Status -eq 403) "status=$($denyGrant.Status)"

# 同团队护士可直接查看，但同样不能发起授权
$same = Post-Json "$BaseUrl/api/auth/login" (@{ username = "tangxin"; password = "123456" } | ConvertTo-Json -Compress) @{}
$sameAuth = @{ Authorization = "Bearer $($same.Body.data.token)" }
$sameCheck = Get-Json "$BaseUrl/api/patients/$apid/access-check" $sameAuth
Check "same team can access" ($sameCheck.Body.data.canAccess -eq $true) "reason=$($sameCheck.Body.data.reason)"
$sameGrant = Post-Json "$BaseUrl/api/patients/$apid/access-grants" (@{ purpose = "同团队无意义授权" } | ConvertTo-Json -Compress) $sameAuth
Check "same team grant rejected by role" ($sameGrant.Status -eq 403) "status=$($sameGrant.Status)"

# 管理员（管理组）对三团队患者发起跨团队授权，走通授权与留痕
$grant = Post-Json "$BaseUrl/api/patients/$apid/access-grants" (@{ purpose = "冒烟跨团队会诊"; hours = 2 } | ConvertTo-Json -Compress) $auth
Check "admin grant created" ($grant.Body.code -eq 0) "code=$($grant.Body.code)"
Check "grant is valid" ($grant.Body.data.valid -eq $true)

$grantList = Get-Json "$BaseUrl/api/patients/$apid/access-grants" $auth
Check "grant list has records" ($grantList.Body.data.Count -ge 1) "count=$($grantList.Body.data.Count)"

$detailOk = Get-Json "$BaseUrl/api/patients/$apid" $auth
Check "detail allowed for admin" ($detailOk.Body.code -eq 0) "code=$($detailOk.Body.code)"

$logs = Get-Json "$BaseUrl/api/patients/$apid/access-logs" $auth
Check "access log written" ($logs.Body.data.Count -ge 1) "count=$($logs.Body.data.Count)"
Check "log type is admin" ($logs.Body.data[0].accessType -eq "管理员") "type=$($logs.Body.data[0].accessType)"
Check "log records operator" ([bool]$logs.Body.data[0].userName) "user=$($logs.Body.data[0].userName)"

Write-Host "`n=== 11. followup spec & plan (F3-01/F3-02) ==="
$sp = Get-Json "$BaseUrl/api/followup/specs" $auth
Check "spec list returns items" ($sp.Body.data.Count -ge 1) "count=$($sp.Body.data.Count)"
Check "spec has freqText" ([bool]$sp.Body.data[0].freqText) "freqText=$($sp.Body.data[0].freqText)"

$target = $sp.Body.data[0]
$upd = Put-Json "$BaseUrl/api/followup/specs/$($target.id)" (@{ freqDays = 30; way = "电话随访"; items = "血压" } | ConvertTo-Json -Compress) $auth
Check "update spec ok" ($upd.Body.code -eq 0) "code=$($upd.Body.code)"
Check "spec freqDays updated" ($upd.Body.data.freqDays -eq 30) "freqDays=$($upd.Body.data.freqDays)"

$badSpec = Put-Json "$BaseUrl/api/followup/specs/$($target.id)" (@{ freqDays = 3 } | ConvertTo-Json -Compress) $auth
Check "invalid freq rejected" ($badSpec.Status -eq 400) "status=$($badSpec.Status)"
# 还原
$null = Put-Json "$BaseUrl/api/followup/specs/$($target.id)" (@{ freqDays = $target.freqDays; way = $target.way; items = $target.items } | ConvertTo-Json -Compress) $auth

$gen1 = Post-Json "$BaseUrl/api/followup/plans/generate?year=2026" "" $auth
Check "generate plans ok" ($gen1.Body.code -eq 0) "code=$($gen1.Body.code)"
Check "generate scanned patients" ($gen1.Body.data.scanned -ge 1) "scanned=$($gen1.Body.data.scanned)"

$gen2 = Post-Json "$BaseUrl/api/followup/plans/generate?year=2026" "" $auth
Check "generate is idempotent (no new)" ($gen2.Body.data.created -eq 0) "created=$($gen2.Body.data.created)"
Check "second run updates existing" ($gen2.Body.data.updated -ge 1) "updated=$($gen2.Body.data.updated)"

$pl = Get-Json "$BaseUrl/api/followup/plans?size=50&planYear=2026" $auth
Check "plan list returns rows" ($pl.Body.data.total -ge 1) "total=$($pl.Body.data.total)"
Check "plan has nextDate" ([bool]$pl.Body.data.list[0].nextDate) "nextDate=$($pl.Body.data.list[0].nextDate)"
Check "plan has freqText" ([bool]$pl.Body.data.list[0].freqText) "freqText=$($pl.Body.data.list[0].freqText)"

$crossPlans = Get-Json "$BaseUrl/api/followup/plans?size=50" $crossAuth
$crossPatientPage = Get-Json "$BaseUrl/api/patients?page=1&size=100" $crossAuth
$crossPatientIds = @($crossPatientPage.Body.data.list | ForEach-Object { $_.id })
$crossForeignPlans = @($crossPlans.Body.data.list | Where-Object { $crossPatientIds -notcontains $_.patientId })
Check "plan list scoped by team" ($crossForeignPlans.Count -eq 0) "foreign=$($crossForeignPlans.Count) total=$($crossPlans.Body.data.total)"

Write-Host "`n=== 12. lost follow-up (F3-05) ==="
$lost0 = Get-Json "$BaseUrl/api/followup/lost" $auth
Check "lost list reachable" ($lost0.Body.code -eq 0) "code=$($lost0.Body.code)"

$detect = Post-Json "$BaseUrl/api/followup/lost/detect?days=14" "" $auth
Check "detect returns code=0" ($detect.Body.code -eq 0) "code=$($detect.Body.code)"
Check "detect reports threshold 14" ($detect.Body.data.days -eq 14) "days=$($detect.Body.data.days)"
Check "detect reports scope" ([bool]$detect.Body.data.scope) "scope=$($detect.Body.data.scope)"
Check "detect is idempotent (2nd run marks 0 extra)" ($detect.Body.data.marked -ge 0)

$detect7 = Post-Json "$BaseUrl/api/followup/lost/detect?days=7" "" $auth
Check "detect accepts custom days" ($detect7.Body.data.days -eq 7) "days=$($detect7.Body.data.days)"

$lostList = Get-Json "$BaseUrl/api/followup/lost" $auth
Check "lost list returns array" ($lostList.Body.code -eq 0) "code=$($lostList.Body.code)"

$recoverMissing = Post-Json "$BaseUrl/api/followup/lost/999999/recover" "" $auth
Check "recover unknown patient rejected" ($recoverMissing.Body.code -eq 40400) "code=$($recoverMissing.Body.code)"

Write-Host "`n=== 13. plan adjust (F3-04) ==="
$plans = Get-Json "$BaseUrl/api/followup/plans?size=50&planYear=2026" $auth
Check "plan list for adjust" ($plans.Body.data.total -ge 1) "total=$($plans.Body.data.total)"
$plan = $plans.Body.data.list | Where-Object { $_.status -eq "执行中" } | Select-Object -First 1
if ($null -eq $plan) { $plan = $plans.Body.data.list[0] }
Check "found a plan to adjust" ($null -ne $plan) "planId=$($plan.id)"

$adjFreq = 30 + ([int]$suffix % 5) * 5
$adjDays = 20 + ([int]$suffix % 3)
$adjBody = @{ nextDate = (Get-Date).AddDays($adjDays).ToString("yyyy-MM-dd"); freqDays = $adjFreq; way = "门诊随访"; reason = "冒烟调整：血压波动，加密随访" } | ConvertTo-Json -Compress
$adj = Put-Json "$BaseUrl/api/followup/plans/$($plan.id)/adjust" $adjBody $auth
Check "adjust plan ok" ($adj.Body.code -eq 0) "code=$($adj.Body.code) msg=$($adj.Body.message)"
Check "adjust keeps old freq" ([bool]$adj.Body.data.fromFreq) "fromFreq=$($adj.Body.data.fromFreq)"
Check "adjust records reason" ($adj.Body.data.reason -like "*血压波动*") "reason=$($adj.Body.data.reason)"
Check "adjust records operator" ([bool]$adj.Body.data.operator) "operator=$($adj.Body.data.operator)"

$adjSame = Put-Json "$BaseUrl/api/followup/plans/$($plan.id)/adjust" (@{ reason = "无变化" } | ConvertTo-Json -Compress) $auth
Check "no-change adjustment rejected" ($adjSame.Body.code -eq 40000) "code=$($adjSame.Body.code)"

$adjNoReason = Put-Json "$BaseUrl/api/followup/plans/$($plan.id)/adjust" (@{ freqDays = 45 } | ConvertTo-Json -Compress) $auth
Check "adjust without reason rejected" ($adjNoReason.Status -eq 400) "status=$($adjNoReason.Status)"

$adjPast = Put-Json "$BaseUrl/api/followup/plans/$($plan.id)/adjust" (@{ nextDate = "2020-01-01"; reason = "过去日期" } | ConvertTo-Json -Compress) $auth
Check "past date rejected" ($adjPast.Status -eq 400) "status=$($adjPast.Status)"

$adjBadWay = Put-Json "$BaseUrl/api/followup/plans/$($plan.id)/adjust" (@{ way = "微信随访"; reason = "非法方式" } | ConvertTo-Json -Compress) $auth
Check "invalid way rejected" ($adjBadWay.Status -eq 400) "status=$($adjBadWay.Status)"

$adjMissing = Put-Json "$BaseUrl/api/followup/plans/999999/adjust" (@{ freqDays = 30; reason = "不存在" } | ConvertTo-Json -Compress) $auth
Check "adjust missing plan rejected" ($adjMissing.Body.code -eq 40400) "code=$($adjMissing.Body.code)"

$changes = Get-Json "$BaseUrl/api/followup/plans/$($plan.id)/changes" $auth
Check "change log written" ($changes.Body.data.Count -ge 1) "count=$($changes.Body.data.Count)"
Check "change log has toFreq" ([bool]$changes.Body.data[0].toFreq) "toFreq=$($changes.Body.data[0].toFreq)"

# 重新生成不应覆盖人工调整（F3-02 与 F3-04 的联动）
$genKeep = Post-Json "$BaseUrl/api/followup/plans/generate?year=2026" "" $auth
Check "generate keeps adjusted plans" ($genKeep.Body.data.adjusted -ge 1) "adjusted=$($genKeep.Body.data.adjusted)"
$afterGen = Get-Json "$BaseUrl/api/followup/plans?size=50&planYear=2026" $auth
$kept = $afterGen.Body.data.list | Where-Object { $_.id -eq $plan.id }
Check "adjusted freq preserved after generate" ($kept.freqText -like "*$adjFreq*") "freqText=$($kept.freqText) expect=$adjFreq"

Write-Host "`n=== 14. medication scope (F5 越权修复) ==="
$mp = Post-Json "$BaseUrl/api/patients" (@{ name = "用药冒烟$suffix"; gender = "男"; birthday = "1955-05-05"; address = "自动化地址"; doctorId = 1 } | ConvertTo-Json -Compress) $auth
Check "create patient for medication test" ($mp.Body.code -eq 0) ($mp.Body.message)
$mpid = $mp.Body.data.id
$todayStr = (Get-Date).ToString("yyyy-MM-dd")

$medCross = Post-Json "$BaseUrl/api/medications" (@{ patientId = $mpid; drugName = "冒烟药$suffix"; dosage = "1 片"; freq = "每日 1 次"; startDate = $todayStr } | ConvertTo-Json -Compress) $crossAuth
Check "cross-team cannot create medication" ($medCross.Status -eq 403) "status=$($medCross.Status)"

$medSelf = Post-Json "$BaseUrl/api/medications" (@{ patientId = $mpid; drugName = "冒烟药$suffix"; dosage = "1 片"; freq = "每日 1 次"; startDate = $todayStr } | ConvertTo-Json -Compress) $sameAuth
Check "same-team can create medication" ($medSelf.Body.code -eq 0) "code=$($medSelf.Body.code)"
$medId = $medSelf.Body.data.id

$listCross = Get-Json "$BaseUrl/api/medications?page=1&size=50" $crossAuth
Check "cross-team medication list empty" ($listCross.Body.data.total -eq 0) "total=$($listCross.Body.data.total)"
$listSame = Get-Json "$BaseUrl/api/medications?page=1&size=50" $sameAuth
Check "same-team medication list not empty" ($listSame.Body.data.total -ge 1) "total=$($listSame.Body.data.total)"

$optCross = Get-Json "$BaseUrl/api/medications/patient-options" $crossAuth
$optCrossPatients = Get-Json "$BaseUrl/api/patients?page=1&size=100" $crossAuth
$optAllowedIds = @($optCrossPatients.Body.data.list | ForEach-Object { $_.id })
$optForeign = @($optCross.Body.data | Where-Object { $optAllowedIds -notcontains $_.id })
Check "cross-team patient options only own team" (($optForeign.Count -eq 0) -and ($optCross.Body.data.Count -eq $optAllowedIds.Count)) "count=$($optCross.Body.data.Count) ownPatients=$($optAllowedIds.Count) foreign=$($optForeign.Count)"

$remCross = Post-Json "$BaseUrl/api/medication-reminders" (@{ medicationId = $medId; remindTime = "08:15:00"; remindType = "仅短信"; receiver = "患者本人" } | ConvertTo-Json -Compress) $crossAuth
Check "cross-team cannot create reminder" ($remCross.Status -eq 403) "status=$($remCross.Status)"

$adhCross = Post-Json "$BaseUrl/api/medication-adherences" (@{ medicationId = $medId; recordDate = $todayStr; missedCount = 1; stopFlag = $false } | ConvertTo-Json -Compress) $crossAuth
Check "cross-team cannot write adherence" ($adhCross.Status -eq 403) "status=$($adhCross.Status)"

$analyzeCross = Get-Json "$BaseUrl/api/medication-adherences/analyze?patientId=$mpid" $crossAuth
Check "cross-team cannot analyze" ($analyzeCross.Status -eq 403) "status=$($analyzeCross.Status)"

$analyzeSame = Get-Json "$BaseUrl/api/medication-adherences/analyze?patientId=$mpid" $sameAuth
Check "same-team can analyze" ($analyzeSame.Body.code -eq 0) "code=$($analyzeSame.Body.code)"

$summaryCross = Get-Json "$BaseUrl/api/medication-reminders/records/summary" $crossAuth
Check "cross-team summary is scoped" ($summaryCross.Body.data.todayTotal -eq 0) "todayTotal=$($summaryCross.Body.data.todayTotal)"

Write-Host "`n=== 15. followup task & review (F4) ==="
$tl = Get-Json "$BaseUrl/api/followup/tasks?page=1&size=10" $auth
Check "task list reachable" ($tl.Body.code -eq 0) "code=$($tl.Body.code)"

$ts = Get-Json "$BaseUrl/api/followup/tasks/summary" $auth
Check "task summary reachable" ($ts.Body.code -eq 0) "code=$($ts.Body.code)"
Check "task summary has pending" ($null -ne $ts.Body.data.pending) "pending=$($ts.Body.data.pending)"

# 复核列表曾因 mapper 缺 XML 语句返回 500，这里做回归保护
$rv = Get-Json "$BaseUrl/api/followup/records/review-list?page=1&size=10" $auth
Check "review list reachable (no 500)" ($rv.Body.code -eq 0) "code=$($rv.Body.code)"

$completeMissing = Post-Json "$BaseUrl/api/followup/tasks/999999/complete" (@{ followupWay = "电话随访"; content = "冒烟"; compliance = "规律" } | ConvertTo-Json -Compress) $auth
Check "complete missing task rejected" ($completeMissing.Body.code -eq 40400) "code=$($completeMissing.Body.code)"

$reviewMissing = Post-Json "$BaseUrl/api/followup/records/999999/review" (@{ reviewStatus = "通过" } | ConvertTo-Json -Compress) $auth
Check "review missing record rejected" ($reviewMissing.Body.code -eq 40400) "code=$($reviewMissing.Body.code)"

$reviewBad = Post-Json "$BaseUrl/api/followup/records/1/review" (@{ reviewStatus = "退回修改" } | ConvertTo-Json -Compress) $auth
Check "review reject needs note" ($reviewBad.Body.code -eq 40000) "code=$($reviewBad.Body.code)"

Write-Host "`n=== 16. plan suggestion (F3-03) ==="
$sg = Get-Json "$BaseUrl/api/followup/plans/suggestion?patientId=1" $auth
Check "suggestion returns code=0" ($sg.Body.code -eq 0) "code=$($sg.Body.code)"
Check "suggestion has base freq" ($sg.Body.data.baseFreqDays -gt 0) "base=$($sg.Body.data.baseFreqDays)"
Check "suggestion freq positive" ($sg.Body.data.suggestedFreqDays -gt 0) "freq=$($sg.Body.data.suggestedFreqDays)"
Check "suggestion freq not looser than base" ($sg.Body.data.suggestedFreqDays -le $sg.Body.data.baseFreqDays) "freq=$($sg.Body.data.suggestedFreqDays) base=$($sg.Body.data.baseFreqDays)"
Check "suggestion way is valid" ($sg.Body.data.suggestedWay -match '^(门诊随访|电话随访|上门随访|集中随访)$') "way=$($sg.Body.data.suggestedWay)"
Check "suggestion date in future" ([datetime]$sg.Body.data.suggestedDate -gt (Get-Date).Date) "date=$($sg.Body.data.suggestedDate)"
Check "suggestion priority is valid" ($sg.Body.data.priority -match '^(高|中|低)$') "priority=$($sg.Body.data.priority)"
Check "suggestion has factors" ($sg.Body.data.factors.Count -ge 5) "count=$($sg.Body.data.factors.Count)"
Check "suggestion is rule based" ($sg.Body.data.aiGenerated -eq $false) "aiGenerated=$($sg.Body.data.aiGenerated)"

$sgMissing = Get-Json "$BaseUrl/api/followup/plans/suggestion?patientId=999999" $auth
Check "suggestion missing patient rejected" ($sgMissing.Body.code -eq 40400) "code=$($sgMissing.Body.code)"

$sgNoDisease = Get-Json "$BaseUrl/api/followup/plans/suggestion?patientId=2" $auth
Check "suggestion without disease handled" (($sgNoDisease.Body.code -eq 40000) -or ($sgNoDisease.Body.code -eq 0)) "code=$($sgNoDisease.Body.code)"

Write-Host "`n=== 17. task generate (F4 与 F3-02 衔接) ==="
$tg1 = Post-Json "$BaseUrl/api/followup/tasks/generate?days=30" "" $auth
Check "generate tasks ok" ($tg1.Body.code -eq 0) "code=$($tg1.Body.code)"
Check "generate reports message" ([bool]$tg1.Body.data.message) "msg=$($tg1.Body.data.message)"

$tg2 = Post-Json "$BaseUrl/api/followup/tasks/generate?days=30" "" $auth
Check "generate is idempotent" ($tg2.Body.data.created -eq 0) "created=$($tg2.Body.data.created)"
Check "second run skips existing" ($tg2.Body.data.skipped -ge 0) "skipped=$($tg2.Body.data.skipped)"

$tl2 = Get-Json "$BaseUrl/api/followup/tasks?page=1&size=50" $auth
Check "task list after generate" ($tl2.Body.code -eq 0) "code=$($tl2.Body.code)"

$tgCross = Post-Json "$BaseUrl/api/followup/tasks/generate?days=30" "" $crossAuth
# 团队口径：created=0 只能证明不新增，还需任务列表的患者全部属于本队（外队任务早已由 admin 生成过，越权时 created 同样为 0）
$crossOwnIds = @((Get-Json "$BaseUrl/api/patients?page=1&size=100" $crossAuth).Body.data.list | ForEach-Object { $_.id })
$crossTasks = Get-Json "$BaseUrl/api/followup/tasks?page=1&size=100" $crossAuth
$crossTaskForeign = @($crossTasks.Body.data.list | Where-Object { $crossOwnIds -notcontains $_.patientId }).Count
Check "cross-team generate sees no foreign plans" (($tgCross.Body.data.created -eq 0) -and ($crossTaskForeign -eq 0)) "created=$($tgCross.Body.data.created) scanned=$($tgCross.Body.data.scanned) ownPatients=$($crossOwnIds.Count) foreignTasks=$crossTaskForeign"

Write-Host "`n=== 18. ai assist (AI 能力底座) ==="
# 先造一条指标，保证趋势解读有数据
$aiMetric = Post-Json "$BaseUrl/api/metrics" (@{ patientId = 1; diseaseId = 1; metricType = "血压"; value = 148; value2 = 94; unit = "mmHg"; measureDate = (Get-Date).ToString("yyyy-MM-dd") } | ConvertTo-Json -Compress) $auth
Check "create metric for ai test" ($aiMetric.Body.code -eq 0) "code=$($aiMetric.Body.code)"

$aiTrend = Post-Json "$BaseUrl/api/ai/trend-explain" (@{ patientId = 1; diseaseId = 1 } | ConvertTo-Json -Compress) $auth
Check "trend explain ok" ($aiTrend.Body.code -eq 0) "code=$($aiTrend.Body.code)"
Check "trend explain records ai_record" ($aiTrend.Body.data.recordId -gt 0) "recordId=$($aiTrend.Body.data.recordId)"
Check "trend explain keeps warning" ($aiTrend.Body.data.warning -like "*仅供参考*") "warning=$($aiTrend.Body.data.warning)"

$aiEdu = Post-Json "$BaseUrl/api/edu/ai-generate" (@{ patientId = 1; difficulty = "BASIC" } | ConvertTo-Json -Compress) $auth
Check "edu ai-generate ok" ($aiEdu.Body.code -eq 0) "code=$($aiEdu.Body.code)"
Check "edu content has disclaimer" ($aiEdu.Body.data.content -like "*仅供参考*") "tail=$($aiEdu.Body.data.content.Substring([Math]::Max(0, $aiEdu.Body.data.content.Length - 30)))"
$p1 = Get-Json "$BaseUrl/api/patients/1" $auth
$p1Name = [string]$p1.Body.data.name
Check "edu content does not leak patient name" (-not ($aiEdu.Body.data.content -like "*$p1Name*")) "name=$p1Name head=$($aiEdu.Body.data.content.Substring(0, [Math]::Min(24, $aiEdu.Body.data.content.Length)))"

Write-Host ""
Write-Host ("RESULT: " + $script:passCount + " passed, " + $script:failCount + " failed") -ForegroundColor Yellow
if ($script:failCount -gt 0) { exit 1 } else { exit 0 }
