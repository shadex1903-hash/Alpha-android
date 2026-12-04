package com.alpha.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Bg = Color(0xFF09070F)
private val Panel = Color(0xFF171222)
private val Purple = Color(0xFF9B55F5)
private val Muted = Color(0xFFAAA1B8)
private val White = Color(0xFFF8F5FF)
private val Gold = Color(0xFFFFC857)

private data class Room(val name: String, val people: Int, val speakers: Int, val tint: Color)
private data class Group(val name: String, val members: Int, val live: Boolean, val tint: Color)
private data class Person(val name: String, val id: String, val plus: Boolean = false)

private val rooms = listOf(
    Room("Vampir Köylü", 48, 6, Color(0xFF6937A8)),
    Room("Gece Muhabbeti", 32, 4, Color(0xFF38317C)),
    Room("Müzik Keyfi", 21, 3, Color(0xFF843A91)),
    Room("Dertleşme Köşesi", 17, 2, Color(0xFF593A83)),
    Room("Oyun Meydanı", 26, 5, Color(0xFF35548B))
)
private val groups = listOf(
    Group("ALPHA Ailesi", 1280, true, Color(0xFF6036A8)),
    Group("Gece Tayfası", 342, true, Color(0xFF3E397F)),
    Group("Oyuncular Kulübü", 216, false, Color(0xFF79429B)),
    Group("Müzik Sevenler", 184, true, Color(0xFF354F8B))
)
private val people = listOf(
    Person("Lagertha", "@lagertha", true), Person("Ragnar", "@ragnar_01"),
    Person("Shadow", "@shadow"), Person("Mila", "@mila", true),
    Person("NoMercy", "@nomercy"), Person("Arya", "@arya")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AlphaApp() }
    }
}

