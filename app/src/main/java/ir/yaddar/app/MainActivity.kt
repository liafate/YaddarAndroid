package ir.yaddar.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.Room
import androidx.room.withTransaction
import ir.yaddar.app.data.*
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private val Teal = Color(0xFF167D76)
private val Background = Color(0xFFF5F7F6)
private val Muted = Color(0xFF667085)
private const val CUSTOMER_KIND = "CUSTOMER"
private const val EVENT_CUSTOMER_DEBT = "CUSTOMER_DEBT"
private const val EVENT_CUSTOMER_PAYMENT = "CUSTOMER_PAYMENT"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = Room.databaseBuilder(applicationContext, YaddarDatabase::class.java, "yaddar.db")
            .addMigrations(YaddarDatabase.MIGRATION_1_2, YaddarDatabase.MIGRATION_2_3).build()
        setContent { YaddarApp(db) }
    }
}

@Composable
fun YaddarApp(db: YaddarDatabase) {
    var selected by remember { mutableStateOf("خانه") }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(containerColor = Background, bottomBar = {
            NavigationBar(containerColor = Color.White) {
                listOf("خانه", "فاکتور", "کالا", "اشخاص", "فروشندگان", "هزینه‌ها", "گزارش").forEach { label ->
                    NavigationBarItem(selected == label, { selected = label }, label = { Text(label, fontSize = 11.sp) },
                        icon = { Icon(when(label) {
                            "خانه" -> Icons.Default.Home
                            "فاکتور" -> Icons.Default.ReceiptLong
                            "کالا" -> Icons.Default.Inventory2
                            "فروشندگان" -> Icons.Default.Store
                            "اشخاص" -> Icons.Default.People
                            "هزینه‌ها" -> Icons.Default.Receipt
                            "گزارش" -> Icons.Default.BarChart
                            else -> Icons.Default.Menu
                        }, contentDescription=label) })
                }
            }
        }) { padding ->
            when(selected) {
                "خانه" -> Dashboard(db, Modifier.padding(padding)) { selected = "اشخاص" }
                "فاکتور" -> InvoiceBook(db, Modifier.padding(padding))
                "فروشندگان" -> SupplierBook(db, Modifier.padding(padding))
                "اشخاص" -> CustomerBook(db, Modifier.padding(padding))
                "کالا" -> ProductBook(db, Modifier.padding(padding))
                "هزینه‌ها" -> ExpenseBook(db, Modifier.padding(padding))
                else -> ComingSoon(selected, Modifier.padding(padding))
            }
        }
    }
}
@Composable private fun Dashboard(db:YaddarDatabase,modifier:Modifier=Modifier,onCustomers:()->Unit) {
 val dao=remember(db){db.yaddarDao()};var salesToday by remember{mutableStateOf(0L)};var receiptsToday by remember{mutableStateOf(0L)};var expensesToday by remember{mutableStateOf(0L)};var receivable by remember{mutableStateOf(0L)};var payable by remember{mutableStateOf(0L)};var customerCount by remember{mutableStateOf(0)};var supplierCount by remember{mutableStateOf(0)};var productCount by remember{mutableStateOf(0)};var lowStock by remember{mutableStateOf(0)};var error by remember{mutableStateOf("")}
 LaunchedEffect(db){try{val cal=Calendar.getInstance();cal.set(Calendar.HOUR_OF_DAY,0);cal.set(Calendar.MINUTE,0);cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);val start=cal.timeInMillis;val end=nextDay(start);salesToday=dao.salesBetween(start,end);receiptsToday=dao.receiptsBetween(start,end);expensesToday=dao.paidExpensesBetween(start,end);receivable=dao.totalSalesReceivable();payable=dao.totalPurchasePayable();val people=dao.getPeople();customerCount=people.count{it.kind=="CUSTOMER"};supplierCount=people.count{it.kind=="SUPPLIER"};val products=dao.getProducts();productCount=products.size;lowStock=products.count{it.minimumStock>0 && it.quantity<=it.minimumStock};error=""}catch(e:Exception){error=e.message?: "خطا در دریافت اطلاعات"}}
 Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
 Text("یاددار",fontSize=28.sp,fontWeight=FontWeight.Bold,color=Teal);Text("خلاصه واقعی وضعیت مغازه",color=Muted)
 Surface(color=Teal,shape=RoundedCornerShape(22.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){Text("امروز • "+jDateText(System.currentTimeMillis()),color=Color.White,fontWeight=FontWeight.Bold);Text("نمای کلی کسب‌وکار شما",color=Color.White.copy(alpha=.85f))}}
 Text("عملکرد امروز",fontWeight=FontWeight.Bold,fontSize=18.sp)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){SummaryCard("فروش امروز",money(salesToday)+" تومان",Modifier.weight(1f));SummaryCard("دریافت امروز",money(receiptsToday)+" تومان",Modifier.weight(1f))}
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){SummaryCard("هزینه امروز",money(expensesToday)+" تومان",Modifier.weight(1f),Color(0xFFB7791F));SummaryCard("خالص دریافت",money(receiptsToday-expensesToday)+" تومان",Modifier.weight(1f),Color(0xFF167D76))}
 Text("وضعیت حساب‌ها",fontWeight=FontWeight.Bold,fontSize=18.sp)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){SummaryCard("طلب از مشتری",money(receivable)+" تومان",Modifier.weight(1f),Color(0xFFB7791F));SummaryCard("بدهی خرید",money(payable)+" تومان",Modifier.weight(1f),Color(0xFFB7791F))}
 Text("وضعیت مغازه",fontWeight=FontWeight.Bold,fontSize=18.sp)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){SummaryCard("مشتریان",customerCount.toString(),Modifier.weight(1f));SummaryCard("فروشندگان",supplierCount.toString(),Modifier.weight(1f))}
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){SummaryCard("تعداد کالا",productCount.toString(),Modifier.weight(1f));SummaryCard("کم‌موجود",lowStock.toString(),Modifier.weight(1f),if(lowStock>0)Color(0xFFB7791F)else Teal)}
 if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
 Text("دسترسی سریع",fontWeight=FontWeight.Bold,fontSize=18.sp)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){ActionTile("مشتریان",Icons.Default.People,Modifier.weight(1f),onCustomers);ActionTile("حساب مشتری",Icons.Default.AccountBalanceWallet,Modifier.weight(1f),onCustomers)}
 }
}
@Composable private fun SummaryCard(title:String,value:String,modifier:Modifier=Modifier,accent:Color=Teal){
    Surface(color=Color.White,shape=RoundedCornerShape(18.dp),modifier=modifier){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(title,color=Muted,fontSize=13.sp);Text(value,fontWeight=FontWeight.Bold,fontSize=20.sp,color=accent)}}
}
@Composable private fun ActionTile(title:String,icon:androidx.compose.ui.graphics.vector.ImageVector,modifier:Modifier=Modifier,onClick:(()->Unit)?=null){
    Surface(color=Color.White,shape=RoundedCornerShape(18.dp),modifier=if(onClick==null)modifier.height(100.dp) else modifier.height(100.dp).clickable{onClick()}) {
        Column(Modifier.fillMaxSize().padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Icon(icon,contentDescription=title,tint=Teal,modifier=Modifier.size(30.dp));Spacer(Modifier.height(8.dp));Text(title,fontWeight=FontWeight.Medium,fontSize=14.sp)}
    }
}

