$ErrorActionPreference = 'Stop'
$work = (Get-Location).Path
$buildDir = Join-Path $work 'tmp\presentation-final'
$inputDeck = Join-Path $buildDir 'candidate.pptx'
$outputDeck = Join-Path $buildDir 'animated-embedded.pptx'
if (Test-Path -LiteralPath $outputDeck) { throw 'Use a new output filename to preserve the previous build.' }
$app = New-Object -ComObject PowerPoint.Application
$deck = $null
try {
    # Open only our own document without a window; do not change other presentations.
    $deck = $app.Presentations.Open($inputDeck, 0, 0, 0)
    $fontRows = @()
    for ($i=1; $i -le $deck.Fonts.Count; $i++) {
        $f = $deck.Fonts.Item($i)
        $fontRows += [pscustomobject]@{ Name=$f.Name; Embeddable=$f.Embeddable }
    }
    $fontRows | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $buildDir 'office-fonts.json') -Encoding UTF8
    $motionRows = @()
    foreach ($slide in $deck.Slides) {
        $titles = @($slide.Shapes | Where-Object { $_.Name -match '^Title [0-9]+$' } | Sort-Object Name)
        for ($i=0; $i -lt $titles.Count; $i++) {
            $trigger = if ($i -eq 0) { 2 } else { 3 }
            # Ascend combines a short upward entrance and a fade, matching the HTML reveal.
            $effect = $slide.TimeLine.MainSequence.AddEffect($titles[$i], 39, 0, $trigger)
            $effect.Timing.Duration = 0.45
            $effect.Timing.TriggerDelayTime = if ($i -eq 0) { 0.10 } else { 0.02 }
            $motionRows += [pscustomobject]@{Slide=$slide.SlideIndex;Name=$titles[$i].Name;Effect='Ascend';Duration=0.45;Trigger=$trigger}
        }
        foreach ($shape in $slide.Shapes) {
            if ($shape.Name -eq 'Key data') {
                $effect = $slide.TimeLine.MainSequence.AddEffect($shape,39,0,3)
                $effect.Timing.Duration=0.45
                $effect.Timing.TriggerDelayTime=0.02
                $motionRows += [pscustomobject]@{Slide=$slide.SlideIndex;Name='Key data';Effect='Ascend';Duration=0.45;Trigger=3}
            }
        }
        $slide.SlideShowTransition.AdvanceOnClick = -1
        $slide.SlideShowTransition.AdvanceOnTime = 0
    }
    # Native Office creates valid embedded font records and font binaries.
    $deck.SaveAs($outputDeck,24,-1)
    foreach ($slide in $deck.Slides) {
        $slide.Export((Join-Path $buildDir ('office-' + $slide.SlideIndex + '.png')),'PNG',1280,720)
    }
    $motionRows | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $buildDir 'office-motion.json') -Encoding UTF8
    Write-Output ('Saved ' + $outputDeck)
    Write-Output ('Slides: ' + $deck.Slides.Count + '; animated elements: ' + $motionRows.Count)
} finally {
    if ($null -ne $deck) { $deck.Close() }
    [void][System.Runtime.InteropServices.Marshal]::ReleaseComObject($app)
}
