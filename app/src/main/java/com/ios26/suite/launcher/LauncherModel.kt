package com.ios26.suite.launcher

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed interface HomeItem {
    val id: String
}

data class AppItem(val key: String) : HomeItem {
    override val id: String get() = key
}

data class FolderItem(val fid: String, val name: String, val keys: List<String>) : HomeItem {
    override val id: String get() = fid
}

data class HomeLayout(val pages: List<List<HomeItem>>, val dock: List<HomeItem>)

data class Slot(val dock: Boolean, val page: Int, val index: Int)

object LauncherModel {
    val layout = MutableStateFlow(HomeLayout(listOf(emptyList()), emptyList()))
    private var prefs: SharedPreferences? = null
    private var libraryOnly = mutableSetOf<String>()
    private var capacity = 24
    private var seeded = false

    fun init(ctx: Context) {
        if (prefs != null) return
        prefs = ctx.applicationContext.getSharedPreferences("layout", Context.MODE_PRIVATE)
        load()
    }

    fun reset() {
        prefs?.edit()?.clear()?.apply()
        libraryOnly = mutableSetOf()
        seeded = false
        layout.value = HomeLayout(listOf(emptyList()), emptyList())
    }

    fun itemAt(slot: Slot): HomeItem? {
        val l = layout.value
        return if (slot.dock) l.dock.getOrNull(slot.index) else l.pages.getOrNull(slot.page)?.getOrNull(slot.index)
    }

    /** Drops uninstalled apps, appends newly installed ones, seeds the dock once and reflows to [cap] cells per page. */
    fun reconcile(apps: List<AppEntry>, cap: Int, dockPackages: List<String>) {
        capacity = cap
        val valid = apps.map { it.key }.toHashSet()
        val l = layout.value
        val pages = l.pages.map { page -> page.mapNotNull { sanitize(it, valid) }.toMutableList() }.toMutableList()
        val dock = l.dock.mapNotNull { sanitize(it, valid) }.toMutableList()
        if (!seeded && dock.isEmpty() && pages.all { it.isEmpty() }) {
            dockPackages.forEach { pkg ->
                apps.firstOrNull { it.pkg == pkg }?.let { if (dock.size < 4) dock.add(AppItem(it.key)) }
            }
        }
        seeded = true
        val placed = HashSet<String>()
        (pages.flatten() + dock).forEach { collect(it, placed) }
        val fresh = apps.filter { it.key !in placed && it.key !in libraryOnly }
        if (pages.isEmpty()) pages.add(mutableListOf())
        fresh.forEach { pages.last().add(AppItem(it.key)) }
        commit(pages, dock)
    }

    private fun sanitize(i: HomeItem, valid: Set<String>): HomeItem? = when (i) {
        is AppItem -> if (i.key in valid) i else null
        is FolderItem -> {
            val keys = i.keys.filter { it in valid }
            when {
                keys.isEmpty() -> null
                keys.size == 1 -> AppItem(keys[0])
                else -> i.copy(keys = keys)
            }
        }
    }

    private fun collect(i: HomeItem, into: MutableSet<String>) {
        when (i) {
            is AppItem -> into.add(i.key)
            is FolderItem -> into.addAll(i.keys)
        }
    }

    private fun edit(block: (MutableList<MutableList<HomeItem>>, MutableList<HomeItem>) -> Unit) {
        val l = layout.value
        val pages = l.pages.map { it.toMutableList() }.toMutableList()
        val dock = l.dock.toMutableList()
        block(pages, dock)
        commit(pages, dock)
    }

    private fun listFor(pages: MutableList<MutableList<HomeItem>>, dock: MutableList<HomeItem>, slot: Slot): MutableList<HomeItem>? {
        if (slot.dock) return dock
        while (pages.size <= slot.page && slot.page < 64) pages.add(mutableListOf())
        return pages.getOrNull(slot.page)
    }

    fun move(from: Slot, to: Slot) = edit { pages, dock ->
        val src = listFor(pages, dock, from) ?: return@edit
        if (from.index !in src.indices) return@edit
        if (to.dock && !from.dock && dock.size >= 4) return@edit
        val dst = listFor(pages, dock, to) ?: return@edit
        val item = src.removeAt(from.index)
        var idx = to.index
        if (src === dst && from.index < idx) idx -= 1
        dst.add(idx.coerceIn(0, dst.size), item)
    }

    fun mergeIntoFolder(from: Slot, to: Slot) = edit { pages, dock ->
        val src = listFor(pages, dock, from) ?: return@edit
        val dst = listFor(pages, dock, to) ?: return@edit
        val dragged = src.getOrNull(from.index) as? AppItem ?: return@edit
        val target = dst.getOrNull(to.index) ?: return@edit
        if (target.id == dragged.id) return@edit
        when (target) {
            is AppItem -> dst[to.index] = FolderItem(UUID.randomUUID().toString(), "Folder", kotlin.collections.listOf(target.key, dragged.key))
            is FolderItem -> dst[to.index] = target.copy(keys = target.keys + dragged.key)
        }
        src.remove(dragged)
    }

