$ErrorActionPreference = 'Stop'
$root = Join-Path $PSScriptRoot '../../src/main/resources/assets/naruto_shinobi_nations'
$geo = Get-Content (Join-Path $root 'geo/hand_seals.geo.json') -Raw | ConvertFrom-Json
$anim = Get-Content (Join-Path $root 'animations/hand_seals.animation.json') -Raw | ConvertFrom-Json
$project = Get-Content (Join-Path $PSScriptRoot 'hand_seals.bbmodel') -Raw | ConvertFrom-Json
$bones = $geo.'minecraft:geometry'[0].bones
$names = @($bones.name)
if (($names | Select-Object -Unique).Count -ne $names.Count) { throw 'Duplicate bones' }
foreach ($bone in $bones) {
    if ($bone.parent -and $bone.parent -notin $names) { throw "Missing parent: $($bone.name)" }
    foreach ($cube in $bone.cubes) {
        if (@($cube.size | Where-Object { $_ -le 0 }).Count) { throw 'Degenerate cube' }
    }
}
foreach ($side in @('right','left')) {
    foreach ($finger in @('thumb','index','middle')) {
        $bone = $bones | Where-Object name -eq "${side}_${finger}"
        if (!$bone -or $bone.parent -ne "${side}_palm" -or @($bone.cubes).Count -ne 1) {
            throw 'Each hand must have three straight single-cube fingers attached directly to its palm'
        }
    }
}
if (@($names | Where-Object { $_ -match 'proximal|distal|ring|little' }).Count) { throw 'Articulated or extra fingers remain' }
if ($names.Count -ne 10) { throw 'Expected two arms, two palms and six straight fingers' }
$ids = 'rat','ox','tiger','hare','dragon','snake','horse','ram','monkey','bird','dog','boar','clone','palms','one_hand','mind_transfer'
$signatures = @()
$groups = @{}
foreach ($group in $project.groups) { $groups[$group.uuid] = $group }
function Read-Groups($nodes) {
    foreach ($node in $nodes) {
        if ($node -is [string]) { continue }
        if (!$groups.ContainsKey($node.uuid)) { $groups[$node.uuid] = $node }
        Read-Groups $node.children
    }
}
Read-Groups $project.outliner
foreach ($bone in $bones) {
    if (!$bone.cubes) { continue }
    $element = $project.elements | Where-Object name -eq "$($bone.name)_cube"
    if (!$element) { throw "Missing editable cube: $($bone.name)" }
    for ($axis = 0; $axis -lt 3; $axis++) {
        if ([math]::Abs($element.from[$axis] - $bone.cubes[0].origin[$axis]) -gt 0.00001 -or
            [math]::Abs(($element.to[$axis] - $element.from[$axis]) - $bone.cubes[0].size[$axis]) -gt 0.00001) {
            throw "Editable/exported geometry drift: $($bone.name)"
        }
    }
}
foreach ($id in $ids) {
    $pose = $anim.animations."animation.hand_seals.$id"
    if (!$pose) { throw "Missing pose $id" }
    if (@($pose.bones.PSObject.Properties).Count -ne $names.Count) { throw "Incomplete pose $id" }
    $signatures += ($pose.bones | ConvertTo-Json -Depth 30 -Compress)
    foreach ($entry in $pose.bones.PSObject.Properties) {
        if ($entry.Name -notin $names) { throw "Unresolved animation bone $($entry.Name)" }
        foreach ($value in $entry.Value.rotation) {
            if ([double]::IsNaN([double]$value) -or [double]::IsInfinity([double]$value)) { throw 'Nonfinite rotation' }
        }
    }
    $editable = $project.animations | Where-Object name -eq "animation.hand_seals.$id"
    if (!$editable) { throw "Editable pose missing: $id" }
    foreach ($animator in $editable.animators.PSObject.Properties) {
        $group = $groups[$animator.Name]
        if (!$group) { throw 'Editable animator references missing group' }
        $expected = $pose.bones.($group.name).rotation
        if (!$expected) { throw "Missing exported rotation: $id/$($group.name)" }
        $key = $animator.Value.keyframes[0].data_points[0]
        # Blockbench editor rotations use the opposite X/Y signs to Bedrock exports.
        $actual = @(-[double]$key.x, -[double]$key.y, [double]$key.z)
        for ($i = 0; $i -lt 3; $i++) {
            if ($actual[$i] -ne $expected[$i]) { throw "Editable/exported pose drift: $id/$($group.name)" }
        }
    }
}
if (($signatures | Select-Object -Unique).Count -ne 16) { throw 'Duplicate seal poses' }
if ($project.animations.Count -ne 16) { throw 'Editable animation count mismatch' }
if ($project.elements.Count -ne 8) { throw 'Expected two palms and six one-piece fingers in editable project' }
Write-Output "PASS: $($names.Count) bones, six straight single-piece fingers, 16 distinct seal poses, editable project present."
