Add-Type -AssemblyName System.Drawing
Add-Type -AssemblyName System.Drawing.Drawing2D

$W = 1080
$H = 1920
$rnd = New-Object System.Random 20261124

$bmp = New-Object System.Drawing.Bitmap($W, $H)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
$g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality

# --- Sky gradient ---
$skyRect = New-Object System.Drawing.Rectangle 0, 0, $W, $H
$skyBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
    $skyRect,
    [System.Drawing.Color]::FromArgb(255, 4, 8, 28),
    [System.Drawing.Color]::FromArgb(255, 55, 24, 62),
    [System.Drawing.Drawing2D.LinearGradientMode]::Vertical
)
$blend = New-Object System.Drawing.Drawing2D.ColorBlend 4
$blend.Colors = @(
    [System.Drawing.Color]::FromArgb(255, 3, 6, 23),
    [System.Drawing.Color]::FromArgb(255, 8, 15, 48),
    [System.Drawing.Color]::FromArgb(255, 29, 20, 68),
    [System.Drawing.Color]::FromArgb(255, 74, 35, 68)
)
$blend.Positions = @(0.0, 0.42, 0.72, 1.0)
$skyBrush.InterpolationColors = $blend
$g.FillRectangle($skyBrush, $skyRect)
$skyBrush.Dispose()

# --- Milky Way glow band ---
# A broad diagonal band made of soft translucent ellipses.
for ($i = 0; $i -lt 160; $i++) {
    $t = $i / 159.0
    $cx = 80 + 930 * $t + ($rnd.NextDouble() - 0.5) * 150
    $cy = 1240 - 930 * $t + ($rnd.NextDouble() - 0.5) * 130
    $rw = 140 + $rnd.Next(50, 220)
    $rh = 60 + $rnd.Next(30, 110)
    $alpha = $rnd.Next(8, 24)
    $col = [System.Drawing.Color]::FromArgb($alpha, 120, 105, 210)
    $br = New-Object System.Drawing.SolidBrush $col
    $g.FillEllipse($br, [int]($cx - $rw/2), [int]($cy - $rh/2), $rw, $rh)
    $br.Dispose()
}

# Bright core of the Milky Way
for ($i = 0; $i -lt 90; $i++) {
    $t = $i / 89.0
    $cx = 170 + 760 * $t + ($rnd.NextDouble() - 0.5) * 55
    $cy = 1120 - 760 * $t + ($rnd.NextDouble() - 0.5) * 45
    $rw = 30 + $rnd.Next(20, 80)
    $rh = 16 + $rnd.Next(10, 40)
    $alpha = $rnd.Next(10, 34)
    $col = [System.Drawing.Color]::FromArgb($alpha, 205, 190, 255)
    $br = New-Object System.Drawing.SolidBrush $col
    $g.FillEllipse($br, [int]($cx - $rw/2), [int]($cy - $rh/2), $rw, $rh)
    $br.Dispose()
}

# --- Background stars ---
for ($i = 0; $i -lt 900; $i++) {
    $x = $rnd.Next(0, $W)
    $y = $rnd.Next(0, 1500)
    $r = if ($rnd.NextDouble() -lt 0.84) { 1 } elseif ($rnd.NextDouble() -lt 0.95) { 2 } else { 3 }
    $alpha = $rnd.Next(70, 235)
    $tint = $rnd.Next(0, 100)
    if ($tint -lt 70) {
        $col = [System.Drawing.Color]::FromArgb($alpha, 255, 255, 255)
    } elseif ($tint -lt 88) {
        $col = [System.Drawing.Color]::FromArgb($alpha, 180, 205, 255)
    } else {
        $col = [System.Drawing.Color]::FromArgb($alpha, 255, 205, 225)
    }
    $br = New-Object System.Drawing.SolidBrush $col
    $g.FillEllipse($br, $x, $y, $r, $r)
    $br.Dispose()
}

# --- Milky Way star field ---
for ($i = 0; $i -lt 750; $i++) {
    $t = $rnd.NextDouble()
    $baseX = 80 + 930 * $t
    $baseY = 1240 - 930 * $t
    $spread = 70 + 180 * $rnd.NextDouble()
    $x = [int]($baseX + ($rnd.NextDouble() - 0.5) * $spread * 1.6)
    $y = [int]($baseY + ($rnd.NextDouble() - 0.5) * $spread * 0.9)
    if ($x -lt 0 -or $x -ge $W -or $y -lt 0 -or $y -ge 1500) { continue }
    $r = if ($rnd.NextDouble() -lt 0.86) { 1 } elseif ($rnd.NextDouble() -lt 0.97) { 2 } else { 3 }
    $alpha = $rnd.Next(90, 255)
    $col = if ($rnd.NextDouble() -lt 0.6) {
        [System.Drawing.Color]::FromArgb($alpha, 255, 255, 255)
    } else {
        [System.Drawing.Color]::FromArgb($alpha, 190, 205, 255)
    }
    $br = New-Object System.Drawing.SolidBrush $col
    $g.FillEllipse($br, $x, $y, $r, $r)
    $br.Dispose()
}