    fun removeFromHome(slot: Slot) = edit { pages, dock ->
        val src = listFor(pages, dock, slot) ?: return@edit
        val item = src.getOrNull(slot.index) ?: return@edit
        src.removeAt(slot.index)
        collect(item, libraryOnly)
    }

    fun renameFolder(fid: String, name: String) = edit { pages, dock ->
        fun fix(list: MutableList<HomeItem>) {
            val i = list.indexOfFirst { it.id == fid }
            if (i >= 0) list[i] = (list[i] as FolderItem).copy(name = name.ifBlank { "Folder" })
        }
        pages.forEach { fix(it) }
        fix(dock)
    }

    fun removeFromFolder(fid: String, key: String) = edit { pages, dock ->
        fun fix(list: MutableList<HomeItem>): Boolean {
            val i = list.indexOfFirst { it.id == fid }
            if (i < 0) return false
            val f = list[i] as FolderItem
            val keys = f.keys - key
            if (keys.size <= 1) {
                if (keys.isEmpty()) list.removeAt(i) else list[i] = AppItem(keys[0])
            } else list[i] = f.copy(keys = keys)
            return true
        }
        if (!(pages.any { fix(it) } || fix(dock))) return@edit
        libraryOnly.remove(key)
        if (pages.isEmpty()) pages.add(mutableListOf())
        pages.last().add(AppItem(key))
    }

    fun addToLibraryOnlyRestore(key: String) {
        libraryOnly.remove(key)
        save()
    }

    private fun commit(pages: MutableList<MutableList<HomeItem>>, dock: MutableList<HomeItem>) {
        while (dock.size > 4) {
            if (pages.isEmpty()) pages.add(mutableListOf())
            pages.last().add(dock.removeAt(dock.size - 1))
        }
        var i = 0
        while (i < pages.size) {
            val p = pages[i]
            if (capacity > 0 && p.size > capacity) {
                if (i + 1 >= pages.size) pages.add(mutableListOf())
                val excess = p.subList(capacity, p.size).toList()
                while (p.size > capacity) p.removeAt(p.size - 1)
                pages[i + 1].addAll(0, excess)
            }
            i++
        }
        val cleaned = pages.filter { it.isNotEmpty() }.map { it.toList() }
        layout.value = HomeLayout(if (cleaned.isEmpty()) kotlin.collections.listOf(emptyList()) else cleaned, dock.toList())
        save()
    }

    private fun itemJson(i: HomeItem): JSONObject = when (i) {
        is AppItem -> JSONObject().put("t", "a").put("k", i.key)
        is FolderItem -> JSONObject().put("t", "f").put("id", i.fid).put("n", i.name).put("k", JSONArray(i.keys))
    }

    private fun parseItem(o: JSONObject): HomeItem? = when (o.optString("t")) {
        "a" -> AppItem(o.getString("k"))
        "f" -> {
            val arr = o.getJSONArray("k")
            FolderItem(o.getString("id"), o.optString("n", "Folder"), (0 until arr.length()).map { arr.getString(it) })
        }
        else -> null
    }

    private fun save() {
        val l = layout.value
        val root = JSONObject()
        root.put("pages", JSONArray(l.pages.map { page -> JSONArray(page.map { itemJson(it) }) }))
        root.put("dock", JSONArray(l.dock.map { itemJson(it) }))
        root.put("lib", JSONArray(libraryOnly.toList()))
        root.put("seeded", seeded)
        prefs?.edit()?.putString("json", root.toString())?.apply()
    }

    private fun load() {
        val raw = prefs?.getString("json", null) ?: return
        try {
            val root = JSONObject(raw)
            val pa = root.getJSONArray("pages")
            val pages = (0 until pa.length()).map { pi ->
                val arr = pa.getJSONArray(pi)
                (0 until arr.length()).mapNotNull { parseItem(arr.getJSONObject(it)) }
            }
            val da = root.getJSONArray("dock")
            val dock = (0 until da.length()).mapNotNull { parseItem(da.getJSONObject(it)) }
            val la = root.optJSONArray("lib")
            libraryOnly = (0 until (la?.length() ?: 0)).map { la!!.getString(it) }.toMutableSet()
            seeded = root.optBoolean("seeded", false)
            layout.value = HomeLayout(if (pages.isEmpty()) kotlin.collections.listOf(emptyList()) else pages, dock)
        } catch (_: Exception) {
        }
    }
}
