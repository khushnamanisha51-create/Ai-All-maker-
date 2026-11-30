package com.example.data.ai

object ProjectTemplates {

    fun buildWebsiteHtml(
        projectName: String,
        description: String,
        accentHex: String = "#4F46E5",
        darkMode: Boolean = true,
        extraFeatures: List<String> = emptyList()
    ): String {
        val safeName = escapeHtml(projectName)
        val safeDesc = escapeHtml(description)
        val lower = description.lowercase()
        val bg = if (darkMode) "#0B1120" else "#F8FAFC"
        val card = if (darkMode) "#111827" else "#FFFFFF"
        val text = if (darkMode) "#F8FAFC" else "#0F172A"
        val muted = if (darkMode) "#94A3B8" else "#475569"
        val border = if (darkMode) "#1E293B" else "#E2E8F0"

        val isShop = lower.contains("shop") || lower.contains("store") || lower.contains("ecommerce") || lower.contains("cart") || lower.contains("दुकान")
        val isTodo = lower.contains("todo") || lower.contains("task") || lower.contains("note") || lower.contains("लिस्ट")

        val interactiveSection = when {
            isShop -> """
                <section class="card">
                  <div class="row-between">
                    <h2>Featured Catalog</h2>
                    <span class="pill" id="cartBadge">Cart: 0</span>
                  </div>
                  <div class="grid">
                    <div class="item">
                      <h3>Starter Kit</h3>
                      <p class="muted">$29 — Ready to ship</p>
                      <button onclick="addToCart('Starter Kit', 29)">Add to Cart</button>
                    </div>
                    <div class="item">
                      <h3>Pro Bundle</h3>
                      <p class="muted">$59 — Most popular</p>
                      <button onclick="addToCart('Pro Bundle', 59)">Add to Cart</button>
                    </div>
                  </div>
                  <p id="cartTotal" class="status">Total: $0</p>
                </section>
            """.trimIndent()
            isTodo -> """
                <section class="card">
                  <h2>Interactive Task Board</h2>
                  <div class="input-row">
                    <input id="taskInput" type="text" placeholder="Add a new item..." />
                    <button onclick="addTask()">Add</button>
                  </div>
                  <ul id="taskList" class="task-list">
                    <li onclick="toggleTask(this)">Launch $safeName prototype</li>
                    <li onclick="toggleTask(this)">Customize theme & features</li>
                  </ul>
                </section>
            """.trimIndent()
            else -> """
                <section class="card">
                  <h2>Interactive Highlights</h2>
                  <div class="grid">
                    <div class="item">
                      <h3>Fast & Responsive</h3>
                      <p class="muted">Tailored layout generated from your idea.</p>
                      <button onclick="showToast('Explored Fast & Responsive!')">Explore</button>
                    </div>
                    <div class="item">
                      <h3>Live Contact Form</h3>
                      <p class="muted">Test interactive submissions right here.</p>
                      <button onclick="showToast('Demo action triggered!')">Test Action</button>
                    </div>
                  </div>
                  <div class="input-row" style="margin-top:14px;">
                    <input id="msgInput" type="text" placeholder="Type a quick message..." />
                    <button onclick="submitMsg()">Send</button>
                  </div>
                  <p id="toastBox" class="status"></p>
                </section>
            """.trimIndent()
        }

        val updatesHtml = if (extraFeatures.isEmpty()) "" else {
            val items = extraFeatures.joinToString("\n") { feat ->
                "<li>${escapeHtml(feat)}</li>"
            }
            """
            <section class="card">
              <h2>Applied Updates</h2>
              <ul class="task-list">$items</ul>
            </section>
            """.trimIndent()
        }

        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>$safeName</title>
<style>
  :root { --accent: $accentHex; --bg: $bg; --card: $card; --text: $text; --muted: $muted; --border: $border; }
  * { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; }
  body { margin: 0; background: var(--bg); color: var(--text); padding: 16px; line-height: 1.5; }
  .banner { background: linear-gradient(135deg, var(--accent), #06B6D4); padding: 24px; border-radius: 20px; color: #fff; margin-bottom: 16px; }
  .badge { display: inline-block; font-size: 11px; font-weight: 700; padding: 4px 10px; border-radius: 999px; background: rgba(255,255,255,0.2); margin-bottom: 8px; }
  h1 { margin: 0 0 8px 0; font-size: 24px; }
  h2 { margin: 0 0 12px 0; font-size: 18px; }
  h3 { margin: 0 0 4px 0; font-size: 15px; }
  .muted { color: var(--muted); font-size: 13px; margin: 0 0 10px 0; }
  .card { background: var(--card); border: 1px solid var(--border); border-radius: 18px; padding: 16px; margin-bottom: 14px; }
  .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); gap: 12px; }
  .item { background: rgba(128,128,128,0.08); border-radius: 14px; padding: 12px; }
  .row-between { display: flex; justify-content: space-between; align-items: center; }
  .pill { background: var(--accent); color: #fff; padding: 4px 10px; border-radius: 999px; font-size: 12px; font-weight: 600; }
  button { background: var(--accent); color: #fff; border: none; border-radius: 10px; padding: 10px 14px; font-weight: 600; cursor: pointer; }
  button:active { transform: scale(0.97); }
  .input-row { display: flex; gap: 8px; }
  input { flex: 1; padding: 10px 12px; border-radius: 10px; border: 1px solid var(--border); background: var(--bg); color: var(--text); }
  .task-list { padding-left: 18px; margin: 12px 0 0 0; }
  .task-list li { padding: 6px 0; cursor: pointer; }
  .done { text-decoration: line-through; opacity: 0.6; }
  .status { margin-top: 10px; font-size: 13px; color: #22D3EE; font-weight: 600; min-height: 18px; }
  .sample-note { text-align: center; font-size: 11px; color: var(--muted); margin-top: 12px; }
</style>
</head>
<body>
  <header class="banner">
    <span class="badge">SAMPLE AI WEBSITE PREVIEW</span>
    <h1>$safeName</h1>
    <p style="margin:0;opacity:0.92;font-size:14px;">$safeDesc</p>
  </header>
  $interactiveSection
  $updatesHtml
  <p class="sample-note">Generated in Sample AI Mode • Enable Firebase for live Gemini AI generation</p>
<script>
  let cartCount = 0, cartSum = 0;
  function addToCart(name, price) {
    cartCount++; cartSum += price;
    document.getElementById('cartBadge').innerText = 'Cart: ' + cartCount;
    document.getElementById('cartTotal').innerText = 'Added ' + name + ' • Total: $' + cartSum;
  }
  function addTask() {
    const inp = document.getElementById('taskInput');
    if (!inp || !inp.value.trim()) return;
    const li = document.createElement('li');
    li.innerText = inp.value.trim();
    li.onclick = function() { toggleTask(li); };
    document.getElementById('taskList').appendChild(li);
    inp.value = '';
  }
  function toggleTask(el) { el.classList.toggle('done'); }
  function showToast(msg) {
    const box = document.getElementById('toastBox');
    if (box) box.innerText = msg;
  }
  function submitMsg() {
    const inp = document.getElementById('msgInput');
    if (!inp || !inp.value.trim()) return;
    showToast('Sent: "' + inp.value.trim() + '"');
    inp.value = '';
  }
</script>
</body>
</html>
        """.trimIndent()
    }

    fun buildGameHtml(
        projectName: String,
        description: String,
        accentHex: String = "#F97316",
        speedMultiplier: Double = 1.0,
        extraFeatures: List<String> = emptyList()
    ): String {
        val safeName = escapeHtml(projectName)
        val safeDesc = escapeHtml(description)
        val updatesNote = if (extraFeatures.isEmpty()) "Touch or tap left/right to steer" else escapeHtml(extraFeatures.last())

        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no" />
<title>$safeName</title>
<style>
  * { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif; user-select: none; }
  body { margin: 0; background: #090D16; color: #F8FAFC; display: flex; flex-direction: column; align-items: center; padding: 12px; }
  .hud { width: 100%; max-width: 420px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; background: #111827; padding: 10px 14px; border-radius: 14px; border: 1px solid #1E293B; }
  .title { font-weight: 700; font-size: 15px; color: $accentHex; }
  .score { font-weight: 700; font-size: 15px; color: #22D3EE; }
  canvas { background: radial-gradient(circle at top, #172554, #090D16); border-radius: 18px; border: 2px solid #1E293B; width: 100%; max-width: 420px; touch-action: none; }
  .controls { width: 100%; max-width: 420px; display: flex; gap: 10px; margin-top: 10px; }
  button { flex: 1; padding: 12px; border: none; border-radius: 12px; font-weight: 700; font-size: 15px; background: #1E293B; color: #F8FAFC; cursor: pointer; }
  button.primary { background: $accentHex; color: #fff; }
  .desc { max-width: 420px; font-size: 12px; color: #94A3B8; text-align: center; margin-top: 8px; }
</style>
</head>
<body>
  <div class="hud">
    <span class="title">$safeName</span>
    <span class="score" id="scoreLabel">Score: 0 | Best: 0</span>
  </div>
  <canvas id="game" width="360" height="420"></canvas>
  <div class="controls">
    <button onclick="moveLeft()">◀ Left</button>
    <button class="primary" onclick="restartGame()">Restart</button>
    <button onclick="moveRight()">Right ▶</button>
  </div>
  <p class="desc">$safeDesc • $updatesNote</p>
<script>
  const canvas = document.getElementById('game');
  const ctx = canvas.getContext('2d');
  let playerX = 180, score = 0, best = 0, gameOver = false;
  let stars = [], hazards = [];
  const speedScale = $speedMultiplier;

  function spawnEntities() {
    if (Math.random() < 0.06) {
      stars.push({ x: 20 + Math.random() * 320, y: -15, r: 10, vy: (2.6 + Math.random() * 1.4) * speedScale });
    }
    if (Math.random() < 0.035) {
      hazards.push({ x: 20 + Math.random() * 320, y: -15, r: 12, vy: (3.0 + Math.random() * 1.6) * speedScale });
    }
  }
  function moveLeft() { playerX = Math.max(24, playerX - 34); }
  function moveRight() { playerX = Math.min(336, playerX + 34); }
  function restartGame() {
    score = 0; gameOver = false; stars = []; hazards = []; playerX = 180; updateHud();
  }
  function updateHud() {
    if (score > best) best = score;
    document.getElementById('scoreLabel').innerText = 'Score: ' + score + ' | Best: ' + best;
  }
  canvas.addEventListener('pointermove', function(e) {
    const rect = canvas.getBoundingClientRect();
    const x = (e.clientX - rect.left) * (canvas.width / rect.width);
    playerX = Math.max(20, Math.min(340, x));
  });
  canvas.addEventListener('pointerdown', function(e) {
    if (gameOver) { restartGame(); return; }
    const rect = canvas.getBoundingClientRect();
    const x = (e.clientX - rect.left) * (canvas.width / rect.width);
    playerX = Math.max(20, Math.min(340, x));
  });

  function loop() {
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    if (!gameOver) {
      spawnEntities();
      for (let i = stars.length - 1; i >= 0; i--) {
        const s = stars[i];
        s.y += s.vy;
        ctx.fillStyle = '#22D3EE';
        ctx.beginPath(); ctx.arc(s.x, s.y, s.r, 0, Math.PI * 2); ctx.fill();
        if (Math.hypot(s.x - playerX, s.y - 376) < 26) {
          score += 10; stars.splice(i, 1); updateHud(); continue;
        }
        if (s.y > 440) stars.splice(i, 1);
      }
      for (let i = hazards.length - 1; i >= 0; i--) {
        const h = hazards[i];
        h.y += h.vy;
        ctx.fillStyle = '#EF4444';
        ctx.fillRect(h.x - 11, h.y - 11, 22, 22);
        if (Math.hypot(h.x - playerX, h.y - 376) < 24) {
          gameOver = true;
        }
        if (h.y > 440) hazards.splice(i, 1);
      }
      ctx.fillStyle = '$accentHex';
      ctx.beginPath();
      ctx.moveTo(playerX, 356);
      ctx.lineTo(playerX - 18, 392);
      ctx.lineTo(playerX + 18, 392);
      ctx.closePath();
      ctx.fill();
    } else {
      ctx.fillStyle = '#F8FAFC';
      ctx.font = 'bold 24px sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText('GAME OVER', 180, 195);
      ctx.font = '15px sans-serif';
      ctx.fillStyle = '#94A3B8';
      ctx.fillText('Tap Canvas or Restart to Play Again', 180, 226);
    }
    requestAnimationFrame(loop);
  }
  loop();
</script>
</body>
</html>
        """.trimIndent()
    }

    fun buildAndroidPreviewHtml(
        projectName: String,
        description: String,
        accentHex: String = "#10B981",
        extraFeatures: List<String> = emptyList()
    ): String {
        val safeName = escapeHtml(projectName)
        val safeDesc = escapeHtml(description)
        val featureChips = extraFeatures.joinToString("") {
            "<div class='chip'>+ ${escapeHtml(it)}</div>"
        }

        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>$safeName — Android Simulator</title>
<style>
  * { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; }
  body { margin: 0; background: #090D16; color: #F8FAFC; display: flex; justify-content: center; padding: 14px; }
  .phone { width: 100%; max-width: 360px; background: #111827; border: 3px solid #334155; border-radius: 30px; overflow: hidden; box-shadow: 0 20px 50px rgba(0,0,0,0.5); }
  .topbar { background: #0F172A; padding: 14px 18px; display: flex; justify-content: space-between; align-items: center; border-bottom: 1px solid #1E293B; }
  .topbar h1 { margin: 0; font-size: 17px; color: $accentHex; }
  .content { padding: 16px; min-height: 360px; }
  .hero { background: linear-gradient(135deg, $accentHex, #059669); padding: 16px; border-radius: 16px; margin-bottom: 14px; }
  .card { background: #1E293B; border-radius: 14px; padding: 12px; margin-bottom: 10px; display: flex; justify-content: space-between; align-items: center; }
  .btn { background: $accentHex; color: #022C22; border: none; border-radius: 10px; padding: 8px 12px; font-weight: 700; cursor: pointer; }
  .chip { display: inline-block; background: #064E3B; color: #6EE7B7; font-size: 11px; padding: 4px 10px; border-radius: 999px; margin: 4px 4px 0 0; }
  .fab-row { display: flex; gap: 8px; margin-top: 12px; }
  input { flex: 1; padding: 10px; border-radius: 10px; border: 1px solid #334155; background: #0F172A; color: #fff; }
  .nav { display: flex; justify-content: space-around; padding: 10px; background: #0F172A; border-top: 1px solid #1E293B; font-size: 12px; color: #94A3B8; }
</style>
</head>
<body>
  <div class="phone">
    <div class="topbar">
      <h1>$safeName</h1>
      <span style="font-size:11px;color:#94A3B8;">Android M3</span>
    </div>
    <div class="content">
      <div class="hero">
        <div style="font-size:11px;font-weight:700;opacity:0.9;">SAMPLE COMPOSE APP PREVIEW</div>
        <div style="font-size:14px;margin-top:4px;">$safeDesc</div>
      </div>
      <div id="items">
        <div class="card">
          <span>Primary Feature Module</span>
          <button class="btn" onclick="this.innerText = this.innerText === 'Active' ? 'Enable' : 'Active'">Active</button>
        </div>
        <div class="card">
          <span>Smart Offline Cache</span>
          <button class="btn" onclick="this.innerText = this.innerText === 'Active' ? 'Enable' : 'Active'">Active</button>
        </div>
      </div>
      <div>$featureChips</div>
      <div class="fab-row">
        <input id="newFeat" placeholder="Test adding item..." />
        <button class="btn" onclick="addItem()">+ Add</button>
      </div>
    </div>
    <div class="nav">
      <span>● Home</span>
      <span>◎ Features</span>
      <span>⚙ Settings</span>
    </div>
  </div>
<script>
  function addItem() {
    const inp = document.getElementById('newFeat');
    if (!inp.value.trim()) return;
    const div = document.createElement('div');
    div.className = 'card';
    div.innerHTML = '<span>' + inp.value.replace(/</g, '&lt;') + '</span><button class="btn" onclick="this.innerText=this.innerText===\'Active\'?\'Enable\':\'Active\'">Active</button>';
    document.getElementById('items').appendChild(div);
    inp.value = '';
  }
</script>
</body>
</html>
        """.trimIndent()
    }

    fun buildAndroidKotlinCode(
        projectName: String,
        description: String,
        extraFeatures: List<String> = emptyList()
    ): String {
        val cleanName = projectName.replace("\"", "'")
        val cleanDesc = description.replace("\"", "'")
        val featureListCode = (listOf("Primary Feature Module", "Smart Offline Cache") + extraFeatures)
            .joinToString(",\n        ") { "\"${it.replace("\"", "'")}\"" }

        return """
package com.example.generated

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Sample Generated Android Compose App (Enable Firebase in AI All Maker for live Gemini AI)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                GeneratedAppScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneratedAppScreen() {
    val modules = remember {
        mutableStateListOf(
            $featureListCode
        )
    }
    var newEntry by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("$cleanName") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("$cleanName", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text("$cleanDesc", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newEntry,
                    onValueChange = { newEntry = it },
                    label = { Text("Add item") },
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    if (newEntry.isNotBlank()) {
                        modules.add(newEntry.trim())
                        newEntry = ""
                    }
                }) {
                    Text("Add")
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(modules) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = item,
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
    }
}
        """.trimIndent()
    }

    private fun escapeHtml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
