package com.alpha.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

private val AlphaBg = Color(0xFF09070F)
private val AlphaPanel = Color(0xFF171222)
private val AlphaPurple = Color(0xFF9B55F5)
private val AlphaText = Color(0xFFF8F5FF)
private val AlphaMuted = Color(0xFFAAA1B8)

private data class RoomCategory(val name: String, val color: String) {
    val tint: Color get() = runCatching { Color(android.graphics.Color.parseColor(color)) }.getOrDefault(AlphaPurple)
}
private val roomCategories = listOf(
    RoomCategory("Sohbet", "#8B5CF6"),
    RoomCategory("Ortaya Karışık", "#E879F9"),
    RoomCategory("Şarkı Söyle", "#F472B6"),
    RoomCategory("Oyun", "#60A5FA"),
    RoomCategory("Dertleşme", "#34D399"),
    RoomCategory("Flört", "#FB7185"),
    RoomCategory("Gece Muhabbeti", "#F59E0B")
)
private data class AlphaRoom(
    val id: String, val name: String, val category: String, val color: String,
    val type: String, val capacity: Int, val members: List<String>, val ownerId: String
) {
    val tint: Color get() = runCatching { Color(android.graphics.Color.parseColor(color)) }.getOrDefault(AlphaPurple)
    val isSpecial: Boolean get() = type == "special"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AlphaTheme { AlphaRoot() } }
    }
}

@Composable
private fun AlphaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(primary = AlphaPurple, background = AlphaBg, surface = AlphaPanel), content = content)
}