private data class CustomerSummary(val person:PersonEntity,val balance:Long)
private fun balanceOf(events:List<FinancialEventEntity>)=events.fold(0L){b,e->when(e.eventType){EVENT_CUSTOMER_DEBT->b+e.amount;EVENT_CUSTOMER_PAYMENT->b-e.amount;else->b}}
private fun digits(s:String)=buildString { s.forEach{append(when(it){in '۰'..'۹'->'0'+(it-'۰');in '٠'..'٩'->'0'+(it-'٠');else->it})} }
private fun numeric(s:String)=digits(s).filter(Char::isDigit)
private fun money(n:Long)=String.format(Locale.US,"%,d",n)
private fun formatInput(s:String):String { val d=numeric(s); return if(d.isEmpty()) "" else try{money(d.toLong())}catch(_:Exception){d} }

/* Gregorian/Jalali conversion helpers; timestamps remain Unix milliseconds. */
private data class JDate(val y:Int,val m:Int,val d:Int)
private fun gregorianToJalali(gy:Int,gm:Int,gd:Int):JDate {
    val gdm=intArrayOf(0,31,59,90,120,151,181,212,243,273,304,334)
    var jy=gy-1600; var jm=gm-1; var jd=gd-1
    var gyear=gy
    val gy2=if(gm>2) gyear+1 else gyear
    var days=365*jy+(jy/4)-(jy/100)+(jy/400)+gdm[jm]+jd
    if(gm>2 && ((gy2%4==0 && gy2%100!=0)||gy2%400==0)) days++
    var jdays=days-79
    val jnp=jdays/12053
    jdays%=12053
    jy=979+33*jnp+4*(jdays/1461)
    jdays%=1461
    if(jdays>=366){jy+= (jdays-1)/365;jdays=(jdays-1)%365}
    if(jdays<186){jm=1+jdays/31;jd=1+jdays%31}else{jm=7+(jdays-186)/30;jd=1+(jdays-186)%30}
    return JDate(jy,jm,jd)
}
private fun jalaliToGregorian(jyIn:Int,jmIn:Int,jdIn:Int):Triple<Int,Int,Int>{
    var jy=jyIn-979; var jm=jmIn-1; var jd=jdIn-1
    var jday=365*jy+(jy/33)*8+(jy%33+3)/4
    jday+=if(jm<6) jm*31 else 186+(jm-6)*30
    jday+=jd
    var gday=jday+79
    var gy=1600+400*(gday/146097);gday%=146097
    var leap=true
    if(gday>=36525){gday--;gy+=100*(gday/36524);gday%=36524;if(gday>=365)gday++}
    gy+=4*(gday/1461);gday%=1461
    if(gday>=366){leap=false;gday--;gy+=gday/365;gday%=365}
    val monthDays=intArrayOf(31,if(leap)29 else 28,31,30,31,30,31,31,30,31,30,31)
    var gm=0
    while(gm<12 && gday>=monthDays[gm]){gday-=monthDays[gm];gm++}
    return Triple(gy,gm+1,gday+1)
}
private fun jDateFromTimestamp(ts:Long):JDate{
    val c=Calendar.getInstance();c.timeInMillis=ts
    return gregorianToJalali(c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH))
}
private fun jDateText(ts:Long):String{val j=jDateFromTimestamp(ts);return "%04d/%02d/%02d".format(Locale.US,j.y,j.m,j.d)}
private fun startTimestamp(j:JDate):Long?{
    if(j.y<1200||j.m !in 1..12||j.d !in 1..31)return null
    val (gy,gm,gd)=jalaliToGregorian(j.y,j.m,j.d)
    val c=Calendar.getInstance();c.clear();c.set(gy,gm-1,gd,0,0,0);c.set(Calendar.MILLISECOND,0)
    // Round-trip validation rejects impossible dates.
    if(jDateFromTimestamp(c.timeInMillis)!=j)return null
    return c.timeInMillis
}
private fun nextDay(ts:Long):Long{val c=Calendar.getInstance();c.timeInMillis=ts;c.add(Calendar.DAY_OF_MONTH,1);return c.timeInMillis}
private fun todayJ():JDate=jDateFromTimestamp(System.currentTimeMillis())

@Composable private fun JalaliDateDialog(initial:JDate,onSelect:(JDate)->Unit,onDismiss:()->Unit){
    var y by remember{mutableStateOf(initial.y.toString())};var m by remember{mutableStateOf(initial.m.toString())};var d by remember{mutableStateOf(initial.d.toString())};var err by remember{mutableStateOf("")}
    AlertDialog(onDismissRequest=onDismiss,title={Text("انتخاب تاریخ شمسی")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(y,{y=numeric(it)},label={Text("سال")},modifier=Modifier.weight(1f),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(m,{m=numeric(it)},label={Text("ماه")},modifier=Modifier.weight(1f),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number));OutlinedTextField(d,{d=numeric(it)},label={Text("روز")},modifier=Modifier.weight(1f),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))}
            Text("مثال: 1405 / 8 / 4",color=Muted,fontSize=12.sp)
            if(err.isNotBlank())Text(err,color=MaterialTheme.colorScheme.error)
        }
    },confirmButton={TextButton(onClick={val jd=JDate(y.toIntOrNull()?:0,m.toIntOrNull()?:0,d.toIntOrNull()?:0);if(startTimestamp(jd)==null)err="تاریخ واردشده معتبر نیست." else onSelect(jd)}){Text("تأیید")}},dismissButton={TextButton(onClick=onDismiss){Text("انصراف")}})
}
private fun dayStart(j:JDate)=startTimestamp(j)
private fun endExclusive(j:JDate):Long?=dayStart(j)?.let(::nextDay)

