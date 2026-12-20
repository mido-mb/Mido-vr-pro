import pathlib, re
ROOT = pathlib.Path('app/src/main/java/com/example')
def read(p):
    f = ROOT / p
    return f, f.read_text()
def rep(p, old, new):
    f, s = read(p)
    n = s.count(old)
    print(p, old[:70], '->', n)
    if n: f.write_text(s.replace(old, new))
    return n
def sub(p, pattern, repl, flags=0):
    f, s = read(p)
    s2, n = re.subn(pattern, lambda m: repl, s, flags=flags)
    print(p, pattern[:70], '->', n)
    if n: f.write_text(s2)
    return n
def ensure_import(p, imp):
    f, s = read(p)
    if imp not in s:
        s = s.replace('package com.example', 'package com.example', 1)
        lines = s.splitlines(True)
        last = 0
        for i, line in enumerate(lines):
            if line.startswith('import '): last = i
        lines.insert(last + 1, imp + '\n')
        f.write_text(''.join(lines))
        print(p, 'import', imp)

# Repository privacy: exact lines seen in code
rep('data/GameRepository.kt', '"facePhotoBase64" to (state.facePhotoBase64 ?: ""),', '"facePhotoBase64" to "",')
rep('data/GameRepository.kt', '"bodyPhotoBase64" to (state.bodyPhotoBase64 ?: ""),', '"bodyPhotoBase64" to hideFaceInBodyPhoto(state.bodyPhotoBase64 ?: ""),')
sub('data/GameRepository.kt', r'facePhotoBase64\s*=\s*profile\.facePhotoBase64', 'facePhotoBase64 = ""')
sub('data/GameRepository.kt', r'bodyPhotoBase64\s*=\s*profile\.bodyPhotoBase64', 'bodyPhotoBase64 = hideFaceInBodyPhoto(profile.bodyPhotoBase64)')

# Bullet projectile to exact crosshair, inserted before vignette comment
f, s = read('ui/components/WeaponOverlay.kt')
if 'exactCrosshair' not in s:
    bullet = '''        if (tracerAlpha > 0.01f) {
            // Bullet head travels muzzle -> exact crosshair centre, no spread.
            val bulletStart = Offset(weaponOrigin.x - 235f, weaponOrigin.y - 215f)
            val exactCrosshair = Offset(cx, cy)
            val bulletProgress = ((1f - tracerAlpha) * 2.2f).coerceIn(0f, 1f)
            val bulletHead = Offset(
                bulletStart.x + (exactCrosshair.x - bulletStart.x) * bulletProgress,
                bulletStart.y + (exactCrosshair.y - bulletStart.y) * bulletProgress
            )
            val trailProgress = maxOf(0f, bulletProgress - 0.22f)
            val trailStart = Offset(
                bulletStart.x + (exactCrosshair.x - bulletStart.x) * trailProgress,
                bulletStart.y + (exactCrosshair.y - bulletStart.y) * trailProgress
            )
            drawLine(weapon.muzzleColor.copy(alpha = 0.95f), trailStart, bulletHead, strokeWidth = 7f, cap = StrokeCap.Round)
            drawCircle(Color.White, radius = 7f, center = bulletHead)
            drawCircle(weapon.muzzleColor, radius = 11f, center = bulletHead, alpha = 0.55f)
            if (bulletProgress > 0.92f) {
                drawCircle(weapon.muzzleColor, radius = 16f, center = exactCrosshair, style = Stroke(width = 3f))
            }
        }

'''
    marker = '        // Sniper / ADS tactical optic vignette'
    if marker in s:
        s = s.replace(marker, bullet + marker, 1)
        f.write_text(s)
        print('bullet inserted')
    else:
        print('vignette marker missing')