@Composable
private fun AlphaRoot() {
    val auth = remember { FirebaseAuth.getInstance() }
    var user by remember { mutableStateOf(auth.currentUser) }
    var authListener by remember { mutableStateOf<com.google.firebase.auth.FirebaseAuth.AuthStateListener?>(null) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { user = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    Surface(Modifier.fillMaxSize(), color = AlphaBg) {
        if (user == null) AuthPage(onAuth = { email, password, create, done ->
            val task = if (create) auth.createUserWithEmailAndPassword(email, password) else auth.signInWithEmailAndPassword(email, password)
            task.addOnCompleteListener { result -> done(result.exception?.localizedMessage) }
        }) else AlphaAppShell(user!!.uid, user!!.email ?: "ALPHA Kullanıcısı", onSignOut = { auth.signOut() })
    }
}

@Composable
private fun AuthPage(onAuth: (String, String, Boolean, (String?) -> Unit) -> Unit) {
    var create by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("ALPHA", color = AlphaPurple, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
        Text("Gerçek insanlarla, gerçek sohbet.", color = AlphaMuted)
        Spacer(Modifier.height(28.dp))
        Text(if (create) "Hesap oluştur" else "Giriş yap", color = AlphaText, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(email, { email = it }, label = { Text("E-posta") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(password, { password = it }, label = { Text("Şifre (en az 6 karakter)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
        if (error.isNotBlank()) Text(error, color = Color(0xFFFF7777), fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        Button(onClick = {
            error = ""
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() || password.length < 6) {
                error = "Geçerli e-posta ve en az 6 karakterli şifre gir."
            } else {
                busy = true
                onAuth(email.trim(), password, create) { message -> busy = false; error = message ?: "" }
            }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Bekle..." else if (create) "Kayıt ol" else "Giriş yap") }
        TextButton(onClick = { create = !create; error = "" }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(if (create) "Zaten hesabın var mı? Giriş yap" else "Hesabın yok mu? Kayıt ol")
        }
    }
}

@Composable
private fun RoomsHome(uid: String, displayName: String, onSignOut: () -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    var rooms by remember { mutableStateOf<List<AlphaRoom>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<AlphaRoom?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var specialTab by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    DisposableEffect(db) {
        var registration: ListenerRegistration? = null
        registration = db.collection("rooms").whereEqualTo("isActive", true)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, exception ->
                loading = false
                if (exception != null) error = exception.localizedMessage ?: "Odalar yüklenemedi."
                else rooms = snapshot?.documents?.mapNotNull { doc ->
                    val d = doc.data ?: return@mapNotNull null
                    AlphaRoom(
                        doc.id, d["name"] as? String ?: "Sohbet",
                        d["category"] as? String ?: "Sohbet", d["color"] as? String ?: "#8B5CF6",
                        d["type"] as? String ?: "normal", (d["capacity"] as? Number)?.toInt() ?: 4,
                        (d["memberIds"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                        d["ownerId"] as? String ?: ""
                    )
                } ?: emptyList()
            }
        onDispose { registration?.remove() }
    }

    if (selected != null) {
        RoomDetail(selected!!, uid, displayName, onBack = { selected = null }, onError = { error = it })
        return
    }

    Scaffold(
        containerColor = AlphaBg,
        floatingActionButtonPosition = FabPosition.Start,
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }, containerColor = AlphaPurple, contentColor = Color.White) {
                Icon(Icons.Default.Add, contentDescription = "Oda oluştur")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ALPHA", color = AlphaPurple, fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                    Text("Merhaba, ${displayName.substringBefore("@")}", color = AlphaMuted, fontSize = 12.sp)
                }
                IconButton(onClick = onSignOut) { Icon(Icons.Default.Person, contentDescription = "Çıkış yap", tint = AlphaMuted) }
            }
            Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth().background(AlphaPanel, RoundedCornerShape(14.dp)).padding(4.dp)) {
                listOf("Odalar", "Özel Odalar").forEachIndexed { index, label ->
                    val active = specialTab == (index == 1)
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (active) AlphaPurple else Color.Transparent).clickable { specialTab = index == 1 }.padding(12.dp), contentAlignment = Alignment.Center) {
                        Text(label, color = AlphaText, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Text(if (specialTab) "Kullanıcıların oluşturduğu özel odalar" else "Topluluğa açık canlı odalar", color = AlphaMuted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp))
            if (error.isNotBlank()) Text(error, color = Color(0xFFFF7777), modifier = Modifier.padding(horizontal = 18.dp))
            val visibleRooms = rooms.filter { it.isSpecial == specialTab }
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = AlphaPurple) }
                visibleRooms.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Groups, null, tint = AlphaPurple, modifier = Modifier.size(52.dp))
                        Text("Henüz oda yok", color = AlphaText, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("+ düğmesine basarak ilk odayı oluştur.", color = AlphaMuted, fontSize = 12.sp)
                    }
                }
                else -> LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(visibleRooms, key = { it.id }) { room ->
                        RoomCard(room) { selected = room }
                    }
                }
            }
        }
    }

    if (showCreate) CreateRoomDialog(
        special = specialTab, uid = uid, ownerName = displayName, db = db,
        onDismiss = { showCreate = false },
        onCreated = { showCreate = false; selected = it },
        onError = { error = it }
    )
}

@Composable
private fun RoomCard(room: AlphaRoom, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(AlphaPanel).clickable(onClick = onClick).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(58.dp).background(room.tint, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Mic, null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(room.name, color = AlphaText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(room.category, color = room.tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text("${room.members.size}/${room.capacity} kişi", color = AlphaMuted, fontSize = 11.sp)
        }
        Text("KATIL", color = AlphaPurple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CreateRoomDialog(
    special: Boolean, uid: String, ownerName: String, db: FirebaseFirestore,
    onDismiss: () -> Unit, onCreated: (AlphaRoom) -> Unit, onError: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(roomCategories.first()) }
    var capacity by remember { mutableIntStateOf(4) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = AlphaPanel,
        title = { Text(if (special) "Özel oda oluştur" else "Rastgele oda oluştur", color = AlphaText, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (special) {
                    OutlinedTextField(name, { name = it.take(32) }, label = { Text("Oda adı") }, singleLine = true)
                    Text("Oda kategorisi", color = AlphaMuted, fontSize = 12.sp)
                    roomCategories.forEach { item ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (category == item) item.tint.copy(alpha = .18f) else Color.Transparent).clickable { category = item }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(13.dp).background(item.tint, CircleShape))
                            Spacer(Modifier.width(9.dp))
                            Text(item.name, color = AlphaText)
                        }
                    }
                    Text("Kapasite", color = AlphaMuted, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 4, 5, 6, 8, 10).forEach { n ->
                            FilterChip(selected = capacity == n, onClick = { capacity = n }, label = { Text(n.toString()) })
                        }
                    }
                } else {
                    Text("Sistem rastgele bir başlık ve renk seçecek. Oda kapasitesi 3 veya 4 kişi olacak.", color = AlphaMuted)
                    Text("Kapasite otomatik olarak 3 veya 4 kişi seçilir.", color = AlphaMuted, fontSize = 12.sp)
                }
                Box(Modifier.fillMaxWidth().height(38.dp).background(category.tint, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                    Text(if (special) category.name else "Rastgele renk: ${category.name}", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(enabled = !busy && (!special || name.isNotBlank()), onClick = {
                busy = true
                val chosen = if (special) category else roomCategories.random()
                val roomName = if (special) name.trim() else chosen.name
                val roomId = db.collection("rooms").document().id
                val roomCapacity = if (special) capacity else listOf(3, 4).random()
                val data = hashMapOf<String, Any>(
                    "name" to roomName, "category" to chosen.name, "color" to chosen.color,
                    "type" to if (special) "special" else "normal",
                    "capacity" to roomCapacity,
                    "ownerId" to uid, "ownerName" to ownerName,
                    "memberIds" to listOf(uid), "isActive" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                db.collection("rooms").document(roomId).set(data).addOnSuccessListener {
                    onCreated(AlphaRoom(roomId, roomName, chosen.name, chosen.color, if (special) "special" else "normal", roomCapacity, listOf(uid), uid))
                }.addOnFailureListener { busy = false; onError(it.localizedMessage ?: "Oda oluşturulamadı.") }
            }) { Text(if (busy) "Oluşturuluyor..." else "Oluştur") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Vazgeç") } }
    )
}

@Composable
private fun RoomDetail(room: AlphaRoom, uid: String, displayName: String, onBack: () -> Unit, onError: (String) -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    var current by remember { mutableStateOf(room) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Bu oda çevrimiçi olarak Firebase'e kayıtlıdır. Ses bağlantısı ayrıca kurulmalıdır.") }
    DisposableEffect(room.id) {
        val registration = db.collection("rooms").document(room.id).addSnapshotListener { snapshot, error ->
            if (error != null) onError(error.localizedMessage ?: "Oda güncellenemedi.")
            else if (snapshot != null && snapshot.exists()) {
                val d = snapshot.data ?: emptyMap()
                current = AlphaRoom(room.id, d["name"] as? String ?: room.name, d["category"] as? String ?: room.category,
                    d["color"] as? String ?: room.color, d["type"] as? String ?: room.type,
                    (d["capacity"] as? Number)?.toInt() ?: room.capacity,
                    (d["memberIds"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(), d["ownerId"] as? String ?: room.ownerId)
            }
        }
        onDispose { registration.remove() }
    }
    val joined = current.members.contains(uid)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = AlphaText) }
            Text(current.name, color = AlphaText, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(120.dp).background(current.tint, RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Mic, null, tint = Color.White, modifier = Modifier.size(36.dp))
                Text(current.category, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Text("ODADAKİ KULLANICILAR  ${current.members.size}/${current.capacity}", color = AlphaMuted, fontSize = 11.sp, modifier = Modifier.padding(18.dp))
        current.members.forEach { member ->
            Text(if (member == uid) "Sen (oda sahibi/üye)" else "Üye • ${member.take(8)}", color = AlphaText, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 7.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(status, color = AlphaMuted, fontSize = 11.sp, modifier = Modifier.padding(18.dp))
        LiveVoiceControls(roomId = room.id, modifier = Modifier.padding(horizontal = 18.dp))
        Button(
            onClick = {
                busy = true
                val ref = db.collection("rooms").document(room.id)
                if (joined) {
                    ref.update("memberIds", FieldValue.arrayRemove(uid)).addOnSuccessListener { onBack() }
                        .addOnFailureListener { busy = false; onError(it.localizedMessage ?: "Odadan çıkılamadı.") }
                } else {
                    db.runTransaction { tx ->
                        val snap = tx.get(ref)
                        val members = (snap.get("memberIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        val cap = (snap.getLong("capacity") ?: 4L).toInt()
                        if (members.size >= cap) throw IllegalStateException("Bu oda dolu.")
                        tx.update(ref, "memberIds", members + uid)
                    }.addOnSuccessListener { busy = false; status = "Odaya katıldın. Ses altyapısı henüz etkin değil." }
                        .addOnFailureListener { busy = false; onError(it.localizedMessage ?: "Odaya katılınamadı.") }
                }
            },
            enabled = !busy && (joined || current.members.size < current.capacity),
            modifier = Modifier.fillMaxWidth().padding(18.dp)
        ) { Text(if (busy) "Bekle..." else if (joined) "Odadan ayrıl" else "Odaya katıl") }
    }
}
