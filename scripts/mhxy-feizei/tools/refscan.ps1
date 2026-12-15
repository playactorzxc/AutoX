param(
  [string]$Image,
  [string]$Mode = 'redbox',
  [int]$X = 0,
  [int]$Y = 0,
  [int]$W = 1920,
  [int]$H = 889,
  [string]$Points = ''
)
Add-Type -AssemblyName System.Drawing
$bmp = New-Object System.Drawing.Bitmap $Image
if ($Mode -eq 'redbox') {
  $minX = 99999; $minY = 99999; $maxX = -1; $maxY = -1; $cnt = 0
  for ($yy = $Y; $yy -lt ($Y + $H); $yy += 2) {
    for ($xx = $X; $xx -lt ($X + $W); $xx += 2) {
      $c = $bmp.GetPixel($xx, $yy)
      if ($c.R -ge 150 -and ($c.R - $c.G) -ge 70 -and ($c.R - $c.B) -ge 60) {
        $cnt++
        if ($xx -lt $minX) { $minX = $xx }
        if ($yy -lt $minY) { $minY = $yy }
        if ($xx -gt $maxX) { $maxX = $xx }
        if ($yy -gt $maxY) { $maxY = $yy }
      }
    }
  }
  if ($cnt -gt 0) {
    Write-Output ("redbox count={0} x={1}..{2} y={3}..{4} center=({5},{6})" -f $cnt, $minX, $maxX, $minY, $maxY, [int](($minX + $maxX) / 2), [int](($minY + $maxY) / 2))
  } else {
    Write-Output "redbox count=0"
  }
} elseif ($Mode -eq 'colors') {
  $pts = $Points.Split(';')
  foreach ($p in $pts) {
    if (-not $p.Trim()) { continue }
    $xy = $p.Split(',')
    $xx = [int]$xy[0]; $yy = [int]$xy[1]
    $c = $bmp.GetPixel($xx, $yy)
    Write-Output ("({0},{1}) = ({2},{3},{4})" -f $xx, $yy, $c.R, $c.G, $c.B)
  }
} elseif ($Mode -eq 'teal') {
  # sample horizontal bands of dark teal like option buttons
  for ($yy = $Y; $yy -lt ($Y + $H); $yy += 10) {
    $cnt = 0
    for ($xx = $X; $xx -lt ($X + $W); $xx += 6) {
      $c = $bmp.GetPixel($xx, $yy)
      if ([math]::Abs($c.R - 62) -le 20 -and [math]::Abs($c.G - 98) -le 20 -and [math]::Abs($c.B - 111) -le 20) { $cnt++ }
    }
    if ($cnt -gt 10) { Write-Output ("y={0} teal={1}" -f $yy, $cnt) }
  }
}
$bmp.Dispose()
