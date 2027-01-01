package ir.pishtaz.zehn

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

private const val APP_ACCENT = 0xFF6750A4
private const val APP_TITLE = "ذهن‌پیشتاز"
private const val APP_SUBTITLE = "دستیار روان‌شناسی ورزشی"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = LocalStore(this)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(APP_ACCENT))) {
                    AppScreen(store)
                }
            }
        }
    }
}

data class Entry(val id: Long, val title: String, val category: String, val detail: String, val createdAt: Long, val value: String)

private class LocalStore(context: Context) : SQLiteOpenHelper(context, "zehn-pishtaz-android.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE entries (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, category TEXT NOT NULL, detail TEXT NOT NULL, created_at INTEGER NOT NULL, value TEXT NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) { }
    fun add(title: String, category: String, detail: String, value: String) {
        val values = ContentValues().apply { put("title", title); put("category", category); put("detail", detail); put("created_at", System.currentTimeMillis()); put("value", value) }
        writableDatabase.insert("entries", null, values)
    }
    fun all(): List<Entry> {
        val result = mutableListOf<Entry>()
        readableDatabase.rawQuery("SELECT id,title,category,detail,created_at,value FROM entries ORDER BY created_at DESC", null).use { c ->
            while (c.moveToNext()) result.add(Entry(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4), c.getString(5)))
        }
        return result
    }
    fun remove(id: Long) { writableDatabase.delete("entries", "id=?", arrayOf(id.toString())) }
}

