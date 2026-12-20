import pathlib, re
ROOT = pathlib.Path('app/src/main/java/com/example')
def read(p):
    f = ROOT / p
    return f, f.read_text()
def rep(p, old, new):
    f, s = read(p)
    n = s.count(old)
    print(p, old[:80], '->', n)
    if n: f.write_text(s.replace(old, new))
    return n
def sub(p, pattern, repl, flags=0):
    f, s = read(p)
    s2, n = re.subn(pattern, lambda m: repl, s, flags=flags)
    print(p, pattern[:80], '->', n)
    if n: f.write_text(s2)
    return n

# Repository privacy, exact lines
rep('data/GameRepository.kt', '"bodyPhotoBase64" to base64,', '"bodyPhotoBase64" to hideFaceInBodyPhoto(base64),')
rep('data/GameRepository.kt', 'facePhotoBase64 = base64', 'facePhotoBase64 = ""')
rep('data/GameRepository.kt', '"facePhotoBase64" to profile.facePhotoBase64.takeIf { it.length < 700_000 }.orEmpty(),', '"facePhotoBase64" to "",')
rep('data/GameRepository.kt', '"bodyPhotoBase64" to profile.bodyPhotoBase64.takeIf { it.length < 700_000 }.orEmpty(),', '"bodyPhotoBase64" to hideFaceInBodyPhoto(profile.bodyPhotoBase64.takeIf { it.length < 700_000 }.orEmpty()),')
rep('data/GameRepository.kt', '"facePhotoBase64" to state.facePhotoBase64,', '"facePhotoBase64" to "",')
rep('data/GameRepository.kt', '"bodyPhotoBase64" to state.bodyPhotoBase64,', '"bodyPhotoBase64" to hideFaceInBodyPhoto(state.bodyPhotoBase64),')

# Lobby: face-hidden body image + HP + identification
f, s = read('ui/screens/MultiplayerLobbyScreen.kt')
s = s.replace('val faceBmp = remember(player?.facePhotoBase64) { ImageUtils.decodeBase64ToImageBitmap(player?.facePhotoBase64.orEmpty()) }',
              'val faceBmp = remember(player?.bodyPhotoBase64) { ImageUtils.decodeBase64ToImageBitmap(hideFaceInBodyPhoto(player?.bodyPhotoBase64.orEmpty())) }')
if 'HP ${player' not in s:
    hp = '''                                Text(
                                    text = "HP ${player.hp} • ID ${bodySignature(player.bodyPhotoBase64).hashCode().toString().takeLast(4)}",
                                    color = if (player.hp > 35) Color(0xFF69F0AE) else Color(0xFFFF5252),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                LinearProgressIndicator(
                                    progress = { (player.hp.coerceIn(0, 100)) / 100f },
                                    modifier = Modifier.fillMaxWidth(0.72f).height(5.dp),
                                    color = if (player.hp > 35) Color(0xFF69F0AE) else Color(0xFFFF5252),
                                    trackColor = Color.DarkGray
                                )
'''
    anchor = 'fontSize = 11.sp,\n                                    color = Color.Gray\n                                )'
    if anchor in s:
        s = s.replace(anchor, anchor + '\n' + hp, 1)
        print('lobby HP inserted')
    else:
        print('lobby HP anchor missing')
f.write_text(s)

# Leaderboard: never show face; body face-hidden or placeholder via existing avatar
sub('ui/screens/LeaderboardScreen.kt', r'decodeBase64ToImageBitmap\(entry\.facePhotoBase64\)', 'decodeBase64ToImageBitmap(hideFaceInBodyPhoto(entry.bodyPhotoBase64))')
sub('ui/screens/LeaderboardScreen.kt', r'entry\.facePhotoBase64', 'hideFaceInBodyPhoto(entry.bodyPhotoBase64)')

# Settings publishing panel lock, exact names
f, s = read('ui/screens/SettingsScreen.kt')
if 'publishUnlocked' not in s:
    state = '''    var publishCode by remember { mutableStateOf("") }
    var publishUnlocked by remember { mutableStateOf(false) }
    var publishCodeError by remember { mutableStateOf(false) }
'''
    anchor = '    var pubNote by remember { mutableStateOf("") }\n'
    if anchor in s:
        s = s.replace(anchor, anchor + state, 1)
        print('publish state inserted')
    s = s.replace('if (isAdminOwner) {', 'if (isAdminOwner && publishUnlocked) {', 1)
    lock = '''            if (isAdminOwner && !publishUnlocked) {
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
                                if (hex == "eac64e8d6c2b21d16a02082b779f8f47b5a9d14c9c900cbdf36f1b0a2b16d0ef") publishUnlocked = true else publishCodeError = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Unlock publishing panel") }
                    }
                }
            }
'''
    idx = s.find('if (isAdminOwner && publishUnlocked) {')
    if idx >= 0:
        s = s[:idx] + lock + s[idx:]
        print('publish lock inserted')
    f.write_text(s)

# Maps: original additions to MapPreset enum
f, s = read('game/MapPresets.kt')
print('MapPresets head:', s[:500])
if 'AURORA_DUNES' not in s:
    # insert before enum closing: last entry line ending with ; or before '}' of enum
    m = re.search(r'(enum class MapPreset[^}]*?)(\n})', s, flags=re.S)
    if m:
        body = m.group(1)
        # copy constructor shape from last entry
        entries = [ln for ln in body.splitlines() if '(' in ln and '"' in ln]
        print('map entries sample', entries[-2:] if entries else [])

# Missions: original additions on Home
f, s = read('ui/screens/HomeScreen.kt')
if 'Aurora Patrol' not in s:
    anchor = 'MissionPill("Neon Siege"'
    idx = s.find(anchor)
    print('mission anchor', idx, s[idx:idx+220] if idx >= 0 else '')

# Version bump
p = pathlib.Path('app/build.gradle.kts')
s = p.read_text()
s = s.replace('versionCode = 2', 'versionCode = 3').replace('versionName = "1.1.0"', 'versionName = "1.2.0"')
p.write_text(s)
print('version bumped')
print('patch3 done')
