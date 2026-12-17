package com.example.onmyoji

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale

data class Role(val id: String, val group: String, val channel: String, val server: String, val name: String)
data class Resource(val id: String, val roleId: String, val type: String, val qty: Int, val week: String = "")
data class Shard(val id: String, val roleId: String, val rarity: String, val name: String, val qty: Int)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("manager", MODE_PRIVATE)
        setContent {
            MaterialTheme {
                ManagerApp(
                    load = { key -> prefs.getString(key, null) },
                    save = { key, value -> prefs.edit().putString(key, value).apply() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerApp(load: (String) -> String?, save: (String, String) -> Unit) {
    fun parseRoles(): List<Role> {
        val raw = load("roles") ?: return listOf(
            Role("1", "主账号", "官服", "樱花妖区", "大号"),
            Role("2", "主账号", "渠道服", "樱花妖区", "小号一"),
            Role("3", "备用账号", "官服", "网易一区", "备用号")
        )
        return runCatching {
            val a = JSONArray(raw); (0 until a.length()).map { val o=a.getJSONObject(it)
                Role(o.getString("id"),o.getString("group"),o.getString("channel"),o.getString("server"),o.getString("name")) }
        }.getOrDefault(emptyList())
    }
    fun parseResources(): List<Resource> {
        val raw=load("resources") ?: return listOf(Resource("1","1","勾玉",12800),Resource("2","1","体力",2400),Resource("3","2","体力",10000))
        return runCatching { val a=JSONArray(raw); (0 until a.length()).map { val o=a.getJSONObject(it)
            Resource(o.getString("id"),o.getString("roleId"),o.getString("type"),o.getInt("qty"),o.optString("week","")) } }.getOrDefault(emptyList())
    }
    fun parseShards(): List<Shard> {
        val raw=load("shards") ?: return listOf(Shard("1","1","SP","因幡辉夜姬",12),Shard("2","2","SSR","不见岳",35),Shard("3","3","SP","鬼王酒吞童子",8))
        return runCatching { val a=JSONArray(raw); (0 until a.length()).map { val o=a.getJSONObject(it)
            Shard(o.getString("id"),o.getString("roleId"),o.getString("rarity"),o.getString("name"),o.getInt("qty")) } }.getOrDefault(emptyList())
    }
    var roles by remember { mutableStateOf(parseRoles()) }
    var floweredRoleIds by remember { mutableStateOf(load("floweredRoleIds")?.split("|")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()) }
    var deleteTarget by remember { mutableStateOf<Role?>(null) }
    var resources by remember { mutableStateOf(parseResources()) }
    var shards by remember { mutableStateOf(parseShards()) }
    var selectedId by remember { mutableStateOf(roles.firstOrNull()?.id ?: "") }
    var page by remember { mutableStateOf("总览") }
    var message by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("主账号") }
    var channel by remember { mutableStateOf("官服") }
    var server by remember { mutableStateOf("") }
    var roleName by remember { mutableStateOf("") }
    var resourceType by remember { mutableStateOf("勾玉") }
    var resourceQty by remember { mutableStateOf("1000") }
    var rarity by remember { mutableStateOf("SP") }
    var shardName by remember { mutableStateOf("") }
    var shardQty by remember { mutableStateOf("1") }
    var rarityFilter by remember { mutableStateOf("全部") }
    var search by remember { mutableStateOf("") }

    fun persist() {
        val ra=JSONArray(); roles.forEach { ra.put(JSONObject().put("id",it.id).put("group",it.group).put("channel",it.channel).put("server",it.server).put("name",it.name)) }
        val re=JSONArray(); resources.forEach { re.put(JSONObject().put("id",it.id).put("roleId",it.roleId).put("type",it.type).put("qty",it.qty).put("week",it.week)) }
        val sh=JSONArray(); shards.forEach { sh.put(JSONObject().put("id",it.id).put("roleId",it.roleId).put("rarity",it.rarity).put("name",it.name).put("qty",it.qty)) }
        save("roles",ra.toString()); save("resources",re.toString()); save("shards",sh.toString())
        save("floweredRoleIds", floweredRoleIds.joinToString("|"))
    }
    val selected = roles.find { it.id == selectedId }
    val currentResources = resources.filter { it.roleId == selectedId }
    val currentShards = shards.filter { it.roleId == selectedId }
    val weekKey = runCatching {
        val wf=WeekFields.of(Locale.getDefault())
        val d=LocalDate.now()
        "${d.get(wf.weekBasedYear())}-${d.get(wf.weekOfWeekBasedYear())}"
    }.getOrDefault(LocalDate.now().toString())
    val hasBought = resources.any { it.roleId==selectedId && it.type=="寄售券" && it.week==weekKey }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable fun RolePicker() {
        var expanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(expanded=expanded,onExpandedChange={expanded=!expanded}) {
            OutlinedTextField(
                value=selected?.let { "${it.channel} · ${it.server} · ${it.name}" } ?: "暂无角色",
                onValueChange={}, readOnly=true, label={Text("选择角色")},
                modifier=Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
                roles.forEach { r -> DropdownMenuItem(text={Text("${r.channel} · ${r.server} · ${r.name}")},onClick={selectedId=r.id;expanded=false}) }
            }
        }
    }
    @Composable fun Field(label:String,value:String,onValue:(String)->Unit) {
        OutlinedTextField(value=value,onValueChange=onValue,label={Text(label)},modifier=Modifier.fillMaxWidth())
    }
    @Composable fun SummaryCard(r:Role) {
        Card(onClick={selectedId=r.id;page="资源管理"},modifier=Modifier.fillMaxWidth().padding(vertical=4.dp)) {
            Column(Modifier.padding(14.dp)) {
                Text(r.name,style=MaterialTheme.typography.titleMedium)
                Text("${r.group} · ${r.channel} · ${r.server}")
                Text("勾玉 ${resources.filter{it.roleId==r.id&&it.type=="勾玉"}.sumOf{it.qty}}    体力 ${resources.filter{it.roleId==r.id&&it.type=="体力"}.sumOf{it.qty}}")
                val bought=resources.any{it.roleId==r.id&&it.type=="寄售券"&&it.week==weekKey}
                Text(if(bought) "本周寄售券：已登记 1000 张" else "本周寄售券：未登记")
            }
        }
    }

    Scaffold(modifier = Modifier.blur(if (deleteTarget != null) 7.dp else 0.dp), topBar={ TopAppBar(title={Text("阴阳师多账号管家")}) },
        bottomBar={ NavigationBar { listOf("总览","账号管理","资源管理","碎片管理","跨账号汇总").forEach { p ->
            NavigationBarItem(selected=page==p,onClick={page=p;message=""},icon={},label={Text(p)})
        } } }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            when(page) {
                "总览" -> {
                    Text("账号总览",style=MaterialTheme.typography.headlineSmall)
                    roles.forEach { SummaryCard(it) }
                }
                "账号管理" -> {
                    Text("账号管理",style=MaterialTheme.typography.headlineSmall)
                    roles.forEach { r ->
                        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.name, style=MaterialTheme.typography.titleMedium)
                                    Text("${r.channel} · ${r.server}", style=MaterialTheme.typography.bodyMedium)
                                    Text("账号分组：${r.group}", style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.secondary)
                                }
                                FilledTonalButton(onClick={
                                    floweredRoleIds = if (r.id in floweredRoleIds) floweredRoleIds - r.id else floweredRoleIds + r.id
                                    persist()
                                }) { Text(if (r.id in floweredRoleIds) "★" else "☆") }
                            }
                            if (r.id in floweredRoleIds) Text("★ · 三花好友", color=MaterialTheme.colorScheme.primary, style=MaterialTheme.typography.labelMedium)
                            else Text("未标记三花好友", color=MaterialTheme.colorScheme.onSurfaceVariant, style=MaterialTheme.typography.labelSmall)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.End) {
                                TextButton(onClick={deleteTarget=r}) { Text("删除角色", color=MaterialTheme.colorScheme.error) }
                            }
                        } }
                    }
                    Text("添加角色",style=MaterialTheme.typography.titleMedium)
                    Field("账号分组",group,{group=it})
                    Row { FilterChip(channel=="官服",{channel="官服"},label={Text("官服")}); Spacer(Modifier.width(8.dp)); FilterChip(channel=="渠道服",{channel="渠道服"},label={Text("渠道服")}) }
                    Field("区服名称",server,{server=it})
                    Field("角色名称",roleName,{roleName=it})
                    Button(onClick={
                        if(server.isBlank()||roleName.isBlank()) message="请填写区服和角色名称"
                        else { val id=System.currentTimeMillis().toString();roles=roles+Role(id,group,channel,server.trim(),roleName.trim());selectedId=id;server="";roleName="";persist();message="角色已添加" }
                    },modifier=Modifier.fillMaxWidth()) { Text("保存角色") }
                }
                "资源管理" -> {
                    Text("资源管理",style=MaterialTheme.typography.headlineSmall); RolePicker()
                    selected?.let { Text("${it.channel} · ${it.server} · ${it.name}",style=MaterialTheme.typography.titleMedium) }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        listOf("勾玉","寄售券","体力").forEach { t -> Column { Text(t);Text(currentResources.filter{it.type==t}.sumOf{it.qty}.toString(),style=MaterialTheme.typography.titleLarge) } }
                    }
                    Text("新增资源记录",style=MaterialTheme.typography.titleMedium)
                    Row { listOf("勾玉","寄售券","体力").forEach { t -> FilterChip(resourceType==t,{resourceType=t},label={Text(t)});Spacer(Modifier.width(4.dp)) } }
                    if(resourceType=="寄售券") {
                        Text("固定登记 1000 张 · 每个角色每周一次")
                        Text(if(hasBought)"本周已登记" else "本周未登记")
                    } else Field("数量",resourceQty,{resourceQty=it})
                    Button(onClick={
                        if(resourceType=="寄售券") {
                            if(hasBought) message="该角色本周已经登记过"
                            else { resources=resources+Resource(System.currentTimeMillis().toString(),selectedId,"寄售券",1000,weekKey);persist();message="已登记 1000 张" }
                        } else {
                            val n=resourceQty.toIntOrNull()
                            if(n==null||n<=0) message="请输入正整数"
                            else { resources=resources+Resource(System.currentTimeMillis().toString(),selectedId,resourceType,n);persist();message="资源记录已添加" }
                        }
                    },enabled=selected!=null && !(resourceType=="寄售券"&&hasBought),modifier=Modifier.fillMaxWidth()) { Text("确认添加") }
                    Text("资源明细",style=MaterialTheme.typography.titleMedium)
                    currentResources.forEach { item ->
                        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(10.dp)) {
                            Text("${item.type}：${item.qty}")
                            Row {
                                TextButton(onClick={
                                    if(item.type=="寄售券") message="寄售券记录固定为 1000 张；如需纠错请删除后重新登记"
                                    else { val n=resourceQty.toIntOrNull();if(n==null||n<=0)message="请先在数量框输入有效数量" else {resources=resources.map{if(it.id==item.id)it.copy(qty=n)else it};persist();message="已按上方数量修改"} }
                                }) { Text("按输入数量修改") }
                                TextButton(onClick={resources=resources.filterNot{it.id==item.id};persist();message="记录已删除"}) { Text("删除") }
                            }
                        } }
                    }
                }
                "碎片管理" -> {
                    Text("式神碎片管理",style=MaterialTheme.typography.headlineSmall);RolePicker()
                    Row { listOf("SP","SSR").forEach { FilterChip(rarity==it,{rarity=it},label={Text(it)});Spacer(Modifier.width(8.dp)) } }
                    Field("式神名称",shardName,{shardName=it})
                    Field("碎片数量",shardQty,{shardQty=it})
                    Button(onClick={
                        val n=shardQty.toIntOrNull()
                        if(shardName.isBlank()||n==null||n<=0) message="请填写式神名称和正整数数量"
                        else {shards=shards+Shard(System.currentTimeMillis().toString(),selectedId,rarity,shardName.trim(),n);shardName="";shardQty="1";persist();message="碎片记录已添加"}
                    },modifier=Modifier.fillMaxWidth()) { Text("添加碎片") }
                    currentShards.forEach { s ->
                        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(10.dp)) {
                            Text("${s.rarity} · ${s.name} · ${s.qty} 片")
                            Row {
                                TextButton(onClick={val n=shardQty.toIntOrNull();if(n==null||n<=0)message="请先在数量框输入有效数量" else {shards=shards.map{if(it.id==s.id)it.copy(qty=n)else it};persist();message="已按上方数量修改"}}){Text("按输入数量修改")}
                                TextButton(onClick={shards=shards.filterNot{it.id==s.id};persist();message="碎片记录已删除"}){Text("删除")}
                            }
                        } }
                    }
                }
                else -> {
                    Text("跨账号碎片汇总",style=MaterialTheme.typography.headlineSmall)
                    Row { listOf("全部","SP","SSR").forEach { FilterChip(rarityFilter==it,{rarityFilter=it},label={Text(it)});Spacer(Modifier.width(6.dp)) } }
                    Field("搜索式神",search,{search=it})
                    val filtered=shards.filter{(rarityFilter=="全部"||it.rarity==rarityFilter)&&it.name.contains(search.trim(),true)}
                    filtered.groupBy{it.name}.forEach { (name,entries) ->
                        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                            Text("$name · ${entries.sumOf{it.qty}} 片",style=MaterialTheme.typography.titleMedium)
                            entries.forEach { s -> val r=roles.find{it.id==s.roleId};Text("${r?.channel} · ${r?.server} · ${r?.name}：${s.qty} 片 (${s.rarity})") }
                        } }
                    }
                }
            }
            if(message.isNotBlank()) Text(message,color=MaterialTheme.colorScheme.primary)
            Text("本地预览版：数据保存在本机应用偏好存储中。卸载应用会清除数据。",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.secondary)
        }
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("确认删除角色？") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${target.name} · ${target.channel} · ${target.server}", style = MaterialTheme.typography.titleSmall)
                    Text("删除后将同时清除该角色的资源记录、SP / SSR 碎片库存和三花好友标记。此操作无法撤销。")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    roles = roles.filterNot { it.id == target.id }
                    resources = resources.filterNot { it.roleId == target.id }
                    shards = shards.filterNot { it.roleId == target.id }
                    floweredRoleIds = floweredRoleIds - target.id
                    if (selectedId == target.id) selectedId = roles.firstOrNull()?.id.orEmpty()
                    persist()
                    message = "角色及关联数据已删除"
                    deleteTarget = null
                }) { Text("确认删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("取消") } }
        )
    }
}