# Face hiding in other-player displays: decode face-hidden body instead of face
for p in ['ui/screens/MultiplayerLobbyScreen.kt', 'ui/screens/PvpArenaScreen.kt', 'ui/screens/LeaderboardScreen.kt']:
    ensure_import(p, 'import com.example.data.hideFaceInBodyPhoto')
    ensure_import(p, 'import com.example.data.bodySignature')
    sub(p, r'remember\(player\?\.facePhotoBase64\)\s*\{\s*ImageUtils\.decodeBase64ToImageBitmap\(player\?\.facePhotoBase64\.orEmpty\(\)\)\s*\}', 'remember(player?.bodyPhotoBase64) { ImageUtils.decodeBase64ToImageBitmap(hideFaceInBodyPhoto(player?.bodyPhotoBase64.orEmpty())) }')
    sub(p, r'decodeBase64ToImageBitmap\((\w+)\.facePhotoBase64\)', 'decodeBase64ToImageBitmap(hideFaceInBodyPhoto(\\1.bodyPhotoBase64))')
    sub(p, r'decodeBase64ToImageBitmap\((\w+)\?\.facePhotoBase64\.orEmpty\(\)\)', 'decodeBase64ToImageBitmap(hideFaceInBodyPhoto(\\1?.bodyPhotoBase64.orEmpty()))')

# Lobby: show each player HP + body-signature identification under status text
f, s = read('ui/screens/MultiplayerLobbyScreen.kt')
if 'HP ${player' not in s and 'player?.hp' not in s:
    # Insert HP after the host/ready Text block if present, else after player name text
    hp = '''
                                Text(
                                    text = "HP ${player?.hp ?: 100} • ID ${bodySignature(player?.bodyPhotoBase64.orEmpty()).hashCode().toString().takeLast(4)}",
                                    color = if ((player?.hp ?: 100) > 35) Color(0xFF69F0AE) else Color(0xFFFF5252),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                LinearProgressIndicator(
                                    progress = { ((player?.hp ?: 100).coerceIn(0, 100)) / 100f },
                                    modifier = Modifier.fillMaxWidth(0.72f).height(5.dp),
                                    color = if ((player?.hp ?: 100) > 35) Color(0xFF69F0AE) else Color(0xFFFF5252),
                                    trackColor = Color.DarkGray
                                )'''
    # place after first occurrence of isHost text closing: use ready/host string anchor
    anchor = '"● READY"'
    idx = s.find(anchor)
    print('lobby hp anchor', idx)
    if idx >= 0:
        end = s.find('\n', s.find(')', idx))
        # find end of that Text composable: next line with only closing paren indent
        m = re.search(r'\n(\s*)\)\n', s[idx:])
        if m:
            pos = idx + m.end()
            s = s[:pos] + hp + '\n' + s[pos:]
            f.write_text(s)
            print('lobby HP inserted')

