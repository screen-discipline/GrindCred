Add-Type -AssemblyName System.Drawing
$img = [System.Drawing.Bitmap]::FromFile('app/src/main/res/mipmap-xxhdpi/ic_launcher_foreground.webp')
$bmp = New-Object System.Drawing.Bitmap($img.Width, $img.Height)
for ($y = 0; $y -lt $img.Height; $y++) {
    for ($x = 0; $x -lt $img.Width; $x++) {
        $pixel = $img.GetPixel($x, $y)
        if ($pixel.A -gt 0) {
            $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($pixel.A, 255, 255, 255))
        } else {
            $bmp.SetPixel($x, $y, [System.Drawing.Color]::Transparent)
        }
    }
}
$path = 'app/src/main/res/drawable-xxhdpi'
if (-not (Test-Path $path)) { New-Item -ItemType Directory -Path $path }
$bmp.Save("$path/ic_notification.png", [System.Drawing.Imaging.ImageFormat]::Png)
$bmp.Dispose()
$img.Dispose()
