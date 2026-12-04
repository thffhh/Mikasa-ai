package com.example.data.repository

import android.content.Context
import com.example.data.model.ActionLog
import com.example.data.model.CompanionMemory
import com.example.data.model.LibraryItem
import com.example.data.model.MediaHistoryItem
import com.example.data.model.UserProject
import com.example.data.model.UserTask
import com.example.data.model.WorkspaceApp
import com.example.data.model.WorkspaceWindow
import org.json.JSONObject
import java.util.UUID

/**
 * Supabase-backed workspace CRUD. All reads and writes are scoped to the encrypted
 * Supabase identity and are additionally protected by Postgres row-level security.
 * This repository is additive until the UI/ViewModel migration is completed.
 */
class SupabaseWorkspaceRepository(context: Context) {
    private val rest = SupabaseRestClient(context)
    private val userId get() = rest.currentUserId()

    suspend fun listMemories(companionId: String? = null): List<CompanionMemory> {
        val filters = mutableMapOf("user_id" to "eq.$userId")
        companionId?.let { requireCompanion(it); filters["companion_id"] = "eq.$it" }
        val rows = rest.select("companion_memories", filters, order = "created_at.desc")
        return (0 until rows.length()).map { i ->
            val r = rows.getJSONObject(i)
            CompanionMemory(id=r.getString("id"), userId=r.getString("user_id"),
                companionId=r.getString("companion_id"), title=r.getString("title"),
                content=r.getString("content"), source=r.getString("source"))
        }
    }

    suspend fun addMemory(companionId: String, title: String, content: String, source: String): String {
        requireCompanion(companionId); require(title.isNotBlank() && title.length <= 160)
        require(content.isNotBlank() && content.length <= 12000)
        return rest.insert("companion_memories", JSONObject().put("user_id", userId)
            .put("companion_id", companionId).put("title", title.trim())
            .put("content", content).put("source", source.take(40))).getJSONObject(0).getString("id")
    }
    suspend fun deleteMemory(id: String) = deleteOwned("companion_memories", id)

    suspend fun listProjects(): List<UserProject> {
        val rows=rest.select("user_projects", mapOf("user_id" to "eq.$userId"), order="updated_at.desc")
        return (0 until rows.length()).map { i -> val r=rows.getJSONObject(i)
            UserProject(id=r.getString("id"), userId=r.getString("user_id"), title=r.getString("title"),
                description=r.getString("description"), status=r.getString("status")) }
    }
    suspend fun createProject(title: String, description: String = ""): String {
        require(title.isNotBlank() && title.length <= 160)
        return rest.insert("user_projects", JSONObject().put("user_id",userId)
            .put("title",title.trim()).put("description",description.take(4000))).getJSONObject(0).getString("id")
    }
    suspend fun updateProjectStatus(id: String,status: String) {
        requireUuid(id); require(status in setOf("ACTIVE","COMPLETED","ARCHIVED","ON_HOLD"))
        rest.update("user_projects",ownedFilter(id),JSONObject().put("status",status))
    }
    suspend fun deleteProject(id: String)=deleteOwned("user_projects",id)

    suspend fun listTasks(projectId: String? = null): List<UserTask> {
        val filters=mutableMapOf("user_id" to "eq.$userId")
        projectId?.let { requireUuid(it); filters["project_id"]="eq.$it" }
        val rows=rest.select("user_tasks",filters,order="created_at.desc")
        return (0 until rows.length()).map { i -> val r=rows.getJSONObject(i)
            UserTask(id=r.getString("id"),userId=r.getString("user_id"),
                projectId=nullable(r,"project_id"),title=r.getString("title"),notes=r.getString("notes"),
                priority=r.getString("priority"),completed=r.getBoolean("completed"),dueLabel=nullable(r,"due_label")) }
    }
    suspend fun addTask(title:String,notes:String="",priority:String="MEDIUM",projectId:String?=null):String {
        require(title.isNotBlank() && title.length<=200); require(priority in setOf("LOW","MEDIUM","HIGH","URGENT"))
        projectId?.let(::requireUuid)
        val p=JSONObject().put("user_id",userId).put("title",title.trim())
            .put("notes",notes.take(4000)).put("priority",priority)
        projectId?.let { p.put("project_id",it) }
        return rest.insert("user_tasks",p).getJSONObject(0).getString("id")
    }
    suspend fun toggleTask(id:String,completed:Boolean) {
        requireUuid(id); rest.update("user_tasks",ownedFilter(id),JSONObject().put("completed",completed))
    }
    suspend fun deleteTask(id:String)=deleteOwned("user_tasks",id)