@Composable
private fun AppScreen(store: LocalStore) {
    var entries by remember { mutableStateOf(store.all()) }
    var showAdd by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val accent = androidx.compose.ui.graphics.Color(APP_ACCENT)
    Scaffold(
        topBar = { Surface(color = accent) { Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(APP_TITLE, color = androidx.compose.ui.graphics.Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text(APP_SUBTITLE, color = androidx.compose.ui.graphics.Color.White.copy(alpha=.88f), fontSize = 13.sp)
        } } },
        floatingActionButton = { FloatingActionButton(onClick={ showAdd=true }, containerColor=accent, contentColor=androidx.compose.ui.graphics.Color.White) { Text("＋", fontSize=26.sp) } },
        bottomBar = { NavigationBar {
            NavigationBarItem(selected=selectedTab==0,onClick={selectedTab=0},icon={Text("⌂")},label={Text("خانه")})
            NavigationBarItem(selected=selectedTab==1,onClick={selectedTab=1},icon={Text("▤")},label={Text("ثبت‌ها")})
            NavigationBarItem(selected=selectedTab==2,onClick={selectedTab=2},icon={Text("⚙")},label={Text("تنظیمات")})
        } }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=16.dp, vertical=14.dp)) {
            Text(jalaliToday(), color=MaterialTheme.colorScheme.onSurfaceVariant, fontSize=12.sp)
            Spacer(Modifier.height(12.dp))
            Card(shape=RoundedCornerShape(20.dp), colors=CardDefaults.cardColors(containerColor=accent.copy(alpha=.09f)), modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("امروز وضعیت ذهنی خودت را ثبت کن.", fontWeight=FontWeight.SemiBold, fontSize=17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("ثبت ارزیابی را انتخاب کن و اطلاعاتت را ثبت کن.", color=MaterialTheme.colorScheme.onSurfaceVariant, fontSize=13.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("${entries.size} مورد ثبت‌شده", color=accent, fontWeight=FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment=Alignment.CenterVertically, modifier=Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                Text(if(selectedTab==2) "تنظیمات" else "آخرین ثبت‌ها", fontSize=19.sp, fontWeight=FontWeight.Bold)
                if(selectedTab!=2) TextButton(onClick={showAdd=true}) { Text("ثبت ارزیابی") }
            }
            when(selectedTab) {
                2 -> SettingsContent()
                else -> if(entries.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment=Alignment.Center) { Text("هنوز موردی ثبت نشده است.", color=MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp), modifier=Modifier.weight(1f)) {
                        items(entries, key={it.id}) { item ->
                            Card(Modifier.fillMaxWidth(), shape=RoundedCornerShape(16.dp)) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment=Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(item.title, fontWeight=FontWeight.SemiBold)
                                        Text(item.category + if(item.value.isNotBlank()) " • ${item.value}" else "", color=accent, fontSize=12.sp)
                                        if(item.detail.isNotBlank()) Text(item.detail, color=MaterialTheme.colorScheme.onSurfaceVariant, fontSize=12.sp)
                                    }
                                    TextButton(onClick={ store.remove(item.id); entries=store.all() }) { Text("حذف", color=MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if(showAdd) AddEntryDialog(onDismiss={showAdd=false}, onSave={title,category,detail,value -> store.add(title,category,detail,value); entries=store.all(); showAdd=false })
}

@Composable
private fun AddEntryDialog(onDismiss:()->Unit, onSave:(String,String,String,String)->Unit) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("تمرکز") }
    var detail by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    val categories = listOf("تمرکز", "اعتمادبه‌نفس", "آرام‌سازی", "تصویرسازی")
    AlertDialog(onDismissRequest=onDismiss, title={Text("ثبت ارزیابی")}, text={
        Column(verticalArrangement=Arrangement.spacedBy(9.dp)) {
            OutlinedTextField(title,{title=it},label={Text("عنوان یادداشت")},singleLine=true)
            Text("وضعیت ذهنی", fontSize=12.sp, color=MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) { categories.forEach { c -> FilterChip(selected=category==c,onClick={category=c},label={Text(c,fontSize=11.sp)}) } }
            OutlinedTextField(value,{value=it},label={Text("امتیاز از ۱ تا ۱۰")},singleLine=true)
            OutlinedTextField(detail,{detail=it},label={Text("توضیحات")},minLines=2)
        }
    }, confirmButton={ TextButton(onClick={ if(title.isNotBlank()) onSave(title,category,detail,value) }) { Text("ذخیره") } }, dismissButton={ TextButton(onClick=onDismiss) { Text("انصراف") } })
}

@Composable
private fun SettingsContent() {
    Card(Modifier.fillMaxWidth(), shape=RoundedCornerShape(16.dp)) { Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text("ذخیره‌سازی محلی فعال است", fontWeight=FontWeight.SemiBold)
        Text("اطلاعات این نسخه روی همین گوشی ذخیره می‌شود. همگام‌سازی ابری، حساب کاربری، خروجی و بازیابی در مراحل بعدی توسعه اضافه و جداگانه آزمایش خواهند شد.", fontSize=13.sp, color=MaterialTheme.colorScheme.onSurfaceVariant)
        Text("نسخه آزمایشی ۰٫۱٫۰", fontSize=12.sp)
    } }
}

private fun jalaliToday(): String {
    val c = Calendar.getInstance()
    val gY=c.get(Calendar.YEAR); val gM=c.get(Calendar.MONTH)+1; val gD=c.get(Calendar.DAY_OF_MONTH)
    val gdm= intArrayOf(0,31,59,90,120,151,181,212,243,273,304,334)
    var gy=gY-1600; val gm=gM-1; val gd=gD-1
    var gno=365*gy+(gy+3)/4-(gy+99)/100+(gy+399)/400
    gno += gdm[gm]+gd
    if(gm>1 && ((gY%4==0 && gY%100!=0) || gY%400==0)) gno++
    var jno=gno-79
    val jnp=jno/12053; jno%=12053
    var jy=979+33*jnp+4*(jno/1461); jno%=1461
    if(jno>=366) { jy += (jno-1)/365; jno=(jno-1)%365 }
    val jm: Int; val jd: Int
    if(jno<186) { jm=1+(jno/31); jd=1+(jno%31) } else { jm=7+((jno-186)/30); jd=1+((jno-186)%30) }
    val digits = "۰۱۲۳۴۵۶۷۸۹"
    fun fa(n:Int)=n.toString().map { digits[it-'0'] }.joinToString("")
    return "${fa(jd)} ${listOf("فروردین","اردیبهشت","خرداد","تیر","مرداد","شهریور","مهر","آبان","آذر","دی","بهمن","اسفند")[jm-1]} ${fa(jy)}"
}