@Composable
private fun AlphaApp() {
    var tab by remember { mutableIntStateOf(0) }
    var room by remember { mutableStateOf<Room?>(null) }
    var plus by remember { mutableStateOf(false) }
    var gold by remember { mutableIntStateOf(250) }
    var crystals by remember { mutableIntStateOf(80) }
    var extensions by remember { mutableIntStateOf(0) }
    var friends by remember { mutableIntStateOf(0) }
    var groupJoins by remember { mutableIntStateOf(0) }

    MaterialTheme(colorScheme = darkColorScheme(primary = Purple, background = Bg, surface = Panel)) {
        Surface(Modifier.fillMaxSize(), color = Bg) {
            if (room != null) {
                VoiceRoom(room!!, plus, gold, { gold = it }, { room = null }, { extensions++ })
            } else {
                Scaffold(
                    containerColor = Bg,
                    bottomBar = {
                        NavigationBar(containerColor = Panel) {
                            val names = listOf("Odalar", "Gruplar", "Ara", "Mesajlar", "Profil")
                            val icons = listOf(Icons.Default.Mic, Icons.Default.Groups, Icons.Default.Search, Icons.Default.ChatBubble, Icons.Default.Person)
                            names.forEachIndexed { i, name ->
                                NavigationBarItem(
                                    selected = tab == i,
                                    onClick = { tab = i },
                                    icon = { Icon(icons[i], contentDescription = name) },
                                    label = { Text(name, fontSize = 10.sp) },
                                    colors = NavigationBarItemDefaults.colors(selectedIconColor = Purple, selectedTextColor = White, indicatorColor = Purple.copy(alpha = .2f), unselectedIconColor = Muted, unselectedTextColor = Muted)
                                )
                            }
                        }
                    }
                ) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding)) {
                        TopBar(gold, crystals, plus)
                        when (tab) {
                            0 -> RoomsPage { room = it }
                            1 -> GroupsPage { g -> groupJoins++; room = Room(g.name, g.members, 4, g.tint) }
                            2 -> PeoplePage(plus, extensions, friends, groupJoins) { friends++ }
                            3 -> MessagesPage()
                            else -> ProfilePage(plus, gold, crystals) { plus = true; gold += 100 }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(gold: Int, crystals: Int, plus: Boolean) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("ALPHA", color = Purple, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Text("Sesin burada başlar", color = Muted, fontSize = 11.sp)
        }
        if (plus) Text("✦ PLUS", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
        Text("✦ " + gold, color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.background(Panel, CircleShape).padding(9.dp))
        Spacer(Modifier.width(6.dp))
        Text("◆ " + crystals, color = Color(0xFF65C9FF), fontWeight = FontWeight.Bold, modifier = Modifier.background(Panel, CircleShape).padding(9.dp))
    }
}

@Composable
private fun RoomsPage(join: (Room) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
        item {
            Column(Modifier.padding(horizontal = 18.dp)) {
                Text("Canlı odalar", color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Sana uygun bir sohbete katıl", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(15.dp))
                Text("Şu an yayında", color = White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
            }
        }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(rooms) { r ->
                    Column(Modifier.width(255.dp).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(r.tint, Panel))).clickable { join(r) }) {
                        Box(Modifier.fillMaxWidth().height(135.dp).padding(14.dp)) {
                            Text("● CANLI", color = White, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopStart))
                            Icon(Icons.Default.GraphicEq, null, tint = White.copy(alpha = .8f), modifier = Modifier.size(60.dp).align(Alignment.Center))
                        }
                        Column(Modifier.fillMaxWidth().background(Panel).padding(14.dp)) {
                            Text(r.name, color = White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text("Sesli sohbet • Herkese açık", color = Muted, fontSize = 11.sp)
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Headphones, null, tint = Muted, modifier = Modifier.size(15.dp))
                                Text(" " + r.people + " kişi", color = Muted, fontSize = 11.sp)
                                Spacer(Modifier.width(10.dp))
                                Icon(Icons.Default.Mic, null, tint = Purple, modifier = Modifier.size(15.dp))
                                Text(" " + r.speakers + " konuşmacı", color = Muted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(18.dp)) {
                Text("Öne çıkan odalar", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                rooms.drop(1).forEach { r ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 9.dp).clip(RoundedCornerShape(16.dp)).background(Panel).clickable { join(r) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(50.dp).clip(RoundedCornerShape(13.dp)).background(r.tint), contentAlignment = Alignment.Center) { Icon(Icons.Default.GraphicEq, null, tint = White) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Text(r.name, color = White, fontWeight = FontWeight.Bold); Text(r.people.toString() + " kişi içeride", color = Muted, fontSize = 11.sp) }
                        Icon(Icons.Default.ChevronRight, null, tint = Muted)
                    }
                }
                PlusBanner()
            }
        }
    }
}

@Composable
private fun GroupsPage(join: (Group) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Gruplar", color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold); Text("Toplulukları keşfet ve birlikte konuş", color = Muted, fontSize = 13.sp) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Keşfet", "Üyeliklerim", "Popüler").forEachIndexed { i, s -> Text(s, color = White, fontSize = 12.sp, modifier = Modifier.background(if (i == 0) Purple else Panel, CircleShape).padding(horizontal = 14.dp, vertical = 9.dp)) } } }
        items(groups) { g ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).clickable { join(g) }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(62.dp).clip(RoundedCornerShape(16.dp)).background(g.tint), contentAlignment = Alignment.Center) { Icon(Icons.Default.Groups, null, tint = White, modifier = Modifier.size(30.dp)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(g.name, color = White, fontWeight = FontWeight.Bold)
                    Text(g.members.toString() + " üye", color = Muted, fontSize = 11.sp)
                    Text(if (g.live) "Sesli sohbet canlı" else "Şu an sessiz", color = if (g.live) Color(0xFF68D99C) else Muted, fontSize = 10.sp)
                }
                Icon(Icons.Default.ChevronRight, null, tint = Muted)
            }
        }
    }
}