    suspend fun listMediaHistory():List<MediaHistoryItem> {
        val rows=rest.select("media_history",mapOf("user_id" to "eq.$userId"),order="updated_at.desc")
        return (0 until rows.length()).map { i -> val r=rows.getJSONObject(i)
            MediaHistoryItem(id=r.getString("id"),userId=r.getString("user_id"),title=r.getString("title"),
                sourceType=r.getString("source_type"),uriOrVideoId=r.getString("uri_or_video_id"),
                positionMs=r.getLong("position_ms"),favorite=r.getBoolean("favorite"),aiSummary=nullable(r,"ai_summary")) }
    }
    suspend fun saveMediaHistory(title:String,sourceType:String,uriOrVideoId:String,positionMs:Long=0L):String {
        require(title.isNotBlank() && title.length<=300); require(sourceType.isNotBlank() && sourceType.length<=40)
        require(uriOrVideoId.isNotBlank() && uriOrVideoId.length<=2000)
        return rest.insert("media_history",JSONObject().put("user_id",userId).put("title",title)
            .put("source_type",sourceType).put("uri_or_video_id",uriOrVideoId)
            .put("position_ms",positionMs.coerceAtLeast(0))).getJSONObject(0).getString("id")
    }
    suspend fun updateMediaProgress(id:String,positionMs:Long) {
        requireUuid(id); rest.update("media_history",ownedFilter(id),JSONObject().put("position_ms",positionMs.coerceAtLeast(0)))
    }
    suspend fun toggleMediaFavorite(id:String,favorite:Boolean) {
        requireUuid(id); rest.update("media_history",ownedFilter(id),JSONObject().put("favorite",favorite))
    }

    suspend fun listActionLogs(limit:Int=100):List<ActionLog> {
        require(limit in 1..500)
        val rows=rest.select("action_logs",mapOf("user_id" to "eq.$userId"),order="created_at.desc",limit=limit)
        return (0 until rows.length()).map { i -> val r=rows.getJSONObject(i)
            ActionLog(id=r.getString("id"),userId=r.getString("user_id"),companionId=r.getString("companion_id"),
                command=r.getString("command"),toolName=r.getString("tool_name"),status=r.getString("status"),
                details=r.getString("details")) }
    }
    suspend fun logDeviceAction(companionId:String,command:String,toolName:String,status:String,details:String=""):String {
        requireCompanion(companionId)
        return rest.insert("action_logs",JSONObject().put("user_id",userId).put("companion_id",companionId)
            .put("command",command.take(2000)).put("tool_name",toolName.take(120))
            .put("status",status.take(40)).put("details",details.take(4000))).getJSONObject(0).getString("id")
    }

    suspend fun listLibraryItems():List<LibraryItem> {
        val rows=rest.select("library_items",mapOf("user_id" to "eq.$userId"),order="created_at.desc")
        return (0 until rows.length()).map { i -> val r=rows.getJSONObject(i)
            LibraryItem(id=r.getString("id"),userId=r.getString("user_id"),title=r.getString("title"),
                mimeType=r.getString("mime_type"),summary=r.getString("summary"),contentSnippet=r.getString("content_snippet")) }
    }
    suspend fun saveLibraryItem(title:String,mimeType:String,summary:String,contentSnippet:String):String {
        require(title.isNotBlank() && title.length<=300)
        return rest.insert("library_items",JSONObject().put("user_id",userId).put("title",title)
            .put("mime_type",mimeType.take(160)).put("summary",summary.take(8000))
            .put("content_snippet",contentSnippet.take(20000))).getJSONObject(0).getString("id")
    }
    suspend fun deleteLibraryItem(id:String)=deleteOwned("library_items",id)

