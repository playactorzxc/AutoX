param(
  [string]$Action = 'points',
  [string]$Points = '',
  [string]$Dir = 'D:\zxc\github\AutoX\scripts\mhxy-feizei\ref',
  [int]$X = 0,
  [int]$Y = 0,
  [int]$W = 100,
  [int]$H = 100,
  [int]$Step = 4,
  [int]$MinPerRow = 25,
  [int]$Margin = 110
)
Add-Type -AssemblyName System.Drawing
$files = Get-ChildItem $Dir -Filter *.jpg | Sort-Object Name
if ($Action -eq 'points') {
  $pts = $Points.Split(';')
  foreach ($f in $files) {
    $bmp = New-Object System.Drawing.Bitmap $f.FullName
    $line = $f.BaseName + ': '
    foreach ($p in $pts) {
      if (-not $p.Trim()) { continue }
      $xy = $p.Split(',')
      $xx = [int]$xy[0]; $yy = [int]$xy[1]
      $c = $bmp.GetPixel($xx, $yy)
      $line += ("({0},{1})=[{2},{3},{4}] " -f $xx, $yy, $c.R, $c.G, $c.B)
    }
    Write-Output $line
    $bmp.Dispose()
  }
} elseif ($Action -eq 'green') {
  foreach ($f in $files) {
    $bmp = New-Object System.Drawing.Bitmap $f.FullName
    $s = 0; $ink = 0; $red = 0
    for ($yy = $Y; $yy -lt ($Y + $H); $yy += $Step) {
      for ($xx = $X; $xx -lt ($X + $W); $xx += $Step) {
        $c = $bmp.GetPixel($xx, $yy)
        $s++
        if (($c.G - $c.R) -ge 30 -and ($c.G - $c.B) -ge 20 -and $c.G -ge 120) { $ink++ }
        if (($c.R - $c.G) -ge 50 -and $c.R -ge 130) { $red++ }
      }
    }
    Write-Output ("{0}: green={1:N4} red={2:N4} n={3}" -f $f.BaseName, ($ink / $s), ($red / $s), $s)
    $bmp.Dispose()
  }
} elseif ($Action -eq 'span') {
  foreach ($f in $files) {
    $bmp = New-Object System.Drawing.Bitmap $f.FullName
    $sums = New-Object System.Collections.Generic.List[int]
    $rowList = New-Object System.Collections.Generic.List[int]
    $colList = New-Object System.Collections.Generic.List[int]
    for ($yy = $Y; $yy -lt ($Y + $H); $yy += $Step) { $rowList.Add($yy) }
    for ($xx = $X; $xx -lt ($X + $W); $xx += $Step) { $colList.Add($xx) }
    $rows = $rowList.Count; $cols = $colList.Count
    for ($i = 0; $i -lt $rows; $i++) {
      for ($j = 0; $j -lt $cols; $j++) {
        $c = $bmp.GetPixel($colList[$j], $rowList[$i])
        $sums.Add([int]($c.R + $c.G + $c.B))
      }
    }
    $arr = $sums.ToArray()
    $sorted = $arr.Clone()
    [Array]::Sort($sorted)
    $med = $sorted[[int]($sorted.Length / 2)]
    $thr = $med + $Margin
    $first = -1; $last = -1; $lines = 0
    for ($i = 0; $i -lt $rows; $i++) {
      $n = 0
      for ($j = 0; $j -lt $cols; $j++) {
        if ($arr[$i * $cols + $j] -gt $thr) { $n++ }
      }
      if ($n -ge $MinPerRow) {
        if ($first -lt 0) { $first = $rowList[$i] }
        $last = $rowList[$i]
        $lines++
      }
    }
    $span = 0
    if ($first -ge 0) { $span = $last - $first }
    Write-Output ("{0}: med={1} thr={2} span={3} first={4} last={5} lines={6}" -f $f.BaseName, $med, $thr, $span, $first, $last, $lines)
    $bmp.Dispose()
  }
}