@Composable private fun CustomerBook(db:YaddarDatabase,modifier:Modifier=Modifier){
    val dao=remember(db){db.yaddarDao()};val scope=rememberCoroutineScope()
    var summaries by remember{mutableStateOf<List<CustomerSummary>>(emptyList())};var loading by remember{mutableStateOf(true)}
    var error by remember{mutableStateOf("")};var reload by remember{mutableIntStateOf(0)}
    var selected by remember{mutableStateOf<PersonEntity?>(null)};var add by remember{mutableStateOf(false)}
    var name by remember{mutableStateOf("")};var phone by remember{mutableStateOf("")};var formError by remember{mutableStateOf("")}
    var search by remember{mutableStateOf("")};var sort by remember{mutableStateOf("name")}
    var allReport by remember{mutableStateOf(false)}
    LaunchedEffect(reload){loading=true;try{summaries=dao.getPeopleByKind(CUSTOMER_KIND).map{CustomerSummary(it,balanceOf(dao.getCustomerLedgerEventsForPerson(it.id)))};error=""}catch(e:Exception){error=e.message?: "خطا"};loading=false}
    if(allReport){AllCustomerReport(summaries,onBack={allReport=false}) ;return}
    if(selected!=null){CustomerLedger(db,selected!!,modifier,{selected=null},{reload++});return}
    val filtered=summaries.filter{it.person.name.contains(search,true)||(it.person.phone?.contains(search)==true)}.let{list->
        when(sort){"debt"->list.sortedByDescending{it.balance.coerceAtLeast(0)};"credit"->list.sortedByDescending{(-it.balance).coerceAtLeast(0)};"status"->list.sortedBy{when{it.balance>0->0;it.balance<0->1;else->2}};else->list.sortedBy{it.person.name.lowercase()}}
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("دفتر حساب مشتریان",fontSize=23.sp,fontWeight=FontWeight.Bold,color=Teal)
        OutlinedTextField(search,{search=it},label={Text("جستجو نام یا شماره تماس")},leadingIcon={Icon(Icons.Default.Search,null)},modifier=Modifier.fillMaxWidth(),singleLine=true)
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){FilterChip(sort=="name",{sort="name"},label={Text("نام")});FilterChip(sort=="debt",{sort="debt"},label={Text("بیشترین بدهی")});FilterChip(sort=="credit",{sort="credit"},label={Text("بستانکاری")});FilterChip(sort=="status",{sort="status"},label={Text("وضعیت")})}
        Button(onClick={add=true},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Teal)){Icon(Icons.Default.PersonAdd,null);Spacer(Modifier.width(6.dp));Text("افزودن مشتری")}
        OutlinedButton(onClick={allReport=true},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Assessment,null);Spacer(Modifier.width(6.dp));Text("گزارش کلی مشتریان")}
        if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
        if(loading)CircularProgressIndicator()
        else if(filtered.isEmpty())Text(if(search.isNotEmpty())"نتیجه‌ای یافت نشد." else "هنوز مشتری ثبت نشده است.",color=Muted)
        else filtered.forEach{CustomerCard(it){selected=it.person}}
    }
    if (add) AlertDialog(
        onDismissRequest = { add = false },
        title = { Text("مشتری جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("نام") })
                OutlinedTextField(phone, { phone = it }, label = { Text("شماره تماس") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                if (formError.isNotBlank()) Text(formError, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) {
                    formError = "نام الزامی است."
                } else {
                    scope.launch {
                        try {
                            dao.insertPerson(PersonEntity(name = name.trim(), phone = phone.trim().ifBlank { null }, kind = CUSTOMER_KIND))
                            add = false
                            name = ""
                            phone = ""
                            reload++
                        } catch (e: Exception) {
                            formError = e.message ?: "خطا"
                        }
                    }
                }
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = { add = false }) { Text("لغو") } }
    )
}
@Composable private fun CustomerCard(s:CustomerSummary,onClick:()->Unit){
    val col=if(s.balance>0)Color(0xFFB7791F) else if(s.balance<0)Teal else Muted
    Surface(color=Color.White,shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth().clickable{onClick()}){Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
        Column(Modifier.weight(1f)){Text(s.person.name,fontWeight=FontWeight.Bold);s.person.phone?.takeIf{it.isNotBlank()}?.let{Text(it,color=Muted,fontSize=12.sp)};Text(if(s.balance>0)"بدهکار" else if(s.balance<0)"بستانکار" else "تسویه",color=col,fontSize=12.sp)}
        Column(horizontalAlignment=Alignment.End){Text(money(kotlin.math.abs(s.balance)),color=col,fontWeight=FontWeight.Bold);Text("تومان",fontSize=11.sp,color=Muted)}
        Icon(Icons.Default.ChevronLeft,null,tint=Muted)
    }}
}

