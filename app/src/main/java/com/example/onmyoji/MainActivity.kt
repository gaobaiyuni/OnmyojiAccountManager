package com.example.onmyoji

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.blur
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.onmyoji.data.*

private val Ink = Color(0xFF49345D)
private val Purple = Color(0xFF76518C)
private val Gold = Color(0xFFA27C39)
private val Page = Color(0xFFF0EAF5)
private val Soft = Color(0xFFF8F5FA)
private val Muted = Color(0xFF927F9E)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); val db=AppDb(this); setContent { ManagerApp(db) } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun ManagerApp(db: AppDb) {
    var page by remember { mutableStateOf("总览") }
    var refresh by remember { mutableIntStateOf(0) }
    var selectedId by remember { mutableLongStateOf(0L) }
    val roles = remember(refresh) { db.roles() }
    LaunchedEffect(roles, selectedId) { if (selectedId==0L && roles.isNotEmpty()) selectedId=roles.first().id; if(roles.none{it.id==selectedId}) selectedId=roles.firstOrNull()?.id ?: 0L }
    val current = roles.firstOrNull { it.id==selectedId }
    var notice by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Role?>(null) }
    MaterialTheme(colorScheme=lightColorScheme(primary=Purple,secondary=Gold,background=Page,surface=Color.White,onSurface=Ink)) {
      Box(Modifier.fillMaxSize()) {
        Column((Modifier.fillMaxSize().background(Page).padding(14.dp)).then(if(pendingDelete!=null) Modifier.blur(5.dp) else Modifier)) {
            Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                Column { Text("ONMYOJI · COLLECTION",fontSize=10.sp,color=Muted,fontWeight=FontWeight.Bold); Text("阴阳师多账号管家",fontSize=22.sp,color=Ink,fontWeight=FontWeight.Bold); Text("雅致和风 · 轻盈紫金",fontSize=12.sp,color=Muted) }
                Surface(color=Color(0xFFE4D5EC),shape=RoundedCornerShape(16.dp)){ Icon(Icons.Default.LocalFlorist,null,tint=Purple,modifier=Modifier.padding(13.dp).size(27.dp)) }
            }
            // 角色选择器只对需要按单角色查看/登记数据的资源、碎片模块显示。
            if (page == "资源" || page == "碎片") {
                Spacer(Modifier.height(12.dp))
                CardBox {
                    Text("当前管理角色",fontSize=12.sp,color=Muted)
                    if(current!=null) {
                        Text(current.name,fontSize=20.sp,color=Ink,fontWeight=FontWeight.Bold)
                        Text("${current.type} · ${current.login} · ${current.server}",fontSize=12.sp,color=Muted)
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(expanded=expanded,onExpandedChange={expanded=it}) {
                            OutlinedTextField(value="${current.type} · ${current.login} · ${current.server} · ${current.name}",onValueChange={},readOnly=true,modifier=Modifier.menuAnchor().fillMaxWidth(),trailingIcon={ExposedDropdownMenuDefaults.TrailingIcon(expanded)})
                            ExposedDropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) { roles.forEach { r-> DropdownMenuItem(text={Text("${r.type} · ${r.login} · ${r.server} · ${r.name}")},onClick={selectedId=r.id;expanded=false}) } }
                        }
                    } else Text("请先在账号管理中添加角色",color=Muted)
                }
            }
            if(notice.isNotBlank()) { Spacer(Modifier.height(7.dp)); Text(notice,color=Purple,fontSize=12.sp); }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.weight(1f)) {
                when(page) {
                    "总览" -> Overview(db,roles,refresh,onGo={page=it})
                    "账号" -> Accounts(db,roles,refresh,{refresh++},{notice=it},{pendingDelete=it})
                    "资源" -> Resources(db,current,refresh,{refresh++},{notice=it})
                    "碎片" -> Shards(db,current,refresh,{refresh++},{notice=it})
                    else -> Summary(db,refresh)
                }
            }
            NavigationBar(containerColor=Color(0xFFE7DCEC),contentColor=Purple) {
                listOf("总览","账号","资源","碎片","汇总").forEachIndexed { i,label ->
                    val icon=listOf(Icons.Default.Dashboard,Icons.Default.People,Icons.Default.Diamond,Icons.Default.AutoAwesome,Icons.Default.BarChart)[i]
                    NavigationBarItem(selected=page==if(label=="汇总")"碎片汇总" else label,onClick={page=if(label=="汇总")"碎片汇总" else label},icon={Icon(icon,null)},label={Text(label,fontSize=10.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Purple,selectedTextColor=Purple,indicatorColor=Color.White,unselectedIconColor=Muted,unselectedTextColor=Muted))
                }
            }
        }
        if(pendingDelete!=null) {
            val target=pendingDelete!!
            Dialog(onDismissRequest={pendingDelete=null}, properties=DialogProperties(usePlatformDefaultWidth=false)) {
                Surface(color=Color(0xFFFFFCFF),shape=RoundedCornerShape(24.dp),tonalElevation=8.dp,shadowElevation=18.dp,modifier=Modifier.fillMaxWidth(0.88f)) {
                    Column(Modifier.padding(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Surface(color=Color(0xFFF0E5F5),shape=RoundedCornerShape(50.dp)) { Icon(Icons.Default.DeleteForever,null,tint=Color(0xFF9C5367),modifier=Modifier.padding(12.dp).size(28.dp)) }
                        Text("确认删除角色？",fontSize=20.sp,fontWeight=FontWeight.Bold,color=Ink)
                        Text("即将删除「${target.name}」及其关联的资源记录、碎片库存和三花标记。此操作无法撤销。",fontSize=14.sp,color=Muted)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick={pendingDelete=null},modifier=Modifier.weight(1f),shape=RoundedCornerShape(14.dp)) { Text("取消",color=Purple) }
                            Button(onClick={db.deleteRole(target.id);if(selectedId==target.id)selectedId=0L;refresh++;pendingDelete=null;notice="角色及关联记录已删除"},modifier=Modifier.weight(1f),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF9C5367)),shape=RoundedCornerShape(14.dp)) { Text("确认删除") }
                        }
                    }
                }
            }
        }
      }
    }
}