# --- Moon glow and moon ---
$mx = 810
$my = 300
for ($i = 18; $i -ge 1; $i--) {
    $rad = 45 + $i * 16
    $alpha = [int](3 + (18 - $i) * 1.4)
    $col = [System.Drawing.Color]::FromArgb($alpha, 210, 220, 255)
    $br = New-Object System.Drawing.SolidBrush $col
    $g.FillEllipse($br, $mx - $rad, $my - $rad, $rad * 2, $rad * 2)
    $br.Dispose()
}
$moonBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
    (New-Object System.Drawing.Rectangle ($mx - 58), ($my - 58), 116, 116),
    [System.Drawing.Color]::FromArgb(255, 255, 250, 225),
    [System.Drawing.Color]::FromArgb(255, 230, 225, 205),
    45
)
$g.FillEllipse($moonBrush, $mx - 58, $my - 58, 116, 116)
$moonBrush.Dispose()

# Moon craters, very subtle
$craterBrush = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(25, 120, 115, 105))
$g.FillEllipse($craterBrush, $mx - 24, $my - 20, 34, 26)
$g.FillEllipse($craterBrush, $mx + 12, $my + 10, 20, 16)
$g.FillEllipse($craterBrush, $mx - 2, $my + 28, 12, 10)
$craterBrush.Dispose()

# --- Shooting star ---
$penGlow = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(70, 200, 220, 255)), 6
$penCore = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(220, 255, 255, 255)), 2
$g.DrawLine($penGlow, 250, 520, 430, 400)
$g.DrawLine($penCore, 250, 520, 430, 400)
$penGlow.Dispose()
$penCore.Dispose()

# --- Distant mountain ridges ---
function New-RidgePath {
    param([int]$baseY, [int]$amp, [int]$phase, [int]$step)
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $path.AddLine(0, $H, 0, $baseY)
    for ($x = 0; $x -le $W; $x += $step) {
        $y = $baseY + [int]($amp * [Math]::Sin(($x + $phase) / 170.0) + $amp * 0.55 * [Math]::Sin(($x + $phase) / 61.0))
        $path.AddLine($x, $y, $x + $step, $y)
    }
    $path.AddLine($W, $H, 0, $H)
    $path.CloseFigure()
    return $path
}

$ridge1 = New-RidgePath -baseY 1450 -amp 48 -phase 120 -step 8
$b1 = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 14, 16, 42))
$g.FillPath($b1, $ridge1)
$b1.Dispose(); $ridge1.Dispose()

$ridge2 = New-RidgePath -baseY 1535 -amp 38 -phase 410 -step 8
$b2 = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 8, 9, 26))
$g.FillPath($b2, $ridge2)
$b2.Dispose(); $ridge2.Dispose()

# --- Ground / foreground hill ---
$groundPath = New-Object System.Drawing.Drawing2D.GraphicsPath
$groundPath.AddLine(0, $H, 0, 1615)
$groundPath.AddBezier(0, 1615, 260, 1570, 760, 1610, $W, 1580)
$groundPath.AddLine($W, $H, 0, $H)
$groundPath.CloseFigure()
$groundBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
    (New-Object System.Drawing.Rectangle 0, 1570, $W, 350),
    [System.Drawing.Color]::FromArgb(255, 5, 5, 16),
    [System.Drawing.Color]::FromArgb(255, 2, 2, 8),
    90
)
$g.FillPath($groundBrush, $groundPath)
$groundBrush.Dispose(); $groundPath.Dispose()

# --- Couple silhouette ---
$sil = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 2, 2, 8))
$silhouette = New-Object System.Drawing.Drawing2D.GraphicsPath

# Man: head, torso, legs, arms
$silhouette.AddEllipse(487, 1362, 45, 50)

# torso
$silhouette.AddPolygon(@(
    (New-Object System.Drawing.Point 492, 1406),
    (New-Object System.Drawing.Point 531, 1404),
    (New-Object System.Drawing.Point 540, 1472),
    (New-Object System.Drawing.Point 523, 1525),
    (New-Object System.Drawing.Point 495, 1525),
    (New-Object System.Drawing.Point 481, 1468)
))

# left leg
$silhouette.AddPolygon(@(
    (New-Object System.Drawing.Point 497, 1515),
    (New-Object System.Drawing.Point 512, 1517),
    (New-Object System.Drawing.Point 507, 1612),
    (New-Object System.Drawing.Point 492, 1612)
))
# right leg
$silhouette.AddPolygon(@(
    (New-Object System.Drawing.Point 518, 1516),
    (New-Object System.Drawing.Point 532, 1518),
    (New-Object System.Drawing.Point 541, 1612),
    (New-Object System.Drawing.Point 527, 1612)
))