    suspend fun listWorkspaceApps():List<WorkspaceApp> {
        val rows=rest.select("workspace_apps",mapOf("user_id" to "eq.$userId"),order="app_name.asc")
        return (0 until rows.length()).map { i -> val r=rows.getJSONObject(i)
            WorkspaceApp(id=r.getString("id"),userId=r.getString("user_id"),packageName=r.getString("package_name"),
                appName=r.getString("app_name"),category=r.getString("category"),operatingMode=r.getString("operating_mode"),
                compatibilityReason=r.getString("compatibility_reason"),webUrl=nullable(r,"web_url"),pinned=r.getBoolean("pinned")) }
    }
    suspend fun upsertWorkspaceApp(packageName:String,appName:String,category:String,operatingMode:String,
        compatibilityReason:String,webUrl:String?,pinned:Boolean):String {
        require(packageName.isNotBlank() && packageName.length<=255); require(appName.isNotBlank() && appName.length<=160)
        val found=rest.select("workspace_apps",mapOf("user_id" to "eq.$userId","package_name" to "eq.$packageName"),limit=1)
        val p=JSONObject().put("user_id",userId).put("package_name",packageName).put("app_name",appName)
            .put("category",category.take(40)).put("operating_mode",operatingMode.take(40))
            .put("compatibility_reason",compatibilityReason.take(1000)).put("web_url",webUrl).put("pinned",pinned)
        if(found.length()==0) return rest.insert("workspace_apps",p).getJSONObject(0).getString("id")
        val id=found.getJSONObject(0).getString("id"); rest.update("workspace_apps",ownedFilter(id),p); return id
    }
    suspend fun removeWorkspaceApp(id:String)=deleteOwned("workspace_apps",id)

    suspend fun listWorkspaceWindows():List<WorkspaceWindow> {
        val rows=rest.select("workspace_windows",mapOf("user_id" to "eq.$userId"),order="z_index.asc")
        return (0 until rows.length()).map { i -> val r=rows.getJSONObject(i)
            WorkspaceWindow(id=r.getString("id"),userId=r.getString("user_id"),title=r.getString("title"),
                windowType=r.getString("window_type"),targetPackage=nullable(r,"target_package"),
                urlOrPath=nullable(r,"url_or_path"),noteContent=nullable(r,"note_content"),
                minimized=r.getBoolean("minimized"),maximized=r.getBoolean("maximized"),posX=r.getDouble("pos_x"),
                posY=r.getDouble("pos_y"),widthDp=r.getDouble("width_dp"),heightDp=r.getDouble("height_dp"),
                zIndex=r.getLong("z_index")) }
    }
    suspend fun createWorkspaceWindow(title:String,windowType:String,targetPackage:String?=null):String {
        require(title.isNotBlank() && title.length<=160)
        return rest.insert("workspace_windows",JSONObject().put("user_id",userId).put("title",title)
            .put("window_type",windowType.take(40)).put("target_package",targetPackage))
            .getJSONObject(0).getString("id")
    }
    suspend fun updateWorkspaceWindow(id:String,title:String?=null,urlOrPath:String?=null,noteContent:String?=null,
        minimized:Boolean?=null,maximized:Boolean?=null,posX:Double?=null,posY:Double?=null,
        widthDp:Double?=null,heightDp:Double?=null,zIndex:Long?=null) {
        requireUuid(id); val p=JSONObject()
        title?.let { p.put("title",it.take(160)) }; urlOrPath?.let { p.put("url_or_path",it.take(2000)) }
        noteContent?.let { p.put("note_content",it.take(12000)) }; minimized?.let { p.put("minimized",it) }
        maximized?.let { p.put("maximized",it) }; posX?.let { p.put("pos_x",it.coerceIn(-10000.0,10000.0)) }
        posY?.let { p.put("pos_y",it.coerceIn(-10000.0,10000.0)) }
        widthDp?.let { p.put("width_dp",it.coerceIn(120.0,4000.0)) }
        heightDp?.let { p.put("height_dp",it.coerceIn(120.0,4000.0)) }
        zIndex?.let { p.put("z_index",it.coerceAtLeast(0L)) }
        if(p.length()>0) rest.update("workspace_windows",ownedFilter(id),p)
    }
    suspend fun deleteWorkspaceWindow(id:String)=deleteOwned("workspace_windows",id)

    private suspend fun deleteOwned(table:String,id:String) {
        requireUuid(id); rest.delete(table,mapOf("id" to "eq.$id","user_id" to "eq.$userId"))
    }
    private fun ownedFilter(id:String)=mapOf("id" to "eq.$id","user_id" to "eq.$userId")
    private fun requireCompanion(id:String) { require(id=="mikasa" || id=="eren") }
    private fun requireUuid(id:String) {
        require(runCatching { UUID.fromString(id) }.isSuccess) { "Invalid record ID." }
    }
    private fun nullable(row:JSONObject,key:String):String? =
        row.optString(key).takeIf { it.isNotBlank() && it!="null" }
}
