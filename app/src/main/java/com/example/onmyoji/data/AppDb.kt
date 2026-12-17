package com.example.onmyoji.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale

data class Role(val id: Long, val type: String, val login: String, val server: String, val name: String, val flower: Boolean)
data class ResourceRow(val id: Long, val roleId: Long, val type: String, val amount: Int, val date: String, val weekKey: String)
data class ShardRow(val id: Long, val roleId: Long, val rarity: String, val name: String, val amount: Int)

class AppDb(context: Context) : SQLiteOpenHelper(context, "onmyoji_manager.db", null, 1) {
    override fun onConfigure(db: SQLiteDatabase) { db.setForeignKeyConstraintsEnabled(true) }
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE roles(id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT NOT NULL, login TEXT NOT NULL, server TEXT NOT NULL, name TEXT NOT NULL, flower INTEGER NOT NULL DEFAULT 0, UNIQUE(type,login,server))")
        db.execSQL("CREATE TABLE resources(id INTEGER PRIMARY KEY AUTOINCREMENT, role_id INTEGER NOT NULL REFERENCES roles(id) ON DELETE CASCADE, type TEXT NOT NULL, amount INTEGER NOT NULL CHECK(amount>0), date TEXT NOT NULL, week_key TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE UNIQUE INDEX one_consignment_per_role_week ON resources(role_id,week_key) WHERE type='寄售券'")
        db.execSQL("CREATE TABLE shards(id INTEGER PRIMARY KEY AUTOINCREMENT, role_id INTEGER NOT NULL REFERENCES roles(id) ON DELETE CASCADE, rarity TEXT NOT NULL CHECK(rarity IN ('SP','SSR')), name TEXT NOT NULL, amount INTEGER NOT NULL CHECK(amount>=0), UNIQUE(role_id,rarity,name))")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) { /* Add explicit migrations here before increasing DB_VERSION. */ }

    fun roles(): List<Role> = readableDatabase.rawQuery("SELECT * FROM roles ORDER BY type,login,server", null).use { c -> buildList { while(c.moveToNext()) add(Role(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getInt(5)==1)) } }
    fun addRole(type:String,login:String,server:String,name:String): Long {
        val v=ContentValues().apply { put("type",type);put("login",login);put("server",server);put("name",name);put("flower",0) }
        return writableDatabase.insertOrThrow("roles",null,v)
    }
    fun setFlower(id:Long,value:Boolean) { writableDatabase.execSQL("UPDATE roles SET flower=? WHERE id=?", arrayOf(if(value)1 else 0,id)) }
    fun deleteRole(id:Long) { writableDatabase.delete("roles","id=?", arrayOf(id.toString())) }
    fun resources(roleId:Long):List<ResourceRow> = readableDatabase.rawQuery("SELECT * FROM resources WHERE role_id=? ORDER BY id DESC", arrayOf(roleId.toString())).use { c -> buildList { while(c.moveToNext()) add(ResourceRow(c.getLong(0),c.getLong(1),c.getString(2),c.getInt(3),c.getString(4),c.getString(5))) } }
    private fun currentWeekKey(): String {
        // ISO week starts on Monday; LocalDate.now() uses the device's local date.
        val now = LocalDate.now()
        val wf = WeekFields.ISO
        return "${now.get(wf.weekBasedYear())}-W${now.get(wf.weekOfWeekBasedYear())}"
    }

    /** Historical totals for gems/stamina, plus this week's consignment cards. */
    fun resourceTotals(roleId: Long): Triple<Int, Int, Int> {
        val db = readableDatabase
        fun total(sql: String, args: Array<String>): Int = db.rawQuery(sql, args).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
        val gems = total("SELECT COALESCE(SUM(amount),0) FROM resources WHERE role_id=? AND type='勾玉'", arrayOf(roleId.toString()))
        val stamina = total("SELECT COALESCE(SUM(amount),0) FROM resources WHERE role_id=? AND type='体力'", arrayOf(roleId.toString()))
        val cards = total("SELECT COALESCE(SUM(amount),0) FROM resources WHERE role_id=? AND type='寄售券' AND week_key=?", arrayOf(roleId.toString(), currentWeekKey()))
        return Triple(gems, stamina, cards)
    }

    fun addResource(roleId:Long,type:String,amount:Int):Boolean {
        if(amount<=0) return false
        val now=LocalDate.now(); val week=currentWeekKey()
        if(type=="寄售券" && resources(roleId).any { it.type==type && it.weekKey==week }) return false
        val v=ContentValues().apply { put("role_id",roleId);put("type",type);put("amount",if(type=="寄售券")1000 else amount);put("date",now.toString());put("week_key",week) }
        return writableDatabase.insert("resources",null,v)!=-1L
    }
    fun updateResource(id:Long,type:String,amount:Int) { if(amount>0) writableDatabase.execSQL("UPDATE resources SET amount=? WHERE id=?",arrayOf(if(type=="寄售券")1000 else amount,id)) }
    fun deleteResource(id:Long) { writableDatabase.delete("resources","id=?",arrayOf(id.toString())) }
    fun shards(roleId:Long):List<ShardRow> = readableDatabase.rawQuery("SELECT * FROM shards WHERE role_id=? ORDER BY rarity,name",arrayOf(roleId.toString())).use { c -> buildList { while(c.moveToNext()) add(ShardRow(c.getLong(0),c.getLong(1),c.getString(2),c.getString(3),c.getInt(4))) } }
    fun addShard(roleId:Long,rarity:String,name:String,amount:Int) {
        require(rarity=="SP"||rarity=="SSR"); require(name.isNotBlank()&&amount>0)
        val db=writableDatabase
        db.beginTransaction()
        try {
            val existing=db.rawQuery("SELECT id,amount FROM shards WHERE role_id=? AND rarity=? AND name=?",arrayOf(roleId.toString(),rarity,name)).use { c -> if(c.moveToFirst()) c.getLong(0) to c.getInt(1) else null }
            if(existing!=null) db.execSQL("UPDATE shards SET amount=? WHERE id=?",arrayOf(existing.second+amount,existing.first))
            else { val v=ContentValues().apply { put("role_id",roleId);put("rarity",rarity);put("name",name);put("amount",amount) }; db.insertOrThrow("shards",null,v) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
    fun updateShard(id:Long,amount:Int) { if(amount>=0) writableDatabase.execSQL("UPDATE shards SET amount=? WHERE id=?",arrayOf(amount,id)) }
    fun deleteShard(id:Long) { writableDatabase.delete("shards","id=?",arrayOf(id.toString())) }
    fun allShards(rarity:String):List<Pair<String,Int>> = readableDatabase.rawQuery("SELECT name,SUM(amount) FROM shards WHERE rarity=? AND amount>0 GROUP BY name ORDER BY name",arrayOf(rarity)).use { c -> buildList { while(c.moveToNext()) add(c.getString(0) to c.getInt(1)) } }
    fun shardsForName(rarity:String,name:String):List<Pair<Role,Int>> {
        val result=mutableListOf<Pair<Role,Int>>()
        readableDatabase.rawQuery("SELECT r.id,r.type,r.login,r.server,r.name,r.flower,s.amount FROM roles r JOIN shards s ON s.role_id=r.id WHERE s.rarity=? AND s.name=? AND s.amount>0 ORDER BY r.type,r.login,r.server",arrayOf(rarity,name)).use { c ->
            while(c.moveToNext()) result.add(Role(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getInt(5)==1) to c.getInt(6))
        }
        return result
    }
}
