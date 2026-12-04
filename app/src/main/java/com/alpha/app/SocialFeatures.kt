package com.alpha.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

private val SocialBg = Color(0xFF09070F)
private val SocialPanel = Color(0xFF171222)
private val SocialPurple = Color(0xFF9B55F5)
private val SocialText = Color(0xFFF8F5FF)
private val SocialMuted = Color(0xFFAAA1B8)

@Composable
fun AlphaAppShell(uid: String, email: String, onSignOut: () -> Unit) {
    var tab by remember { mutableIntStateOf(3) }
    val db = remember { FirebaseFirestore.getInstance() }
    var displayName by remember { mutableStateOf(email.substringBefore("@").ifBlank { "ALPHA Kullanıcısı" }) }
    var gold by remember { mutableIntStateOf(0) }
    var crystals by remember { mutableIntStateOf(0) }

    LaunchedEffect(uid) {
        val ref = db.collection("users").document(uid)
        ref.get().addOnSuccessListener { snap ->
            if (!snap.exists()) {
                val name = email.substringBefore("@").ifBlank { "Kullanıcı" }
                ref.set(mapOf(
                    "displayName" to name,
                    "username" to name,
                    "usernameLower" to name.lowercase(),
                    "bio" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            } else {
                displayName = snap.getString("displayName") ?: displayName
                gold = (snap.getLong("gold") ?: 0L).toInt()
                crystals = (snap.getLong("crystals") ?: 0L).toInt()
            }
        }
    }

    Scaffold(
        containerColor = SocialBg,
        topBar = {
            Row(
                Modifier.fillMaxWidth().background(SocialBg).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("ALPHA", color = SocialPurple, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("Gerçek insanlar, gerçek sohbet", color = SocialMuted, fontSize = 10.sp)
                }
                Surface(color = Color(0xFF2B2112), shape = RoundedCornerShape(20.dp)) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("✦", color = Color(0xFFFFC857), fontSize = 14.sp)
                        Spacer(Modifier.width(4.dp))
                        Text(gold.toString(), color = Color(0xFFFFD778), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(7.dp))
                Surface(color = Color(0xFF211A36), shape = RoundedCornerShape(20.dp)) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("◆", color = Color(0xFFB995FF), fontSize = 13.sp)
                        Spacer(Modifier.width(4.dp))
                        Text(crystals.toString(), color = Color(0xFFD5C0FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = SocialPanel, contentColor = SocialText) {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.People, null) }, label = { Text("Gruplar", fontSize = 9.sp) })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.Groups, null) }, label = { Text("Kanallar", fontSize = 9.sp) })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.PersonSearch, null) }, label = { Text("Arama", fontSize = 9.sp) })
                NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Default.Mic, null) }, label = { Text("Odalar", fontSize = 9.sp) })
                NavigationBarItem(selected = tab == 4, onClick = { tab = 4 }, icon = { Icon(Icons.Default.Chat, null) }, label = { Text("Mesajlar", fontSize = 9.sp) })
                NavigationBarItem(selected = tab == 5, onClick = { tab = 5 }, icon = { Icon(Icons.Default.AccountCircle, null) }, label = { Text("Profil", fontSize = 9.sp) })
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                0 -> GroupsLandingScreen()
                1 -> ChannelsLandingScreen()
                2 -> DiscoverUsersScreen(uid, db)
                3 -> RoomsHome(uid, displayName, onSignOut)
                4 -> PrivateChatsScreen(uid, db)
                else -> ProfileScreen(uid, email, displayName, db, onSignOut)
            }
        }
    }
}