@Composable private fun CustomerLedger(db:YaddarDatabase,customer:PersonEntity,modifier:Modifier=Modifier,onBack:()->Unit,onChanged:()->Unit){
    val dao=remember(db){db.yaddarDao()};val scope=rememberCoroutineScope()
    var events by remember(customer.id){mutableStateOf<List<FinancialEventEntity>>(emptyList())};var reload by remember{mutableIntStateOf(0)};var loading by remember{mutableStateOf(true)}
    var type by remember{mutableStateOf(EVENT_CUSTOMER_DEBT)};var amount by remember{mutableStateOf("")};var note by remember{mutableStateOf("")};var msg by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)}
    var editEvent by remember{mutableStateOf<FinancialEventEntity?>(null)};var deleteEvent by remember{mutableStateOf<FinancialEventEntity?>(null)}
    var report by remember{mutableStateOf(false)}
    LaunchedEffect(customer.id,reload){loading=true;try{events=dao.getCustomerLedgerEventsForPerson(customer.id);msg=""}catch(e:Exception){msg=e.message?: "خطا"};loading=false}
    val balance=balanceOf(events)
    if(report){CustomerPeriodReport(dao,customer,onBack={report=false});return}
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.Default.ArrowForward,"بازگشت")};Column{Text(customer.name,fontSize=22.sp,fontWeight=FontWeight.Bold,color=Teal);Text("دفتر گردش حساب",color=Muted)}}
        Surface(color=Color.White,shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text(if(balance>0)"مانده بدهی" else if(balance<0)"مانده بستانکاری" else "تسویه",color=Muted);Text("${money(kotlin.math.abs(balance))} تومان",fontSize=24.sp,fontWeight=FontWeight.Bold,color=if(balance>0)Color(0xFFB7791F) else Teal)}}
        Button(onClick={report=true},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.DateRange,null);Spacer(Modifier.width(6.dp));Text("گزارش دوره‌ای")}
        Text("ثبت تراکنش",fontWeight=FontWeight.Bold)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(type==EVENT_CUSTOMER_DEBT,{type=EVENT_CUSTOMER_DEBT},label={Text("بدهی")});FilterChip(type==EVENT_CUSTOMER_PAYMENT,{type=EVENT_CUSTOMER_PAYMENT},label={Text("دریافت")})}
        OutlinedTextField(amount,{amount=formatInput(it)},label={Text("مبلغ (تومان)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.fillMaxWidth())
        OutlinedTextField(note,{note=it},label={Text("شرح")},modifier=Modifier.fillMaxWidth())
        Button(enabled=!busy,onClick={val n=numeric(amount).toLongOrNull();if(n==null||n<=0)msg="مبلغ باید مثبت باشد." else{busy=true;scope.launch{try{dao.insertFinancialEvent(FinancialEventEntity(eventType=type,amount=n,personId=customer.id,timestamp=System.currentTimeMillis(),note=note.trim().ifBlank{null}));amount="";note="";reload++;onChanged();msg="ثبت شد."}catch(e:Exception){msg=e.message?: "خطا"};busy=false}}},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Teal)){Text(if(busy)"..." else "ثبت تراکنش")}
        if(msg.isNotBlank())Text(msg,color=if(msg=="ثبت شد.")Teal else MaterialTheme.colorScheme.error,fontSize=12.sp)
        HorizontalDivider();Text("تاریخچه",fontWeight=FontWeight.Bold)
        if(loading)CircularProgressIndicator() else events.forEach{LedgerRow(it,{editEvent=it},{deleteEvent=it})}
    }
    editEvent?.let { event ->
        EditEventDialog(
            e = event,
            onDismiss = { editEvent = null },
            onSave = { updated ->
                scope.launch {
                    try {
                        dao.updateFinancialEvent(updated)
                        editEvent = null
                        reload++
                        onChanged()
                    } catch (e: Exception) {
                        msg = "ویرایش ناموفق: ${e.message}"
                    }
                }
            }
        )
    }
    deleteEvent?.let { event ->
        AlertDialog(
            onDismissRequest = { deleteEvent = null },
            title = { Text("حذف تراکنش") },
            text = { Text("این تراکنش حذف شود؟") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            dao.deleteFinancialEvent(event.id)
                            deleteEvent = null
                            reload++
                            onChanged()
                        } catch (e: Exception) {
                            msg = e.message ?: "خطا"
                        }
                    }
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deleteEvent = null }) { Text("لغو") }
            }
        )
    }
}
@Composable private fun LedgerRow(e:FinancialEventEntity,onEdit:()->Unit,onDelete:()->Unit){
    Surface(color=Color.White,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()){Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f)){Text(if(e.eventType==EVENT_CUSTOMER_DEBT)"بدهی / خرید نسیه" else "دریافت",fontWeight=FontWeight.Medium);Text(jDateText(e.timestamp),color=Muted,fontSize=12.sp);e.note?.let{Text(it,color=Muted,fontSize=12.sp)};Text((if(e.eventType==EVENT_CUSTOMER_DEBT)"+" else "−")+money(e.amount)+" تومان",color=if(e.eventType==EVENT_CUSTOMER_DEBT)Color(0xFFB7791F) else Teal,fontWeight=FontWeight.Bold)}
        IconButton(onClick=onEdit){Icon(Icons.Default.Edit,"ویرایش")};IconButton(onClick=onDelete){Icon(Icons.Default.Delete,"حذف",tint=MaterialTheme.colorScheme.error)}
    }}
}
@Composable private fun EditEventDialog(e:FinancialEventEntity,onDismiss:()->Unit,onSave:(FinancialEventEntity)->Unit){
    var amount by remember { mutableStateOf(formatInput(e.amount.toString())) }
    var note by remember { mutableStateOf(e.note.orEmpty()) }
    var date by remember { mutableStateOf(jDateFromTimestamp(e.timestamp)) }
    var pick by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ویرایش تراکنش") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (e.eventType == EVENT_CUSTOMER_DEBT) "نوع: بدهی" else "نوع: دریافت")
                OutlinedTextField(value = amount, onValueChange = { amount = formatInput(it) }, label = { Text("مبلغ (تومان)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("شرح") })
                OutlinedButton(onClick = { pick = true }) { Text("تاریخ: ${date.y}/${date.m}/${date.d}") }
                if (err.isNotBlank()) Text(err, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val n = numeric(amount).toLongOrNull()
                val ts = startTimestamp(date)
                if (n == null || n <= 0 || ts == null) err = "مبلغ یا تاریخ نامعتبر"
                else onSave(e.copy(amount = n, note = note.trim().ifBlank { null }, timestamp = ts))
            }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("لغو") } }
    )
    if (pick) JalaliDateDialog(date, { date = it; pick = false }, { pick = false })
}
@Composable private fun CustomerPeriodReport(dao:YaddarDao,customer:PersonEntity,onBack:()->Unit){
    val scope=rememberCoroutineScope();var from by remember{mutableStateOf(todayJ())};var to by remember{mutableStateOf(todayJ())};var pickFrom by remember{mutableStateOf(false)};var pickTo by remember{mutableStateOf(false)};var data by remember{mutableStateOf<List<FinancialEventEntity>?>(null)};var opening by remember{mutableStateOf(0L)};var err by remember{mutableStateOf("")}
    val start=startTimestamp(from);val end=endExclusive(to)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.Default.ArrowForward,null)};Text("گزارش دوره‌ای ${customer.name}",fontWeight=FontWeight.Bold)}
        OutlinedButton(onClick={pickFrom=true},modifier=Modifier.fillMaxWidth()){Text("شروع: ${from.y}/${from.m}/${from.d}")}
        OutlinedButton(onClick={pickTo=true},modifier=Modifier.fillMaxWidth()){Text("پایان: ${to.y}/${to.m}/${to.d}")}
        Button(onClick={if(start==null||end==null||end<=start)err="بازه تاریخ معتبر نیست." else scope.launch{try{opening=dao.customerOpeningBalance(customer.id,start);data=dao.getCustomerLedgerEventsBetween(customer.id,start,end);err=""}catch(e:Exception){err=e.message?: "خطا"}},modifier=Modifier.fillMaxWidth()){Text("محاسبه گزارش")}
        if(err.isNotBlank())Text(err,color=MaterialTheme.colorScheme.error)
        data?.let{list->val debts=list.filter{it.eventType==EVENT_CUSTOMER_DEBT}.sumOf{it.amount};val payments=list.filter{it.eventType==EVENT_CUSTOMER_PAYMENT}.sumOf{it.amount};val closing=opening+debts-payments
            ReportValue("مانده ابتدای دوره",opening);ReportValue("مجموع بدهی",debts);ReportValue("مجموع دریافت",payments);ReportValue("مانده پایان دوره",closing)
            Text("تراکنش‌های دوره",fontWeight=FontWeight.Bold);list.forEach{ReportEventRow(it)}
            val report=buildString{append("گزارش حساب ${customer.name}\\nاز ${from.y}/${from.m}/${from.d} تا ${to.y}/${to.m}/${to.d}\\nمانده ابتدای دوره: ${money(opening)}\\nبدهی: ${money(debts)}\\nدریافت: ${money(payments)}\\nمانده پایان: ${money(closing)} تومان\\n\\n");list.forEach{append("${jDateText(it.timestamp)} | ${if(it.eventType==EVENT_CUSTOMER_DEBT)"بدهی" else "دریافت"} | ${money(it.amount)} | ${it.note.orEmpty()}\\n")}}
            ShareButton("اشتراک گزارش",report)
        }
    }
    if(pickFrom)JalaliDateDialog(from,{from=it;pickFrom=false;data=null},{pickFrom=false});if(pickTo)JalaliDateDialog(to,{to=it;pickTo=false;data=null},{pickTo=false})
}
@Composable private fun AllCustomerReport(summaries:List<CustomerSummary>,onBack:()->Unit){
    var sort by remember{mutableStateOf(false)}
    val ordered=if(sort)summaries.sortedByDescending{it.balance}else summaries.sortedBy{it.person.name.lowercase()}
    val debt=ordered.sumOf{it.balance.coerceAtLeast(0)};val credit=ordered.sumOf{(-it.balance).coerceAtLeast(0)}
    val report=buildString{append("گزارش کلی مشتریان\\n\\n");ordered.forEach{append("${it.person.name} | ${it.person.phone.orEmpty()} | ${if(it.balance>0)"بدهکار" else if(it.balance<0)"بستانکار" else "تسویه"} | ${money(kotlin.math.abs(it.balance))} تومان\\n")};append("\\nمجموع بدهکاری: ${money(debt)}\\nمجموع بستانکاری: ${money(credit)}")}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Row(verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.Default.ArrowForward,null)};Text("گزارش کلی مشتریان",fontWeight=FontWeight.Bold)};Button(onClick={sort=!sort},modifier=Modifier.fillMaxWidth()){Text(if(sort)"مرتب‌سازی نام" else "مرتب‌سازی مانده")};ReportValue("مجموع بدهکاری",debt);ReportValue("مجموع بستانکاری",credit);ordered.forEach{CustomerCard(it,{})};ShareButton("اشتراک گزارش",report)}
}
@Composable private fun ReportValue(label:String,value:Long){Surface(color=Color.White,shape=RoundedCornerShape(12.dp),modifier=Modifier.fillMaxWidth()){Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween){Text(label);Text("${money(kotlin.math.abs(value))} تومان",fontWeight=FontWeight.Bold,color=if(value<0)Teal else Color(0xFFB7791F))}}}
@Composable private fun ShareButton(label:String,content:String){val ctx=androidx.compose.ui.platform.LocalContext.current;Button(onClick={val i=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,content);ctx.startActivity(Intent.createChooser(i,label))},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Share,null);Spacer(Modifier.width(6.dp));Text(label)}}
@Composable private fun AllCustomerReport(summaries:List<CustomerSummary>,onBack:()->Unit){
    var sort by remember{mutableStateOf(false)}
    val ordered=if(sort)summaries.sortedByDescending{it.balance}else summaries.sortedBy{it.person.name.lowercase()}
    val debt=ordered.sumOf{it.balance.coerceAtLeast(0)};val credit=ordered.sumOf{(-it.balance).coerceAtLeast(0)}
    val report=buildString{append("گزارش کلی مشتریان

");ordered.forEach{append("${it.person.name} | ${it.person.phone.orEmpty()} | ${if(it.balance>0)"بدهکار" else if(it.balance<0)"بستانکار" else "تسویه"} | ${money(kotlin.math.abs(it.balance))} تومان
")};append("
مجموع بدهکاری: ${money(debt)}
مجموع بستانکاری: ${money(credit)}")}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Row(verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.Default.ArrowForward,null)};Text("گزارش کلی مشتریان",fontWeight=FontWeight.Bold)};Button(onClick={sort=!sort},modifier=Modifier.fillMaxWidth()){Text(if(sort)"مرتب‌سازی نام" else "مرتب‌سازی مانده")};ReportValue("مجموع بدهکاری",debt);ReportValue("مجموع بستانکاری",credit);ordered.forEach{CustomerCard(it,{})};ShareButton("اشتراک گزارش",report)}
}

@Composable private fun ReportEventRow(e:FinancialEventEntity){
    Surface(color=Color.White,shape=RoundedCornerShape(12.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){Text(if(e.eventType==EVENT_CUSTOMER_DEBT)"بدهی" else "دریافت",fontWeight=FontWeight.Medium);Text(jDateText(e.timestamp),color=Muted,fontSize=12.sp);Text((if(e.eventType==EVENT_CUSTOMER_DEBT)"+" else "−")+money(e.amount)+" تومان");e.note?.takeIf{it.isNotBlank()}?.let{Text(it,color=Muted,fontSize=12.sp)}}}
}

@Composable private fun ProductBook(db: YaddarDatabase, modifier: Modifier = Modifier) {
    val dao = remember(db) { db.yaddarDao() }
    val scope = rememberCoroutineScope()
    var products by remember { mutableStateOf<List<ProductEntity>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var lowStockOnly by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<ProductEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    LaunchedEffect(reload) { try { products = dao.getProducts(); error = "" } catch(e: Exception) { error = e.message ?: "خطا" } }
    val filtered = products.filter { it.name.contains(search, true) && (!lowStockOnly || it.quantity <= it.minimumStock) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مدیریت کالا و موجودی", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Teal)
        OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("جستجوی کالا") }, leadingIcon = { Icon(Icons.Default.Search, null) })
        FilterChip(selected=lowStockOnly,onClick={lowStockOnly=!lowStockOnly},label={Text(if(lowStockOnly) "نمایش همه کالاها" else "فقط کالاهای کم‌موجود")},modifier=Modifier.fillMaxWidth())
        Surface(color=Color.White,shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
            Text("تعداد کالا: ${products.size}",fontWeight=FontWeight.Bold)
            Text("مجموع موجودی: ${products.sumOf { it.quantity }}",color=Muted)
        }}
        Button(onClick={adding=true},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Teal)){Icon(Icons.Default.Add,null);Spacer(Modifier.width(6.dp));Text("ثبت کالای جدید")}
        if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
        if(filtered.isEmpty()) Text(if(products.isEmpty())"هنوز کالایی ثبت نشده است." else "کالایی با این فیلتر یافت نشد.",color=Muted)
        filtered.forEach { p ->
            Surface(color=Color.White,shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text(p.name,fontWeight=FontWeight.Bold,fontSize=17.sp)
                    Text("موجودی: ${p.quantity} ${p.unit} | حداقل: ${p.minimumStock} ${p.unit}",color=if(p.quantity<=p.minimumStock)Color(0xFFB7791F) else Muted)
                    Text("خرید: ${money(p.purchasePrice)} تومان   فروش: ${money(p.salePrice)} تومان",fontSize=13.sp)
                    Row(horizontalArrangement=Arrangement.End,modifier=Modifier.fillMaxWidth()) {
                        TextButton(onClick={editing=p}){Icon(Icons.Default.Edit,null);Text("ویرایش")}
                        TextButton(onClick={ scope.launch { try{dao.deleteProduct(p.id);reload++}catch(e:Exception){error=e.message?: "خطا"} } }) {Icon(Icons.Default.Delete,null);Text("حذف") }
                    }
                }
            }
        }
    }
    if(adding) ProductEditorDialog(null,{adding=false},{newP->scope.launch{try{dao.insertProduct(newP);adding=false;reload++}catch(e:Exception){error=e.message?: "خطا"}}})
    editing?.let { p -> ProductEditorDialog(p,{editing=null},{updated->scope.launch{try{dao.updateProduct(updated);editing=null;reload++}catch(e:Exception){error=e.message?: "خطا"}}}) }
}
@Composable private fun ProductEditorDialog(existing: ProductEntity?,onDismiss:()->Unit,onSave:(ProductEntity)->Unit) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var unit by remember { mutableStateOf(existing?.unit ?: "عدد") }
    var purchase by remember { mutableStateOf(formatInput(existing?.purchasePrice?.toString().orEmpty())) }
    var sale by remember { mutableStateOf(formatInput(existing?.salePrice?.toString().orEmpty())) }
    var qty by remember { mutableStateOf(existing?.quantity?.toString().orEmpty()) }
    var minimum by remember { mutableStateOf(existing?.minimumStock?.toString().orEmpty()) }
    var error by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest=onDismiss,title={Text(if(existing==null)"کالای جدید" else "ویرایش کالا")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(name,{name=it},label={Text("نام کالا")},singleLine=true)
            OutlinedTextField(unit,{unit=it},label={Text("واحد")},singleLine=true)
            OutlinedTextField(purchase,{purchase=formatInput(it)},label={Text("قیمت خرید (تومان)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(sale,{sale=formatInput(it)},label={Text("قیمت فروش (تومان)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(qty,{qty=it.filter{ch->ch.isDigit()||ch=='.'}},label={Text("موجودی")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(minimum,{minimum=it.filter{ch->ch.isDigit()||ch=='.'}},label={Text("حداقل موجودی")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
        }
    },confirmButton={TextButton(onClick={
        val q=qty.toDoubleOrNull();val min=minimum.toDoubleOrNull()?:0.0;val buy=numeric(purchase).toLongOrNull()?:0L;val sell=numeric(sale).toLongOrNull()?:0L
        if(name.isBlank()||q==null||q<0||min<0)error="نام و مقدار موجودی معتبر لازم است."
        else onSave(ProductEntity(id=existing?.id?:0,name=name.trim(),unit=unit.ifBlank{"عدد"},purchasePrice=buy,salePrice=sell,quantity=q,minimumStock=min,isActive=existing?.isActive?:true))
    }){Text("ذخیره")}},dismissButton={TextButton(onClick=onDismiss){Text("لغو")}})
}


private data class DraftLine(val product: ProductEntity, val quantity: Double, val unitPrice: Long) { val total: Long get() = (quantity * unitPrice).toLong() }

@Composable private fun InvoiceBook(db: YaddarDatabase, modifier: Modifier = Modifier) {
    val dao=remember(db){db.yaddarDao()};val scope=rememberCoroutineScope()
    var type by remember{mutableStateOf("SALE")};var products by remember{mutableStateOf<List<ProductEntity>>(emptyList())};var people by remember{mutableStateOf<List<PersonEntity>>(emptyList())}
    var person by remember{mutableStateOf<PersonEntity?>(null)};var product by remember{mutableStateOf<ProductEntity?>(null)};var qty by remember{mutableStateOf("1")};var price by remember{mutableStateOf("")};var paid by remember{mutableStateOf("")};var note by remember{mutableStateOf("")};var lines by remember{mutableStateOf<List<DraftLine>>(emptyList())}
    var pickProduct by remember{mutableStateOf(false)};var pickPerson by remember{mutableStateOf(false)};var msg by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)}
    LaunchedEffect(Unit){products=dao.getProducts();people=dao.getPeople()}
    val total=lines.sumOf{it.total};val paidN=numeric(paid).toLongOrNull()?:0L
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("ثبت فاکتور",fontSize=24.sp,fontWeight=FontWeight.Bold,color=Teal)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(type=="SALE",{type="SALE";lines=emptyList();paid=""},label={Text("فروش")});FilterChip(type=="PURCHASE",{type="PURCHASE";lines=emptyList();paid=""},label={Text("خرید")})}
        OutlinedButton(onClick={pickPerson=true},modifier=Modifier.fillMaxWidth()){Text(person?.name?:if(type=="SALE")"انتخاب مشتری (اختیاری)" else "انتخاب فروشنده (اختیاری)")}
        OutlinedButton(onClick={pickProduct=true},modifier=Modifier.fillMaxWidth()){Text(product?.name?:"انتخاب کالا")}
        product?.let{p->
            Text("موجودی: ${p.quantity} ${p.unit}",color=Muted)
            OutlinedTextField(qty,{qty=it.filter{ch->ch.isDigit()||ch=='.'}},label={Text("مقدار")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(price,{price=formatInput(it)},label={Text("قیمت واحد (تومان)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            Button(onClick={val q=qty.toDoubleOrNull();val pr=numeric(price).toLongOrNull();if(q==null||q<=0||pr==null||pr<=0)msg="مقدار و قیمت معتبر وارد کنید." else if(type=="SALE"&&p.quantity<q)msg="موجودی کافی نیست." else{lines=lines+DraftLine(p,q,pr);product=null;qty="1";price="";msg=""}},modifier=Modifier.fillMaxWidth()){Text("افزودن به فاکتور")}
        }
        lines.forEachIndexed{index,line->Surface(color=Color.White,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()){Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(line.product.name,fontWeight=FontWeight.Bold);Text("${line.quantity} ${line.product.unit} × ${money(line.unitPrice)} = ${money(line.total)} تومان",fontSize=13.sp,color=Muted)};IconButton(onClick={lines=lines.filterIndexed{i,_->i!=index}}){Icon(Icons.Default.Delete,"حذف")}}}}
        if(lines.isNotEmpty()){
            Text("جمع فاکتور: ${money(total)} تومان",fontSize=20.sp,fontWeight=FontWeight.Bold,color=Teal)
            OutlinedTextField(paid,{paid=formatInput(it)},label={Text(if(type=="SALE")"مبلغ دریافت‌شده" else "مبلغ پرداخت‌شده (تومان)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            OutlinedTextField(note,{note=it},label={Text("شرح")})
            Button(enabled=!busy&&paidN<=total,onClick={if(lines.groupBy{it.product.id}.any{(_,group)->type=="SALE"&&group.sumOf{it.quantity}>group.first().product.quantity})msg="موجودی یکی از کالاها کافی نیست." else{busy=true;scope.launch{try{db.withTransaction{
                val docId=dao.insertDocument(FinancialDocumentEntity(type=type,personId=person?.id,subtotal=total,total=total,paid=paidN,createdAt=System.currentTimeMillis(),note=note.trim().ifBlank{null}))
                dao.insertDocumentItems(lines.map{DocumentItemEntity(documentId=docId,productId=it.product.id,name=it.product.name,quantity=it.quantity,unitPrice=it.unitPrice,lineTotal=it.total)})
                lines.forEach{dao.adjustProductStock(it.product.id,if(type=="SALE")-it.quantity else it.quantity)}
                if(type=="SALE"&&person!=null){if(total>0)dao.insertFinancialEvent(FinancialEventEntity(eventType=EVENT_CUSTOMER_DEBT,amount=total,personId=person!!.id,relatedDocumentId=docId,timestamp=System.currentTimeMillis(),note="فاکتور فروش"));if(paidN>0)dao.insertFinancialEvent(FinancialEventEntity(eventType=EVENT_CUSTOMER_PAYMENT,amount=paidN,personId=person!!.id,relatedDocumentId=docId,timestamp=System.currentTimeMillis(),note="دریافت فاکتور فروش"))}else if(type=="PURCHASE"&&person!=null){val remainder=total-paidN;if(total>0)dao.insertFinancialEvent(FinancialEventEntity(eventType="SUPPLIER_DEBT",amount=total,personId=person!!.id,relatedDocumentId=docId,timestamp=System.currentTimeMillis(),note="مانده فاکتور خرید"));if(paidN>0)dao.insertFinancialEvent(FinancialEventEntity(eventType="SUPPLIER_PAYMENT",amount=paidN,personId=person!!.id,relatedDocumentId=docId,timestamp=System.currentTimeMillis(),note="پرداخت فاکتور خرید"))}
            };lines=emptyList();person=null;paid="";note="";products=dao.getProducts();msg="فاکتور با موفقیت ثبت شد."}catch(e:Exception){msg="خطا در ثبت: ${e.message}"};busy=false}}},modifier=Modifier.fillMaxWidth()){Text(if(busy)"در حال ثبت..." else "ثبت نهایی")}
        }
        if(msg.isNotBlank())Text(msg,color=if(msg.contains("موفقیت"))Teal else MaterialTheme.colorScheme.error)
    }
    if(pickProduct)AlertDialog(onDismissRequest={pickProduct=false},title={Text("انتخاب کالا")},text={Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())){products.forEach{p->TextButton(onClick={product=p;price=formatInput((if(type=="SALE")p.salePrice else p.purchasePrice).toString());pickProduct=false}){Text("${p.name} (${p.quantity} ${p.unit})")}}}},confirmButton={TextButton(onClick={pickProduct=false}){Text("بستن")}})
    if(pickPerson)AlertDialog(onDismissRequest={pickPerson=false},title={Text("انتخاب شخص")},text={Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())){TextButton(onClick={person=null;pickPerson=false}){Text("بدون انتخاب")};people.forEach{p->TextButton(onClick={person=p;pickPerson=false}){Text(p.name)}}}},confirmButton={TextButton(onClick={pickPerson=false}){Text("بستن")}})
}


@Composable private fun SupplierBook(db: YaddarDatabase, modifier: Modifier = Modifier) {
    val dao = remember(db) { db.yaddarDao() }
    val scope = rememberCoroutineScope()
    var suppliers by remember { mutableStateOf<List<PersonEntity>>(emptyList()) }
    var balances by remember { mutableStateOf<Map<Long, Long>>(emptyMap()) }
    var reload by remember { mutableIntStateOf(0) }
    var add by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<PersonEntity?>(null) }

    LaunchedEffect(reload) {
        suppliers = dao.getPeopleByKind("SUPPLIER")
        balances = suppliers.associate { p -> p.id to supplierBalance(dao.getSupplierLedgerEvents(p.id)) }
    }

    if (selected != null) {
        SupplierLedger(db, selected!!, modifier, { selected = null }, { reload++ })
        return
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("دفتر فروشندگان", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Teal)
        Button(onClick = { add = true }, modifier = Modifier.fillMaxWidth()) { Text("افزودن فروشنده") }
        if (suppliers.isEmpty()) Text("فروشنده‌ای ثبت نشده است.", color = Muted)
        suppliers.forEach { p ->
            val b = balances[p.id] ?: 0L
            Surface(color = Color.White, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { selected = p }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.name, fontWeight = FontWeight.Bold)
                        p.phone?.let { Text(it, color = Muted) }
                        Text(if (b > 0) "بدهی شما به فروشنده" else if (b < 0) "طلب شما از فروشنده" else "تسویه", color = Muted, fontSize = 12.sp)
                    }
                    Text("${money(kotlin.math.abs(b))} تومان", fontWeight = FontWeight.Bold, color = if (b > 0) Color(0xFFB7791F) else Teal)
                }
            }
        }
    }

    if (add) {
        AlertDialog(
            onDismissRequest = { add = false },
            title = { Text("فروشنده جدید") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("نام") })
                    OutlinedTextField(phone, { phone = it }, label = { Text("شماره تماس") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        scope.launch {
                            dao.insertPerson(PersonEntity(name = name.trim(), phone = phone.trim().ifBlank { null }, kind = "SUPPLIER"))
                            name = ""
                            phone = ""
                            add = false
                            reload++
                        }
                    }
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { add = false }) { Text("لغو") } }
        )
    }
}