@Composable private fun CardBox(content:@Composable ColumnScope.()->Unit) { Card(colors=CardDefaults.cardColors(containerColor=Color.White),shape=RoundedCornerShape(18.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Color(0xFFE7DDED)),modifier=Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content) } }
@Composable private fun SoftBox(content:@Composable ColumnScope.()->Unit) { Surface(color=Soft,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp),content=content) } }
@Composable private fun SectionTitle(title:String,sub:String="") { Text(title,color=Ink,fontSize=18.sp,fontWeight=FontWeight.Bold); if(sub.isNotBlank()) Text(sub,color=Muted,fontSize=12.sp) }

@Composable private fun Overview(db:AppDb,roles:List<Role>,refresh:Int,onGo:(String)->Unit) {
    val yugui=remember(refresh,roles){roles.sumOf { db.resources(it.id).filter{r->r.type=="勾玉"}.sumOf{r->r.amount} }}
    val flowers=roles.count{it.flower}
    val shardCount=remember(refresh,roles){roles.sumOf{db.shards(it.id).size}}
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { SectionTitle("今日总览") }
        item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { Stat("管理角色",roles.size.toString(),Modifier.weight(1f));Stat("三花好友",flowers.toString(),Modifier.weight(1f)) } }
        item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { Stat("勾玉登记总量",yugui.toString(),Modifier.weight(1f));Stat("碎片库存种类",shardCount.toString(),Modifier.weight(1f)) } }
        item { CardBox { SectionTitle("快捷入口"); Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){ listOf("账号","资源","碎片","碎片汇总").forEach{ OutlinedButton(onClick={onGo(it)},modifier=Modifier.weight(1f),contentPadding=PaddingValues(4.dp)){Text(it,fontSize=11.sp)} } } } }
        item { CardBox { Text("使用提示",fontWeight=FontWeight.Bold,color=Ink);Text("先建立角色，再登记资源和碎片。每条记录按角色 ID 关联，同名角色也不会串号。",color=Muted,fontSize=13.sp) } }
    }
}
@Composable private fun Stat(title:String,value:String,modifier:Modifier=Modifier) { Card(modifier,colors=CardDefaults.cardColors(containerColor=Color.White),border=androidx.compose.foundation.BorderStroke(1.dp,Color(0xFFE7DDED)),shape=RoundedCornerShape(16.dp)){Column(Modifier.padding(12.dp)){Text(title,color=Muted,fontSize=11.sp);Text(value,color=Gold,fontSize=24.sp,fontWeight=FontWeight.Bold)}} }

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Accounts(db:AppDb,roles:List<Role>,refresh:()->Unit,onNotice:(String)->Unit,onRequestDelete:(Role)->Unit) {
    var type by remember { mutableStateOf("官服") }; var login by remember { mutableStateOf("手机号A") }; var platform by remember { mutableStateOf("OPPO") }; var server by remember { mutableStateOf("") }; var name by remember { mutableStateOf("") }
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { CardBox { SectionTitle("添加角色","同一登录标识下，一个区服只能创建一个角色")
            Row { FilterChip(type=="官服",{type="官服";login="手机号A"},label={Text("官服")});Spacer(Modifier.width(8.dp));FilterChip(type=="渠道服",{type="渠道服";login=platform},label={Text("渠道服")}) }
            if(type=="渠道服") { var expanded by remember{mutableStateOf(false)}; ExposedDropdownMenuBox(expanded=expanded,onExpandedChange={expanded=it}){ OutlinedTextField(platform,{platform=it;login=it},Modifier.menuAnchor().fillMaxWidth(),label={Text("渠道平台")},readOnly=true);ExposedDropdownMenu(expanded,{expanded=false}){listOf("OPPO","4399","小米","华为","其他渠道").forEach{DropdownMenuItem(text={Text(it)},onClick={platform=it;login=it;expanded=false})}} } } else Field("手机号备注",login,{login=it})
            Field("区服名称",server,{server=it});Field("角色名称",name,{name=it})
            Button(onClick={try{db.addRole(type,login.trim(),server.trim(),name.trim());server="";name="";refresh();onNotice("角色添加成功") }catch(_:Exception){onNotice("该登录标识下已经存在这个区服角色")}},enabled=login.isNotBlank()&&server.isNotBlank()&&name.isNotBlank(),modifier=Modifier.fillMaxWidth()){Text("＋ 添加角色")}
        } }
        item { CardBox { SectionTitle("角色列表","角色删除会同步清理关联资源和碎片") } }
        items(roles){r-> CardBox { Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween,modifier=Modifier.fillMaxWidth()){Column(Modifier.weight(1f)){Text(r.name,color=Ink,fontWeight=FontWeight.Bold);Text("${r.type} · ${r.login} · ${r.server}",fontSize=11.sp,color=Muted)};Text(if(r.flower)"★ 三花好友" else "普通角色",color=if(r.flower)Gold else Muted,fontSize=11.sp)};Row { OutlinedButton(onClick={db.setFlower(r.id,!r.flower);refresh()}){Text(if(r.flower)"取消标记" else "标记三花")};Spacer(Modifier.width(6.dp));TextButton(onClick={onRequestDelete(r)}){Text("删除",color=Color(0xFFB34E55))} } } }
    }
}