@Composable
private fun PeoplePage(plus: Boolean, extensions: Int, friends: Int, groupJoins: Int, addFriend: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val extMax = if (plus) 30 else 15
    val friendMax = if (plus) 10 else 5
    val groupMax = if (plus) 30 else 15
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item {
            Text("Kişiler", color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Bireysel kullanıcıları bul", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Search, null, tint = Muted)
                Spacer(Modifier.width(9.dp))
                BasicTextField(query, { query = it }, modifier = Modifier.weight(1f), singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = White, fontSize = 14.sp), decorationBox = { inner -> if (query.isEmpty()) Text("Kullanıcı adı veya ID ara", color = Muted); inner() })
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Panel).padding(13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { Text("Günlük haklarım", color = White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Text(if (plus) "PLUS" else "FREE", color = if (plus) Gold else Purple, fontWeight = FontWeight.Bold, fontSize = 10.sp) }
                Quota("Süre uzatma", extMax - extensions, extMax)
                Quota("Arkadaş ekleme", friendMax - friends, friendMax)
                Quota("Grup sesi", groupMax - groupJoins, groupMax)
            }
        }
        item { Text("Önerilen kişiler", color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
        items(people.filter { it.name.contains(query, true) || it.id.contains(query, true) }) { p ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(p.name)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { Text(p.name + if (p.plus) " ✦ PLUS" else "", color = White, fontWeight = FontWeight.Bold); Text(p.id + " • Çevrimiçi", color = Muted, fontSize = 11.sp) }
                OutlinedButton(onClick = addFriend, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) { Text("Ekle", fontSize = 11.sp) }
            }
        }
    }
}

@Composable
private fun Quota(name: String, left: Int, max: Int) {
    Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, color = Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Text(left.coerceAtLeast(0).toString() + " / " + max, color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MessagesPage() {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text("Mesajlar", color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.ChatBubbleOutline, null, tint = Purple, modifier = Modifier.size(50.dp))
                Text("Henüz mesajın yok", color = White, fontWeight = FontWeight.Bold)
                Text("Arkadaşlarınla sohbet etmeye başla", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ProfilePage(plus: Boolean, gold: Int, crystals: Int, buyPlus: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color(0xFF45216E), Panel))).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar("A", 62)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("ALPHA Kullanıcısı", color = White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("ID: 10000001", color = Muted, fontSize = 11.sp)
                    Text(if (plus) "✦ PLUS ÜYESİ" else "Standart üyelik", color = if (plus) Gold else Purple, fontSize = 11.sp)
                }
                Icon(Icons.Default.Edit, null, tint = White)
            }
        }
        item { Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { Stat("Altın", gold.toString(), Gold, Modifier.weight(1f)); Stat("Kristal", crystals.toString(), Color(0xFF65C9FF), Modifier.weight(1f)); Stat("Seviye", "1", Purple, Modifier.weight(1f)) } }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color(0xFF4A2477), Color(0xFF21142F)))).clickable { buyPlus() }.padding(16.dp)) {
                Text("ALPHA PLUS", color = Gold, fontWeight = FontWeight.Black)
                Text("500 saniye konuşma • 2 kat günlük hak", color = White, fontSize = 11.sp)
                Text("Üyeliğe özel +100 altın", color = Color(0xFFE3C5FF), fontSize = 10.sp)
                Spacer(Modifier.height(8.dp))
                Button(onClick = buyPlus) { Text(if (plus) "Plus aktif" else "Plus'ı etkinleştir") }
            }
        }
        item { listOf("Arkadaşlar", "Hediyelerim", "Rozetlerim", "Altın ve Kristal Mağazası", "Ayarlar").forEach { Text(it + "     ›", color = White, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).background(Panel, RoundedCornerShape(13.dp)).padding(15.dp)) } }
    }
}

@Composable
private fun Stat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(15.dp)).background(Panel).padding(12.dp)) {
        Text(value, color = White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Text(label, color = color, fontSize = 10.sp)
    }
}

@Composable
private fun PlusBanner() {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF35204E)).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text("ALPHA PLUS", color = Gold, fontWeight = FontWeight.Black); Text("500 saniye • 2 kat günlük hak • +100 altın", color = White, fontSize = 10.sp) }
        Icon(Icons.Default.WorkspacePremium, null, tint = Gold, modifier = Modifier.size(36.dp))
    }
}