@Composable
private fun GroupsLandingScreen() {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text("Grup sohbetleri", color = SocialText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Arkadaşlarınla bir araya gel.", color = SocialMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 18.dp))
        Surface(color = SocialPanel, shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.People, null, tint = SocialPurple, modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(10.dp))
                Text("Grup sohbetlerin burada görünecek", color = SocialText, fontWeight = FontWeight.Bold)
                Text("Henüz oluşturulmuş bir grup sohbetin yok.", color = SocialMuted, fontSize = 12.sp)
                Text("Bu alan gerçek grup sohbeti altyapısı eklendiğinde etkinleşecek.", color = SocialMuted, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Arkadaşların", color = SocialText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text("Arkadaşlık istekleri ve arkadaş listesi için profil bölümündeki Arkadaşlar alanını kullan.", color = SocialMuted, fontSize = 12.sp)
    }
}

@Composable
private fun ChannelsLandingScreen() {
    val channels = listOf(
        "Genel Sohbet" to "Herkesin katılabileceği sohbet konuları",
        "Müzik" to "Müzik ve şarkı üzerine sohbet",
        "Oyun" to "Oyun severlerle tanış",
        "Dertleşme" to "Paylaşmak ve dinlemek için",
        "Gece Muhabbeti" to "Gece sohbetleri"
    )
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text("Kanallar", color = SocialText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("İlgi alanlarına göre toplulukları keşfet.", color = SocialMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
        channels.forEachIndexed { index, item ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 9.dp)
                    .background(SocialPanel, RoundedCornerShape(15.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(42.dp).background(listOf(Color(0xFF7654D6), Color(0xFFCF5E9D), Color(0xFF397FC5), Color(0xFF318D78), Color(0xFFB47B32))[index], RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Groups, null, tint = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.first, color = SocialText, fontWeight = FontWeight.Bold)
                    Text(item.second, color = SocialMuted, fontSize = 11.sp)
                }
                Text("›", color = SocialPurple, fontSize = 25.sp)
            }
        }
        Text("Kanallara katılma özelliği sonraki geliştirme aşamasında etkinleştirilecek.", color = SocialMuted, fontSize = 11.sp)
    }
}

private data class PublicUser(val uid: String, val name: String, val username: String, val bio: String)

@Composable
private fun DiscoverUsersScreen(uid: String, db: FirebaseFirestore) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<PublicUser>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text("Kullanıcı ara", color = SocialText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it; message = "" },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Kullanıcı adı") }
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            val term = query.trim().lowercase()
            if (term.length < 2) { message = "En az 2 karakter yaz."; return@Button }
            busy = true
            db.collection("users").orderBy("usernameLower")
                .startAt(term).endAt(term + "\uf8ff").limit(25).get()
                .addOnSuccessListener { snap ->
                    results = snap.documents.filter { it.id != uid }.map { d ->
                        PublicUser(d.id, d.getString("displayName") ?: "ALPHA Kullanıcısı",
                            d.getString("username") ?: d.getString("displayName") ?: "kullanıcı",
                            d.getString("bio") ?: "")
                    }
                    busy = false
                    if (results.isEmpty()) message = "Bu aramayla eşleşen kullanıcı bulunamadı."
                }.addOnFailureListener { busy = false; message = it.localizedMessage ?: "Arama yapılamadı." }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Aranıyor..." else "Ara") }
        if (message.isNotBlank()) Text(message, color = SocialMuted, modifier = Modifier.padding(vertical = 8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(results, key = { it.uid }) { user ->
                Row(Modifier.fillMaxWidth().background(SocialPanel, RoundedCornerShape(14.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(user.name, color = SocialText, fontWeight = FontWeight.Bold)
                        Text("@${user.username}", color = SocialPurple, fontSize = 12.sp)
                        if (user.bio.isNotBlank()) Text(user.bio, color = SocialMuted, fontSize = 12.sp)
                    }
                    Button(onClick = {
                        val requestId = "${uid}_${user.uid}"
                        val data = mapOf(
                            "fromUid" to uid, "toUid" to user.uid,
                            "status" to "pending", "createdAt" to FieldValue.serverTimestamp()
                        )
                        // The deterministic document ID plus Firestore rules prevents overwriting
                        // an existing pending or accepted request.
                        db.collection("friendRequests").document(requestId).set(data)
                            .addOnSuccessListener { message = "Arkadaşlık isteği gönderildi." }
                            .addOnFailureListener { message = "İstek zaten mevcut veya gönderilemedi." }
                    }) { Text("Ekle") }
                }
            }
        }
    }
}

@Composable
private fun FriendRequestsScreen(uid: String, db: FirebaseFirestore) {
    var incoming by remember { mutableStateOf<List<Pair<String, PublicUser>>>(emptyList()) }
    var friends by remember { mutableStateOf<List<PublicUser>>(emptyList()) }
    var outgoing by remember { mutableStateOf<List<PublicUser>>(emptyList()) }
    var message by remember { mutableStateOf("") }

    DisposableEffect(uid) {
        val registrations = mutableListOf<ListenerRegistration>()
        fun loadUsers(userIds: Set<String>, onLoaded: (List<PublicUser>) -> Unit) {
            if (userIds.isEmpty()) { onLoaded(emptyList()); return }
            val loaded = mutableListOf<PublicUser>()
            var remaining = userIds.size
            userIds.forEach { otherUid ->
                db.collection("users").document(otherUid).get()
                    .addOnSuccessListener { d ->
                        loaded += PublicUser(
                            otherUid,
                            d.getString("displayName") ?: "ALPHA Kullanıcısı",
                            d.getString("username") ?: "kullanıcı",
                            d.getString("bio") ?: ""
                        )
                    }
                    .addOnCompleteListener {
                        remaining--
                        if (remaining == 0) onLoaded(loaded.sortedBy { it.username.lowercase() })
                    }
            }
        }

        registrations += db.collection("friendRequests")
            .whereEqualTo("toUid", uid).whereEqualTo("status", "pending")
            .addSnapshotListener { snap, err ->
                if (err != null) message = err.localizedMessage ?: "İstekler yüklenemedi."
                else {
                    val docs = snap?.documents.orEmpty()
                    loadUsers(docs.mapNotNull { it.getString("fromUid") }.toSet()) { users ->
                        val byId = users.associateBy { it.uid }
                        incoming = docs.mapNotNull { d ->
                            val from = d.getString("fromUid") ?: return@mapNotNull null
                            byId[from]?.let { d.id to it }
                        }
                    }
                }
            }

        fun refreshFriends() {
            val acceptedIn = db.collection("friendRequests")
                .whereEqualTo("toUid", uid).whereEqualTo("status", "accepted")
            val acceptedOut = db.collection("friendRequests")
                .whereEqualTo("fromUid", uid).whereEqualTo("status", "accepted")
            acceptedIn.get().addOnSuccessListener { a ->
                acceptedOut.get().addOnSuccessListener { b ->
                    val ids = (a.documents.mapNotNull { it.getString("fromUid") } +
                        b.documents.mapNotNull { it.getString("toUid") }).toSet()
                    loadUsers(ids) { friends = it }
                }
            }
        }
        registrations += db.collection("friendRequests")
            .whereEqualTo("toUid", uid).whereEqualTo("status", "accepted")
            .addSnapshotListener { _, _ -> refreshFriends() }
        registrations += db.collection("friendRequests")
            .whereEqualTo("fromUid", uid).whereEqualTo("status", "accepted")
            .addSnapshotListener { _, _ -> refreshFriends() }
        registrations += db.collection("friendRequests")
            .whereEqualTo("fromUid", uid).whereEqualTo("status", "pending")
            .addSnapshotListener { snap, _ ->
                val ids = snap?.documents?.mapNotNull { it.getString("toUid") }?.toSet().orEmpty()
                loadUsers(ids) { outgoing = it }
            }
        onDispose { registrations.forEach { it.remove() } }
    }

    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text("Arkadaşlar", color = SocialText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Gelen istekler", color = SocialMuted, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
        if (incoming.isEmpty()) Text("Bekleyen arkadaşlık isteği yok.", color = SocialMuted)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 260.dp)) {
            items(incoming, key = { it.first }) { item ->
                Row(Modifier.fillMaxWidth().background(SocialPanel, RoundedCornerShape(12.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.second.name, color = SocialText, fontWeight = FontWeight.Bold)
                        Text("@${item.second.username}", color = SocialPurple, fontSize = 12.sp)
                    }
                    Button(onClick = {
                        db.collection("friendRequests").document(item.first).update("status", "accepted")
                            .addOnSuccessListener { message = "Arkadaşlık isteği kabul edildi." }
                            .addOnFailureListener { message = it.localizedMessage ?: "İşlem başarısız." }
                    }) { Text("Kabul et") }
                }
            }
        }
        Text("Arkadaşların", color = SocialMuted, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
        if (friends.isEmpty()) Text("Henüz arkadaşın yok.", color = SocialMuted)
        friends.forEach { user ->
            Row(Modifier.fillMaxWidth().background(SocialPanel, RoundedCornerShape(12.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(user.name, color = SocialText, fontWeight = FontWeight.Bold)
                    Text("@${user.username}", color = SocialPurple, fontSize = 12.sp)
                    if (user.bio.isNotBlank()) Text(user.bio, color = SocialMuted, fontSize = 11.sp)
                }
                TextButton(onClick = {
                    val ids = listOf(uid, user.uid).sorted()
                    db.collection("chats").document(ids.joinToString("_")).set(mapOf(
                        "participantIds" to ids, "createdAt" to FieldValue.serverTimestamp()
                    ), com.google.firebase.firestore.SetOptions.merge())
                        .addOnSuccessListener { message = "Sohbet hazır. Mesajlar sekmesinden açabilirsin." }
                        .addOnFailureListener { message = it.localizedMessage ?: "Sohbet açılamadı." }
                }) { Text("Mesaj") }
            }
            Spacer(Modifier.height(6.dp))
        }
        if (outgoing.isNotEmpty()) {
            Text("Gönderilen istekler", color = SocialMuted, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
            outgoing.forEach { user -> Text("@${user.username} • Bekliyor", color = SocialText, fontSize = 12.sp) }
        }
        if (message.isNotBlank()) Text(message, color = SocialPurple, modifier = Modifier.padding(top = 8.dp))
    }
}


private data class PrivateMessage(val id: String, val senderId: String, val text: String)

@Composable
private fun PrivateChatsScreen(uid: String, db: FirebaseFirestore) {
    var chats by remember { mutableStateOf<List<Pair<String, PublicUser>>>(emptyList()) }
    var selected by remember { mutableStateOf<PublicUser?>(null) }
    var error by remember { mutableStateOf("") }

    DisposableEffect(uid) {
        val registration = db.collection("chats").whereArrayContains("participantIds", uid)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) error = exception.localizedMessage ?: "Mesajlar yüklenemedi."
                else {
                    val docs = snapshot?.documents.orEmpty()
                    val ids = docs.mapNotNull { (it.get("participantIds") as? List<*>)?.filterIsInstance<String>()?.firstOrNull { id -> id != uid } }.toSet()
                    if (ids.isEmpty()) chats = emptyList()
                    else {
                        val loaded = mutableListOf<Pair<String, PublicUser>>()
                        var remaining = ids.size
                        ids.forEach { other ->
                            db.collection("users").document(other).get().addOnSuccessListener { u ->
                                loaded += other to PublicUser(other, u.getString("displayName") ?: "ALPHA Kullanıcısı",
                                    u.getString("username") ?: "kullanıcı", u.getString("bio") ?: "")
                            }.addOnCompleteListener {
                                remaining--
                                if (remaining == 0) chats = loaded.sortedBy { it.second.username.lowercase() }
                            }
                        }
                    }
                }
            }
        onDispose { registration.remove() }
    }

    if (selected != null) {
        PrivateChatDetail(uid, selected!!, db) { selected = null }
        return
    }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text("Mesajlar", color = SocialText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Arkadaşlarınla özel sohbet", color = SocialMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
        if (error.isNotBlank()) Text(error, color = Color(0xFFFF7777))
        if (chats.isEmpty()) Text("Henüz özel sohbetin yok. Önce bir arkadaş ekle.", color = SocialMuted)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(chats, key = { it.first }) { item ->
                Row(Modifier.fillMaxWidth().background(SocialPanel, RoundedCornerShape(14.dp))
                    .clickable { selected = item.second }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(item.second.name, color = SocialText, fontWeight = FontWeight.Bold)
                        Text("@${item.second.username}", color = SocialPurple, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivateChatDetail(uid: String, other: PublicUser, db: FirebaseFirestore, onBack: () -> Unit) {
    val participants = listOf(uid, other.uid).sorted()
    val chatId = participants.joinToString("_")
    val chatRef = db.collection("chats").document(chatId)
    var messages by remember { mutableStateOf<List<PrivateMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    LaunchedEffect(chatId) {
        chatRef.get().addOnSuccessListener { existing ->
            if (!existing.exists()) {
                chatRef.set(mapOf("participantIds" to participants, "createdAt" to FieldValue.serverTimestamp()))
                    .addOnFailureListener { error = it.localizedMessage ?: "Sohbet açılamadı." }
            }
        }.addOnFailureListener { error = it.localizedMessage ?: "Sohbet açılamadı." }
    }
    DisposableEffect(chatId) {
        val registration = chatRef.collection("messages").orderBy("createdAt")
            .limit(100).addSnapshotListener { snapshot, exception ->
                if (exception != null) error = exception.localizedMessage ?: "Mesajlar yüklenemedi."
                else messages = snapshot?.documents?.map { d ->
                    PrivateMessage(d.id, d.getString("senderId") ?: "", d.getString("text") ?: "")
                } ?: emptyList()
            }
        onDispose { registration.remove() }
    }

    Column(Modifier.fillMaxSize().padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Geri") }
            Column {
                Text(other.name, color = SocialText, fontWeight = FontWeight.Bold)
                Text("@${other.username}", color = SocialPurple, fontSize = 11.sp)
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = false,
            contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(messages, key = { it.id }) { m ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.senderId == uid) Arrangement.End else Arrangement.Start) {
                    Text(m.text, color = SocialText, modifier = Modifier.widthIn(max = 280.dp)
                        .background(if (m.senderId == uid) SocialPurple.copy(alpha = .35f) else SocialPanel, RoundedCornerShape(12.dp))
                        .padding(10.dp))
                }
            }
        }
        if (error.isNotBlank()) Text(error, color = Color(0xFFFF7777), fontSize = 11.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(draft, { draft = it.take(1000) }, modifier = Modifier.weight(1f),
                placeholder = { Text("Mesaj yaz...") }, maxLines = 3)
            Spacer(Modifier.width(8.dp))
            Button(enabled = draft.isNotBlank() && !sending, onClick = {
                val text = draft.trim()
                if (text.isEmpty()) return@Button
                sending = true
                chatRef.collection("messages").add(mapOf(
                    "senderId" to uid, "text" to text,
                    "createdAt" to FieldValue.serverTimestamp()
                )).addOnSuccessListener { draft = ""; sending = false }
                    .addOnFailureListener { error = it.localizedMessage ?: "Mesaj gönderilemedi."; sending = false }
            }) { Text("Gönder") }
        }
    }
}

@Composable
private fun ProfileScreen(uid: String, email: String, initialName: String, db: FirebaseFirestore, onSignOut: () -> Unit) {
    var name by remember { mutableStateOf(initialName) }
    var username by remember { mutableStateOf(initialName.lowercase().replace(" ", "_")) }
    var bio by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(uid) {
        db.collection("users").document(uid).get().addOnSuccessListener { d ->
            name = d.getString("displayName") ?: name
            username = d.getString("username") ?: username
            bio = d.getString("bio") ?: ""
            loading = false
        }.addOnFailureListener { loading = false; message = it.localizedMessage ?: "Profil yüklenemedi." }
    }

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Profilim", color = SocialText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(email, color = SocialMuted, fontSize = 12.sp)
        OutlinedTextField(name, { name = it.take(32) }, label = { Text("Görünen ad") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(username, { username = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' }.take(20) }, label = { Text("Kullanıcı adı") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(bio, { bio = it.take(120) }, label = { Text("Hakkımda") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
        Button(onClick = {
            if (name.isBlank() || username.length < 3) { message = "Ad ve en az 3 karakterli kullanıcı adı gerekli."; return@Button }
            db.collection("users").document(uid).set(mapOf(
                "displayName" to name.trim(), "username" to username.trim(),
                "usernameLower" to username.trim().lowercase(), "bio" to bio.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            ), com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener { message = "Profil kaydedildi." }
                .addOnFailureListener { message = it.localizedMessage ?: "Profil kaydedilemedi." }
        }, enabled = !loading, modifier = Modifier.fillMaxWidth()) { Text("Profili kaydet") }
        if (message.isNotBlank()) Text(message, color = SocialPurple)
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) { Text("Çıkış yap") }
    }
}
