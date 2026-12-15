param(
  [string]$Image,
  [int]$X = 0,
  [int]$Y = 0,
  [int]$W = 1920,
  [int]$H = 889,
  [int]$Scale = 1,
  [int]$Step = 50,
  [string]$Out
)
Add-Type -AssemblyName System.Drawing
$img = [System.Drawing.Image]::FromFile($Image)
$bmp = New-Object System.Drawing.Bitmap ($W * $Scale), ($H * $Scale)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$src = New-Object System.Drawing.Rectangle $X, $Y, $W, $H
$dst = New-Object System.Drawing.Rectangle 0, 0, ($W * $Scale), ($H * $Scale)
$g.DrawImage($img, $dst, $src, [System.Drawing.GraphicsUnit]::Pixel)
$pen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(120, 255, 0, 0)), 1
$font = New-Object System.Drawing.Font 'Arial', 12, ([System.Drawing.FontStyle]::Bold)
$brush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 255, 255, 0))
$gx = [int]([math]::Ceiling($X / $Step) * $Step)
while ($gx -le ($X + $W)) {
  $px = ($gx - $X) * $Scale
  $g.DrawLine($pen, $px, 0, $px, ($H * $Scale))
  $g.DrawString("$gx", $font, $brush, $px + 2, 2)
  $gx += $Step
}
$gy = [int]([math]::Ceiling($Y / $Step) * $Step)
while ($gy -le ($Y + $H)) {
  $py = ($gy - $Y) * $Scale
  $g.DrawLine($pen, 0, $py, ($W * $Scale), $py)
  $g.DrawString("$gy", $font, $brush, 2, $py + 2)
  $gy += $Step
}
$bmp.Save($Out, [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose()
$bmp.Dispose()
$img.Dispose()
Write-Output "saved $Out"