private fun supplierBalance(events: List<FinancialEventEntity>) = events.fold(0L) { b, e ->
    when (e.eventType) {
        "SUPPLIER_DEBT" -> b + e.amount
        "SUPPLIER_PAYMENT" -> b - e.amount
        else -> b
    }
}

@Composable
private fun SupplierLedger(db: YaddarDatabase, supplier: PersonEntity, modifier: Modifier = Modifier, onBack: () -> Unit, onChanged: () -> Unit) {
    val dao = remember(db) { db.yaddarDao() }
    val scope = rememberCoroutineScope()
    var events by remember { mutableStateOf<List<FinancialEventEntity>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    var type by remember { mutableStateOf("SUPPLIER_DEBT") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }

    LaunchedEffect(reload) { events = dao.getSupplierLedgerEvents(supplier.id) }
    val balance = supplierBalance(events)

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowForward, null) }
            Text(supplier.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Teal)
        }
        ReportValue(if (balance >= 0) "مانده بدهی به فروشنده" else "طلب از فروشنده", balance)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(type == "SUPPLIER_DEBT", { type = "SUPPLIER_DEBT" }, label = { Text("ثبت بدهی") })
            FilterChip(type == "SUPPLIER_PAYMENT", { type = "SUPPLIER_PAYMENT" }, label = { Text("ثبت پرداخت") })
        }
        OutlinedTextField(amount, { amount = formatInput(it) }, label = { Text("مبلغ (تومان)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        OutlinedTextField(note, { note = it }, label = { Text("شرح") })
        Button(onClick = {
            val n = numeric(amount).toLongOrNull()
            if (n == null || n <= 0) {
                msg = "مبلغ معتبر نیست."
            } else {
                scope.launch {
                    dao.insertFinancialEvent(FinancialEventEntity(eventType = type, amount = n, personId = supplier.id, timestamp = System.currentTimeMillis(), note = note.ifBlank { null }))
                    amount = ""
                    note = ""
                    reload++
                    onChanged()
                    msg = "ثبت شد."
                }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("ثبت") }
        if (msg.isNotBlank()) Text(msg, color = Teal)
        events.forEach { e ->
            LedgerRow(e.copy(eventType = if (e.eventType == "SUPPLIER_DEBT") EVENT_CUSTOMER_DEBT else EVENT_CUSTOMER_PAYMENT), {}, {})
        }
    }
}

 
@Composable private fun ExpenseBook(db:YaddarDatabase, modifier:Modifier=Modifier){
 val dao=remember(db){db.yaddarDao()};val scope=rememberCoroutineScope();var expenses by remember{mutableStateOf<List<ExpenseEntity>>(emptyList())};var reload by remember{mutableIntStateOf(0)};var add by remember{mutableStateOf(false)};var error by remember{mutableStateOf("")}
 LaunchedEffect(reload){try{expenses=dao.getExpenses();error=""}catch(e:Exception){error=e.message?: "خطا"}}
 val total=expenses.filter{it.isPaid}.sumOf{it.amount};val unpaid=expenses.filter{!it.isPaid}.sumOf{it.amount}
 Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 Text("مدیریت هزینه‌های مغازه",fontSize=23.sp,fontWeight=FontWeight.Bold,color=Teal)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){SummaryCard("پرداخت‌شده",money(total)+" تومان",Modifier.weight(1f));SummaryCard("پرداخت‌نشده",money(unpaid)+" تومان",Modifier.weight(1f),Color(0xFFB7791F))}
 Button(onClick={add=true},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Add,null);Spacer(Modifier.width(6.dp));Text("ثبت هزینه جدید")}
 if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
 if(expenses.isEmpty())Text("هنوز هزینه‌ای ثبت نشده است.",color=Muted)
 expenses.forEach{e->Surface(color=Color.White,shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){Text(e.title,fontWeight=FontWeight.Bold);Text(e.category+" • "+e.dateText,fontSize=12.sp,color=Muted);Text(money(e.amount)+" تومان",fontWeight=FontWeight.Bold,color=Teal);Text(if(e.isPaid)"پرداخت‌شده" else "پرداخت‌نشده",color=if(e.isPaid)Teal else Color(0xFFB7791F));Text("روش پرداخت: "+e.paymentMethod,fontSize=12.sp,color=Muted);e.recipient?.let{Text("طرف حساب: "+it,fontSize=12.sp)};e.receiptNumber?.let{Text("رسید: "+it,fontSize=12.sp)};e.note?.let{Text(it,fontSize=13.sp)};TextButton(onClick={scope.launch{dao.deleteExpense(e.id);reload++}}){Text("حذف")}}}}
 }
 if(add)ExpenseDialog({add=false}){item->scope.launch{try{dao.insertExpense(item);add=false;reload++}catch(e:Exception){error=e.message?: "خطا"}}}
}
@Composable private fun ExpenseDialog(onDismiss:()->Unit,onSave:(ExpenseEntity)->Unit){
 var title by remember{mutableStateOf("")};var category by remember{mutableStateOf("سایر")};var amount by remember{mutableStateOf("")};var date by remember{mutableStateOf(jDateText(System.currentTimeMillis()))};var recipient by remember{mutableStateOf("")};var method by remember{mutableStateOf("نقدی")};var receipt by remember{mutableStateOf("")};var paid by remember{mutableStateOf(true)};var note by remember{mutableStateOf("")};var error by remember{mutableStateOf("")}
 val categories=listOf("آب","برق","گاز","تلفن و اینترنت","اجاره","مالیات","حقوق","حمل‌ونقل","تعمیرات","سایر")
 AlertDialog(onDismissRequest=onDismiss,title={Text("ثبت هزینه")},text={Column(Modifier.heightIn(max=520.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
 OutlinedTextField(title,{title=it},label={Text("عنوان هزینه")},singleLine=true)
 categories.forEach{FilterChip(category==it,{category=it},label={Text(it)})}
 OutlinedTextField(amount,{amount=formatInput(it)},label={Text("مبلغ (تومان)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
 OutlinedTextField(date,{date=it},label={Text("تاریخ شمسی")},singleLine=true)
 OutlinedTextField(recipient,{recipient=it},label={Text("طرف حساب (اختیاری)")})
 Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("نقدی","کارت","بانکی","سایر").forEach{FilterChip(method==it,{method=it},label={Text(it)})}}
 OutlinedTextField(receipt,{receipt=it},label={Text("شماره رسید/سند (اختیاری)")})
 Row(verticalAlignment=Alignment.CenterVertically){Checkbox(paid,{paid=it});Text(if(paid)"پرداخت‌شده" else "پرداخت‌نشده")}
 OutlinedTextField(note,{note=it},label={Text("توضیحات")});if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
 }},confirmButton={TextButton(onClick={val n=numeric(amount).toLongOrNull();val raw=date.split('/');val jd=if(raw.size==3)JDate(numeric(raw[0]).toIntOrNull()?:0,numeric(raw[1]).toIntOrNull()?:0,numeric(raw[2]).toIntOrNull()?:0)else null;val ts=jd?.let{startTimestamp(it)};if(title.isBlank()||n==null||n<=0||ts==null)error="عنوان، مبلغ و تاریخ معتبر وارد کنید." else onSave(ExpenseEntity(title=title.trim(),category=category,amount=n,dateText=date.trim(),timestamp=ts,recipient=recipient.trim().ifBlank{null},paymentMethod=method,receiptNumber=receipt.trim().ifBlank{null},isPaid=paid,note=note.trim().ifBlank{null}))}){Text("ذخیره")}},dismissButton={TextButton(onClick=onDismiss){Text("لغو")}})
}

@Composable
private fun ComingSoon(name: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.Construction, contentDescription = null, tint = Teal, modifier = Modifier.size(48.dp))
            Text(name, fontSize = 22.sp)
            Text("این بخش در مرحله توسعه قرار دارد.", color = Color.Gray)
        }
    }
}