# Settings: body scan saved face-hidden; publishing panel code lock (hash only)
ensure_import('ui/screens/SettingsScreen.kt', 'import com.example.data.hideFaceInBodyPhoto')
ensure_import('ui/screens/SettingsScreen.kt', 'import java.security.MessageDigest')
ensure_import('ui/screens/SettingsScreen.kt', 'import androidx.compose.ui.text.input.PasswordVisualTransformation')
ensure_import('ui/screens/SettingsScreen.kt', 'import androidx.compose.foundation.text.KeyboardOptions')
ensure_import('ui/screens/SettingsScreen.kt', 'import androidx.compose.ui.text.input.KeyboardType')
sub('ui/screens/SettingsScreen.kt', r'bodyPhotoBase64\s*=\s*base64', 'bodyPhotoBase64 = hideFaceInBodyPhoto(base64)')
sub('ui/screens/SettingsScreen.kt', r'bodyPhotoBase64\s*=\s*capturedBase64', 'bodyPhotoBase64 = hideFaceInBodyPhoto(capturedBase64)')
f, s = read('ui/screens/SettingsScreen.kt')
if 'publishUnlocked' not in s:
    # state vars after publishNote state if found, else after first remember mutableStateOf
    state = '''    var publishCode by remember { mutableStateOf("") }
    var publishUnlocked by remember { mutableStateOf(false) }
    var publishCodeError by remember { mutableStateOf(false) }
'''
    m = re.search(r'(var publishNote[^\n]*\n)', s)
    if m:
        s = s[:m.end()] + state + s[m.end():]
        print('publish state inserted')
    # gate: wrap panel visibility condition
    s = s.replace('if (isOwner) {', 'if (isOwner && publishUnlocked) {', 1)
    # insert lock card before gated panel: find the gated if and prepend lock UI
    lock = '''    if (isOwner && !publishUnlocked) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1F2E)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Owner Publishing Panel", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Locked. Enter the owner code to publish updates.", color = Color.LightGray, fontSize = 12.sp)
                OutlinedTextField(
                    value = publishCode,
                    onValueChange = { publishCode = it.filter { c -> c.isDigit() }; publishCodeError = false },
                    label = { Text("Owner code") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = publishCodeError,
                    modifier = Modifier.fillMaxWidth()
                )
                if (publishCodeError) Text("Incorrect code.", color = Color(0xFFFF5252), fontSize = 12.sp)
                Button(
                    onClick = {
                        val digest = MessageDigest.getInstance("SHA-256").digest(publishCode.toByteArray())
                        val hex = digest.joinToString("") { "%02x".format(it) }
                        if (hex == "eac64e8d6c2b21d16a02082b779f8f47b5a9d14c9c900cbdf36f1b0a2b16d0ef") {
                            publishUnlocked = true
                        } else {
                            publishCodeError = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Unlock publishing panel") }
            }
        }
    }
'''
    idx = s.find('if (isOwner && publishUnlocked) {')
    if idx >= 0:
        s = s[:idx] + lock + s[idx:]
        print('publish lock inserted')
    f.write_text(s)

# Additions: original weapons, maps, missions, shields (data only, same UI shape)
f, s = read('game/Weapons.kt')
if 'aurora_pulse' not in s:
    add = '''    WeaponSpec("aurora_pulse", "Aurora Pulse", "Original energy carbine with a bright exact-crosshair tracer.", 34, 650, 28, 0.12f, Color(0xFF69F0AE), 2400, "Energy"),
    WeaponSpec("dune_viper", "Dune Viper", "Original precision rifle for long sight lines.", 72, 1100, 8, 0.30f, Color(0xFFFFD54F), 3600, "Precision"),
    WeaponSpec("harbor_wave", "Harbor Wave", "Original close-range scatter blaster.", 18, 520, 18, 0.08f, Color(0xFF40C4FF), 1900, "Scatter"),
'''
    # insert before closing paren of weapons list: last occurrence of '\n)' before end
    pos = s.rfind('\n)')
    if pos >= 0:
        s = s[:pos] + '\n' + add + s[pos:]
        f.write_text(s)
        print('weapons added')

# Shield additions as original catalog data in Weapons.kt
f, s = read('game/Weapons.kt')
if 'ShieldSpec' not in s:
    s += '''

data class ShieldSpec(val id: String, val name: String, val description: String, val capacity: Int, val rechargePerSecond: Int, val color: Color, val price: Int)

val shieldCatalog: List<ShieldSpec> = listOf(
    ShieldSpec("aegis_bloom", "Aegis Bloom", "Original balanced energy shield.", 60, 8, Color(0xFF69F0AE), 1200),
    ShieldSpec("solar_ward", "Solar Ward", "Original high-capacity shield with slower recharge.", 100, 5, Color(0xFFFFD54F), 2200),
    ShieldSpec("tide_guard", "Tide Guard", "Original fast-recharge shield for mobile play.", 45, 14, Color(0xFF40C4FF), 1600)
)
'''
    f.write_text(s)
    print('shields added')

print('patch2 done')