@Composable
private fun VoiceRoom(room: Room, plus: Boolean, gold: Int, changeGold: (Int) -> Unit, back: () -> Unit, used: () -> Unit) {
    var time by remember { mutableIntStateOf(if (plus) 500 else 300) }
    var speaker by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(speaker, time) {
        if (speaker && time > 0) { delay(1000); time-- }
        else if (time == 0) { speaker = false; message = "Süren bitti. Dinleyicilere alındın." }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.Default.ArrowBack, null, tint = White) }
            Column(Modifier.weight(1f)) { Text(room.name, color = White, fontWeight = FontWeight.Bold, fontSize = 18.sp); Text(room.people.toString() + " kişi • " + room.speakers + " konuşmacı", color = Muted, fontSize = 11.sp) }
            Icon(Icons.Default.MoreVert, null, tint = White)
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(110.dp).clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(room.tint, Panel))), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.GraphicEq, null, tint = White, modifier = Modifier.size(34.dp)); Text("ALPHA canlı oda", color = White, fontWeight = FontWeight.Bold) }
        }
        Text("KONUŞMACILAR", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(start = 18.dp, top = 20.dp, bottom = 10.dp))
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.width(145.dp).clip(RoundedCornerShape(17.dp)).background(Panel).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    Avatar("Sen", 52)
                    Box(Modifier.align(Alignment.TopEnd)) {
                        IconButton(onClick = { menu = true }, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.MoreVert, null, tint = Muted) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Hediye gönder") }, onClick = { message = "Hediye paneli sunucu bağlantısı bekliyor."; menu = false })
                            DropdownMenuItem(text = { Text("Süremi uzat") }, onClick = { if (gold >= 2) { changeGold(gold - 2); time += if (plus) 500 else 300; used(); message = "Süren uzatıldı." } else message = "Yeterli altın yok."; menu = false })
                        }
                    }
                }
                Text("Sen", color = White, fontWeight = FontWeight.Bold)
                Text(if (speaker) formatTime(time) else "Dinleyici", color = if (speaker) Color(0xFF68D99C) else Muted, fontSize = 11.sp)
            }
            Column(Modifier.width(145.dp).clip(RoundedCornerShape(17.dp)).background(Panel).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar("Lagertha", 52); Text("Lagertha", color = White, fontWeight = FontWeight.Bold); Text("03:34", color = Color(0xFF68D99C), fontSize = 11.sp)
                Text("⋮ Hediye / Süre", color = Muted, fontSize = 10.sp)
            }
        }
        Text("DİNLEYİCİLER", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(start = 18.dp, top = 22.dp, bottom = 10.dp))
        Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { Avatar("M", 42); Avatar("R", 42); Avatar("S", 42); Avatar("+12", 42) }
        Spacer(Modifier.weight(1f))
        if (message.isNotEmpty()) Text(message, color = Color(0xFFC7A8F4), fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(8.dp))
        Row(Modifier.fillMaxWidth().background(Panel).padding(15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column { Text(if (speaker) "Kalan süre" else "Dinleyicisin", color = Muted, fontSize = 10.sp); Text(if (speaker) formatTime(time) else "Sınırsız", color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            if (speaker) {
                Button(onClick = { if (gold >= 2) { changeGold(gold - 2); time += if (plus) 500 else 300; used(); message = "Süren uzatıldı." } else message = "Yeterli altın yok." }, colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text("+" + (if (plus) 500 else 300) + " sn • 2 altın") }
            } else {
                Button(onClick = { speaker = true; time = if (plus) 500 else 300; message = "Ücretsiz olarak tekrar sese çıktın." }, colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text("Ücretsiz sese çık") }
            }
        }
    }
}

@Composable
private fun Avatar(name: String, size: Int = 48) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Purple, Color(0xFF322052)))).border(1.dp, Color(0xFFB98AFF), CircleShape), contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), color = White, fontWeight = FontWeight.Bold, fontSize = (size / 2.6f).sp)
    }
}

private fun formatTime(total: Int): String = "%02d:%02d".format(total / 60, total % 60)