@Composable private fun Field(label:String,value:String,onChange:(String)->Unit) { OutlinedTextField(value,onChange,label={Text(label)},modifier=Modifier.fillMaxWidth(),singleLine=true) }
@Composable private fun Resources(db:AppDb,role:Role?,refresh:Int,onRefresh:()->Unit,onNotice:(String)->Unit) {
    var type by remember{mutableStateOf("勾玉")};var amount by remember{mutableStateOf("100")};var editing by remember{mutableStateOf<ResourceRow?>(null)};var editValue by remember{mutableStateOf("")};var expanded by remember{mutableStateOf(true)}
    val rows=remember(role,refresh){role?.let{db.resources(it.id)}?: emptyList()}
    val totals=remember(role,refresh){role?.let{db.resourceTotals(it.id)} ?: Triple(0,0,0)}
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item {
            CardBox {
                SectionTitle("当前角色资源汇总", role?.let { "${it.name} · ${it.type} · ${it.login} · ${it.server}" } ?: "请先添加角色")
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp), modifier=Modifier.fillMaxWidth()) {
                    Stat("勾玉累计", totals.first.toString(), Modifier.weight(1f))
                    Stat("体力累计", totals.second.toString(), Modifier.weight(1f))
                    Stat("本周寄售卡", totals.third.toString(), Modifier.weight(1f))
                }
                Text("寄售卡按游戏商店周期统计，每周一 00:00（手机本地时间）刷新。", color=Muted, fontSize=11.sp)
            }
        }
        item { CardBox { SectionTitle("资源管理",role?.let{"${it.type} · ${it.login} · ${it.server} · ${it.name}"}?:"请先添加角色")
            Row { listOf("勾玉","寄售券","体力").forEach{FilterChip(type==it,{type=it},label={Text(it)});Spacer(Modifier.width(4.dp))} }
            if(type=="寄售券") { Text("1,000 张",fontSize=26.sp,color=Gold,fontWeight=FontWeight.Bold);Text("固定登记 1000 张；每个角色每个 ISO 自然周最多一次。",color=Muted,fontSize=12.sp) } else Field("登记数量",amount,{amount=it})
            Button(onClick={val ok=role?.let{db.addResource(it.id,type,if(type=="寄售券")1000 else amount.toIntOrNull()?:0)}?:false;onRefresh();onNotice(if(ok)"资源登记成功" else "登记失败：请检查数量或本周是否已登记寄售券")},enabled=role!=null&&(type=="寄售券"||(amount.toIntOrNull()?:0)>0),modifier=Modifier.fillMaxWidth()){Text("确认登记")}
        } }
        item { CardBox { Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween,modifier=Modifier.fillMaxWidth()){SectionTitle("资源明细","${rows.size} 条记录");TextButton(onClick={expanded=!expanded}){Text(if(expanded)"收起" else "展开")}} } }
        if(expanded) items(rows){r->CardBox { Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(r.type,color=Ink,fontWeight=FontWeight.Bold);Text("${r.date} · ${r.amount}",color=Muted,fontSize=12.sp)};TextButton(onClick={editing=r;editValue=r.amount.toString()}){Text("修改")};TextButton(onClick={db.deleteResource(r.id);onRefresh()}){Text("删除",color=Color(0xFFB34E55))} };if(editing?.id==r.id){Field("数量",editValue,{editValue=it});Row{TextButton(onClick={db.updateResource(r.id,r.type,editValue.toIntOrNull()?:0);editing=null;onRefresh()}){Text("保存")};TextButton(onClick={editing=null}){Text("取消")}}} } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Shards(db:AppDb,role:Role?,refresh:Int,onRefresh:()->Unit,onNotice:(String)->Unit) {
    var rarity by remember{mutableStateOf("SP")};var name by remember{mutableStateOf("")};var amount by remember{mutableStateOf("1")};var expanded by remember{mutableStateOf(true)};var editing by remember{mutableStateOf<ShardRow?>(null)};var editValue by remember{mutableStateOf("")}
    val rows=remember(role,refresh){role?.let{db.shards(it.id)}?: emptyList()}
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { CardBox { SectionTitle("碎片管理",role?.let{"库存归属：${it.name} · ${it.type} · ${it.login} · ${it.server}"}?:"请先添加角色")
            Row { FilterChip(rarity=="SP",{rarity="SP"},label={Text("SP")});Spacer(Modifier.width(8.dp));FilterChip(rarity=="SSR",{rarity="SSR"},label={Text("SSR")}) }
            OutlinedTextField(value=name,onValueChange={name=it},modifier=Modifier.fillMaxWidth(),label={Text("式神名称")},placeholder={Text("请输入式神名称")},singleLine=true)
            Field("碎片数量",amount,{amount=it})
            Button(onClick={try{db.addShard(role!!.id,rarity,name.trim(),amount.toInt());name="";onRefresh();onNotice("碎片已添加，已有库存会自动累加")}catch(_:Exception){onNotice("请输入有效的正整数")}},enabled=role!=null&&name.isNotBlank()&&(amount.toIntOrNull()?:0)>0,modifier=Modifier.fillMaxWidth()){Text("确认添加碎片")}
            Text("同一角色、同一稀有度、同一式神自动合并；SP 与 SSR 独立。",fontSize=11.sp,color=Muted)
        } }
        item { CardBox { Row(horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()){SectionTitle("碎片库存明细","${rows.size} 种");TextButton(onClick={expanded=!expanded}){Text(if(expanded)"收起" else "展开")}} } }
        if(expanded) items(rows){s->CardBox { Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("${s.rarity} · ${s.name}",color=Ink,fontWeight=FontWeight.Bold);Text("${s.amount} 片",color=Gold,fontSize=20.sp,fontWeight=FontWeight.Bold)};TextButton(onClick={db.updateShard(s.id,(s.amount-1).coerceAtLeast(0));onRefresh()}){Text("−")};TextButton(onClick={db.updateShard(s.id,s.amount+1);onRefresh()}){Text("＋")};TextButton(onClick={editing=s;editValue=s.amount.toString()}){Text("编辑")};TextButton(onClick={db.deleteShard(s.id);onRefresh()}){Text("删除",color=Color(0xFFB34E55))}};if(editing?.id==s.id){Field("数量",editValue,{editValue=it});Row{TextButton(onClick={editValue.toIntOrNull()?.takeIf{it>=0}?.let{db.updateShard(s.id,it);onRefresh()};editing=null}){Text("保存")};TextButton(onClick={editing=null}){Text("取消")}}} } }
    }
}

@Composable private fun Summary(db:AppDb,refresh:Int) {
    var rarity by remember{mutableStateOf("SP")};val totals=remember(rarity,refresh){db.allShards(rarity)}
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { CardBox { SectionTitle("跨账号碎片汇总");Row{FilterChip(rarity=="SP",{rarity="SP"},label={Text("SP")});Spacer(Modifier.width(8.dp));FilterChip(rarity=="SSR",{rarity="SSR"},label={Text("SSR")})};Text("总持有量：${totals.sumOf{it.second}} 片",fontSize=23.sp,color=Gold,fontWeight=FontWeight.Bold) } }
        items(totals){(name,total)->CardBox { Text("$name · 合计 $total 片",fontWeight=FontWeight.Bold,color=Ink);db.shardsForName(rarity,name).forEach{(r,n)->Column{Text("${r.name} · ${r.type} · ${r.login} · ${r.server}",fontSize=12.sp,color=Muted);Text("$n 片",color=Gold,fontWeight=FontWeight.Bold)}} } }
        if(totals.isEmpty()) item { Text("暂无${rarity}碎片数据",color=Muted) }
    }
}