# left arm (toward woman)
$silhouette.AddPolygon(@(
    (New-Object System.Drawing.Point 493, 1422),
    (New-Object System.Drawing.Point 507, 1420),
    (New-Object System.Drawing.Point 551, 1462),
    (New-Object System.Drawing.Point 543, 1470)
))
# right arm (toward woman / holding hand)
$silhouette.AddPolygon(@(
    (New-Object System.Drawing.Point 527, 1425),
    (New-Object System.Drawing.Point 538, 1430),
    (New-Object System.Drawing.Point 560, 1474),
    (New-Object System.Drawing.Point 550, 1480)
))

# Woman: head
$silhouette.AddEllipse(574, 1377, 40, 44)

# hair / head silhouette
$silhouette.AddEllipse(570, 1370, 49, 55)

# dress / torso
$silhouette.AddPolygon(@(
    (New-Object System.Drawing.Point 578, 1412),
    (New-Object System.Drawing.Point 610, 1412),
    (New-Object System.Drawing.Point 626, 1490),
    (New-Object System.Drawing.Point 641, 1580),
    (New-Object System.Drawing.Point 556, 1580),
    (New-Object System.Drawing.Point 570, 1490)
))

# legs
$silhouette.AddPolygon(@(
    (New-Object System.Drawing.Point 580, 1572),
    (New-Object System.Drawing.Point 596, 1575),
    (New-Object System.Drawing.Point 589, 1612),
    (New-Object System.Drawing.Point 575, 1612)
))
$silhouette.AddPolygon(@(
    (New-Object System.Drawing.Point 605, 1575),
    (New-Object System.Drawing.Point 620, 1572),
    (New-Object System.Drawing.Point 626, 1612),
    (New-Object System.Drawing.Point 612, 1612)
))

# arms toward man
$silhouette.AddPolygon(@(
    (New-Object System.Drawing.Point 582, 1428),
    (New-Object System.Drawing.Point 594, 1423),
    (New-Object System.Drawing.Point 556, 1470),
    (New-Object System.Drawing.Point 548, 1463)
))
$silhouette.AddPolygon(@(
    (New-Object System.Drawing.Point 610, 1430),
    (New-Object System.Drawing.Point 620, 1438),
    (New-Object System.Drawing.Point 566, 1484),
    (New-Object System.Drawing.Point 556, 1477)
))

$g.FillPath($sil, $silhouette)
$sil.Dispose(); $silhouette.Dispose()

# soft rim light on couple
$rimPen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(80, 190, 200, 255)), 2
$g.DrawArc($rimPen, 486, 1361, 46, 52, 200, 90)
$g.DrawArc($rimPen, 573, 1376, 42, 46, 200, 90)
$rimPen.Dispose()

# --- Tiny foreground grass silhouettes ---
$grassPen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(255, 2, 2, 8)), 3
for ($i = 0; $i -lt 130; $i++) {
    $x = $rnd.Next(0, $W)
    $y = 1615 + $rnd.Next(0, 25)
    $len = $rnd.Next(12, 42)
    $g.DrawLine($grassPen, $x, $y, $x + $rnd.Next(-7, 8), $y - $len)
}
$grassPen.Dispose()

# --- Vignette ---
$vignette = New-Object System.Drawing.Drawing2D.GraphicsPath
$vignette.AddEllipse(-220, -220, $W + 440, $H + 440)
$vBrush = New-Object System.Drawing.Drawing2D.PathGradientBrush $vignette
$vBrush.CenterColor = [System.Drawing.Color]::FromArgb(0, 0, 0, 0)
$vBrush.SurroundColors = @([System.Drawing.Color]::FromArgb(150, 0, 0, 0))
$vBrush.CenterPoint = New-Object System.Drawing.PointF(($W/2), ($H/2))
$g.FillPath($vBrush, $vignette)
$vBrush.Dispose(); $vignette.Dispose()

# --- Grain / subtle texture ---
for ($i = 0; $i -lt 7000; $i++) {
    $x = $rnd.Next(0, $W)
    $y = $rnd.Next(0, $H)
    $a = $rnd.Next(4, 14)
    $col = if ($rnd.NextDouble() -lt 0.5) {
        [System.Drawing.Color]::FromArgb($a, 255, 255, 255)
    } else {
        [System.Drawing.Color]::FromArgb($a, 0, 0, 0)
    }
    $br = New-Object System.Drawing.SolidBrush $col
    $g.FillRectangle($br, $x, $y, 1, 1)
    $br.Dispose()
}

$g.Dispose()

# Save JPEG with quality
$codec = [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { $_.MimeType -eq 'image/jpeg' }
$ep = New-Object System.Drawing.Imaging.EncoderParameters 1
$ep.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter ([System.Drawing.Imaging.Encoder]::Quality), 94
$out = 'D:\project\z-ai-agent\tmp\download\starry_couple_wallpaper_1080x1920.jpg'
$bmp.Save($out, $codec, $ep)
$ep.Dispose()
$bmp.Dispose()

Write-Output $out
