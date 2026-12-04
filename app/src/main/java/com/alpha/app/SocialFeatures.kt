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
    var tab by remember { mutableIntStateOf(0) }
    val db = remember { FirebaseFirestore.getInstance() }
    var displayName by remember { mutableStateOf(email.substringBefore("@").ifBlank { "ALPHA Kullanıcısı" }) }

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
            }
        }
    }

    Scaffold(
        containerColor = SocialBg,
        bottomBar = {
            NavigationBar(containerColor = SocialPanel, contentColor = SocialText) {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Groups, null) }, label = { Text("Odalar") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.PersonSearch, null) }, label = { Text("Ara") })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.People, null) }, label = { Text("Arkadaşlar") })
                NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Default.AccountCircle, null) }, label = { Text("Profil") })
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                0 -> RoomsHome(uid, email, onSignOut)
                1 -> DiscoverUsersScreen(uid, db)
                2 -> FriendRequestsScreen(uid, db)
                else -> ProfileScreen(uid, email, displayName, db, onSignOut)
            }
        }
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
                        val data = mapOf("fromUid" to uid, "toUid" to user.uid, "status" to "pending", "createdAt" to FieldValue.serverTimestamp())
                        db.collection("friendRequests").document(requestId).set(data)
                            .addOnSuccessListener { message = "Arkadaşlık isteği gönderildi." }
                            .addOnFailureListener { message = it.localizedMessage ?: "İstek gönderilemedi." }
                    }) { Text("Ekle") }
                }
            }
        }
    }
}

@Composable
private fun FriendRequestsScreen(uid: String, db: FirebaseFirestore) {
    var incoming by remember { mutableStateOf<List<Pair<String, PublicUser>>>(emptyList()) }
    var outgoing by remember { mutableStateOf<List<Pair<String, PublicUser>>>(emptyList()) }
    var message by remember { mutableStateOf("") }

    DisposableEffect(uid) {
        val registrations = mutableListOf<ListenerRegistration>()
        registrations += db.collection("friendRequests").whereEqualTo("toUid", uid).whereEqualTo("status", "pending")
            .addSnapshotListener { snap, err ->
                if (err != null) message = err.localizedMessage ?: "İstekler yüklenemedi."
                else incoming = snap?.documents?.map { d ->
                    d.id to PublicUser(d.getString("fromUid") ?: "", "Kullanıcı", "kullanıcı", "")
                } ?: emptyList()
            }
        registrations += db.collection("friendRequests").whereEqualTo("fromUid", uid).whereEqualTo("status", "accepted")
            .addSnapshotListener { snap, _ ->
                outgoing = snap?.documents?.map { d ->
                    d.id to PublicUser(d.getString("toUid") ?: "", "Arkadaş", "arkadaş", "")
                } ?: emptyList()
            }
        onDispose { registrations.forEach { it.remove() } }
    }

    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text("Arkadaşlar", color = SocialText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Gelen istekler", color = SocialMuted, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
        if (incoming.isEmpty()) Text("Bekleyen arkadaşlık isteği yok.", color = SocialMuted)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(incoming, key = { it.first }) { item ->
                Row(Modifier.fillMaxWidth().background(SocialPanel, RoundedCornerShape(12.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(item.second.uid.take(10), color = SocialText, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        db.collection("friendRequests").document(item.first).update("status", "accepted")
                            .addOnSuccessListener { message = "Arkadaşlık isteği kabul edildi." }
                            .addOnFailureListener { message = it.localizedMessage ?: "İşlem başarısız." }
                    }) { Text("Kabul et") }
                }
            }
        }
        if (outgoing.isNotEmpty()) {
            Text("Arkadaşların", color = SocialMuted, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
            outgoing.forEach { (id, user) -> Text("• ${user.uid.take(12)}", color = SocialText, modifier = Modifier.padding(6.dp)) }
        }
        if (message.isNotBlank()) Text(message, color = SocialPurple, modifier = Modifier.padding(top = 8.dp))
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
