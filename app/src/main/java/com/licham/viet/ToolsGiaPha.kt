package com.licham.viet

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

private val TreeBlue = Color(0xFF004AAD)
private val TreeGold = Color(0xFFFBBF24)
private val TreeLine = Color(0xFF94A3B8)
private val TreeSurface = Color(0xFFF8FAFC)

data class FamilyMember(
    val id: String,
    val name: String,
    val spouse: String? = null,
    val generation: Int,
    val parentId: String? = null,
    val birthYear: Int? = null,
    val deathYear: Int? = null,
    val branch: String = "Chính chi",
    val note: String = ""
)

private fun JSONObject.optNullableInt(key: String): Int? {
    if (!has(key) || isNull(key)) return null
    return when (val v = opt(key)) {
        is Number -> v.toInt()
        is String -> v.trim().toIntOrNull()
        else -> null
    }
}

private object GiaPhaStore {
    private const val ASSET_PATH = "utilities/giapha_sample.json"
    private const val OVERRIDE_FILE = "utilities_override/giapha_current.json"

    fun defaultMembers(): List<FamilyMember> = listOf(
        FamilyMember("g1_1", "Cụ Tổ Nguyễn Văn A", "Cụ Bà Trần Thị B", 1, null, 1910, 1988, "Chi trưởng", "Thủy tổ lập nghiệp."),
        FamilyMember("g2_1", "Nguyễn Văn C", "Lê Thị D", 2, "g1_1", 1938, 2014, "Chi trưởng", "Trưởng nam."),
        FamilyMember("g2_2", "Nguyễn Văn E", "Phạm Thị F", 2, "g1_1", 1944, null, "Chi thứ", "Chi thứ."),
        FamilyMember("g3_1", "Nguyễn Minh G", "Hoàng Thị H", 3, "g2_1", 1968, null, "Chi trưởng", ""),
        FamilyMember("g4_1", "Nguyễn Gia P", null, 4, "g3_1", 1998, null, "Chi trưởng", "")
    )

    fun load(context: Context): Pair<String, List<FamilyMember>> {
        val overrideFile = File(context.filesDir, OVERRIDE_FILE)
        val overrideParsed = if (overrideFile.exists()) {
            runCatching { parseJson(overrideFile.readText()) }.getOrNull()
        } else {
            null
        }
        if (overrideParsed != null && overrideParsed.second.isNotEmpty()) {
            return overrideParsed
        }

        val assetParsed = runCatching {
            val raw = context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
            parseJson(raw)
        }.getOrNull()
        if (assetParsed != null && assetParsed.second.isNotEmpty()) {
            return assetParsed
        }

        return "Gia phả dòng tộc" to defaultMembers()
    }

    private fun parseJson(raw: String): Pair<String, List<FamilyMember>> {
        val root = JSONObject(raw)
        val clan = root.optString("clanName", "Gia phả dòng tộc").ifBlank { "Gia phả dòng tộc" }
        val arr = root.optJSONArray("members") ?: JSONArray()
        val list = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val rawSpouse = o.optString("spouse", "").trim()
                val rawParent = o.optString("parentId", "").trim()
                add(
                    FamilyMember(
                        id = o.optString("id", "m_$i").ifBlank { "m_$i" },
                        name = o.optString("name", "Không rõ tên").ifBlank { "Không rõ tên" },
                        spouse = rawSpouse.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) },
                        generation = (o.optNullableInt("generation") ?: 1).coerceAtLeast(1),
                        parentId = rawParent.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) },
                        birthYear = o.optNullableInt("birthYear"),
                        deathYear = o.optNullableInt("deathYear"),
                        branch = o.optString("branch", "Chính chi").ifBlank { "Chính chi" },
                        note = o.optString("note", "")
                    )
                )
            }
        }
        return clan to list
    }

    fun save(context: Context, clanName: String, members: List<FamilyMember>) {
        runCatching {
            val arr = JSONArray()
            members.forEach { m ->
                arr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("name", m.name)
                        put("spouse", m.spouse ?: JSONObject.NULL)
                        put("generation", m.generation)
                        put("parentId", m.parentId ?: JSONObject.NULL)
                        put("birthYear", m.birthYear ?: JSONObject.NULL)
                        put("deathYear", m.deathYear ?: JSONObject.NULL)
                        put("branch", m.branch)
                        put("note", m.note)
                    }
                )
            }
            val root = JSONObject().apply {
                put("version", 1)
                put("clanName", clanName)
                put("members", arr)
            }
            val target = File(context.filesDir, OVERRIDE_FILE)
            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, "${target.name}.tmp")
            temp.writeText(root.toString(2))
            if (target.exists()) target.delete()
            temp.renameTo(target)
        }
    }
}

private data class TreeNodeLayout(
    val member: FamilyMember,
    val xIndex: Float,
    val depth: Int
)

private fun computeTreeLayout(members: List<FamilyMember>): List<TreeNodeLayout> {
    if (members.isEmpty()) return emptyList()
    val byId = members.associateBy { it.id }
    val childrenMap = members.groupBy { it.parentId }
    val roots = members.filter { it.parentId == null || it.parentId !in byId }
        .ifEmpty { listOf(members.first()) }

    val visited = mutableSetOf<String>()
    var leafCounter = 0f
    val result = mutableListOf<TreeNodeLayout>()

    fun dfs(node: FamilyMember, depth: Int): Float {
        if (!visited.add(node.id)) return leafCounter
        val kids = childrenMap[node.id].orEmpty()
        val xPos = if (kids.isEmpty()) {
            val cur = leafCounter
            leafCounter += 1f
            cur
        } else {
            val childXs = kids.map { dfs(it, depth + 1) }
            childXs.average().toFloat()
        }
        result += TreeNodeLayout(node, xPos, depth.coerceAtLeast(0))
        return xPos
    }

    roots.forEach { root ->
        dfs(root, root.generation - 1)
        leafCounter += 0.6f
    }

    members.filter { it.id !in visited }.forEachIndexed { idx, m ->
        result += TreeNodeLayout(m, leafCounter + idx, (m.generation - 1).coerceAtLeast(0))
    }
    return result
}

@Composable
fun GiaPhaTool() {
    val context = LocalContext.current
    val density = LocalDensity.current
    val loaded = remember(context) {
        runCatching { GiaPhaStore.load(context) }
            .getOrElse { "Gia phả dòng tộc" to GiaPhaStore.defaultMembers() }
    }

    var clanName by rememberSaveable { mutableStateOf(loaded.first) }
    var members by remember { mutableStateOf(loaded.second.ifEmpty { GiaPhaStore.defaultMembers() }) }
    val safeMembers = members.ifEmpty { GiaPhaStore.defaultMembers() }

    var query by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf(safeMembers.firstOrNull()?.id.orEmpty()) }
    var showAddForm by rememberSaveable { mutableStateOf(false) }

    var newName by rememberSaveable { mutableStateOf("") }
    var newSpouse by rememberSaveable { mutableStateOf("") }
    var newParentId by rememberSaveable { mutableStateOf(safeMembers.firstOrNull()?.id.orEmpty()) }
    var newBranch by rememberSaveable { mutableStateOf("Chi trưởng") }
    var newBirth by rememberSaveable { mutableStateOf("") }
    var newNote by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(safeMembers) {
        if (safeMembers.isNotEmpty()) {
            if (selectedId.isBlank() || safeMembers.none { it.id == selectedId }) {
                selectedId = safeMembers.first().id
            }
            if (newParentId.isBlank() || safeMembers.none { it.id == newParentId }) {
                newParentId = safeMembers.first().id
            }
        }
    }

    val matchedIds = remember(query, safeMembers) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) emptySet()
        else safeMembers.filter {
            q in it.name.lowercase() ||
                (it.spouse?.lowercase()?.contains(q) == true) ||
                q in it.branch.lowercase()
        }.map { it.id }.toSet()
    }

    val selectedMember = safeMembers.firstOrNull { it.id == selectedId } ?: safeMembers.firstOrNull()
    val layouts = remember(safeMembers) {
        runCatching { computeTreeLayout(safeMembers) }
            .getOrElse {
                safeMembers.mapIndexed { idx, m ->
                    TreeNodeLayout(m, idx.toFloat(), (m.generation - 1).coerceAtLeast(0))
                }
            }
    }
    val layoutById = remember(layouts) { layouts.associateBy { it.member.id } }

    val nodeWidth: Dp = 176.dp
    val nodeHeight: Dp = 92.dp
    val colGap: Dp = 24.dp
    val rowGap: Dp = 56.dp

    val maxX = (layouts.maxOfOrNull { it.xIndex } ?: 0f) + 1f
    val maxDepth = (layouts.maxOfOrNull { it.depth } ?: 0) + 1
    val canvasWidth = ((nodeWidth + colGap).value * maxX + colGap.value).dp.coerceAtLeast(360.dp)
    val canvasHeight = ((nodeHeight + rowGap).value * maxDepth + rowGap.value).dp.coerceAtLeast(240.dp)

    Panel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(clanName, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TreeBlue)
                Text(
                    "${safeMembers.size} thành viên · ${safeMembers.maxOfOrNull { it.generation } ?: 1} đời",
                    fontSize = 12.sp,
                    color = ToolSub
                )
            }
            OutlinedButton(onClick = { showAddForm = !showAddForm }) {
                Text(if (showAddForm) "Đóng" else "+ Thêm người")
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Tìm tên, vợ/chồng hoặc chi") },
            singleLine = true
        )
    }

    if (showAddForm) {
        Panel {
            Text("Thêm thành viên vào cây gia phả", fontWeight = FontWeight.Bold, color = TreeBlue)
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Họ và tên *") },
                singleLine = true
            )
            OutlinedTextField(
                value = newSpouse,
                onValueChange = { newSpouse = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Vợ/Chồng (tùy chọn)") },
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newBranch,
                    onValueChange = { newBranch = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("Chi") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = newBirth,
                    onValueChange = { newBirth = it.filter(Char::isDigit).take(4) },
                    modifier = Modifier.width(120.dp),
                    label = { Text("Năm sinh") },
                    singleLine = true
                )
            }

            if (safeMembers.isNotEmpty()) {
                Text("Cha/Mẹ trực hệ:", fontSize = 12.sp, color = ToolSub)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    safeMembers.forEach { m ->
                        val active = m.id == newParentId
                        FilterChip(
                            selected = active,
                            onClick = { newParentId = m.id },
                            label = {
                                Text(
                                    "Đ${m.generation} · ${m.name}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = newNote,
                onValueChange = { newNote = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Ghi chú") }
            )

            Button(
                onClick = {
                    val clean = newName.trim()
                    if (clean.isEmpty()) return@Button
                    val parent = safeMembers.firstOrNull { it.id == newParentId }
                    val gen = (parent?.generation ?: 0) + 1
                    val created = FamilyMember(
                        id = "m_${System.currentTimeMillis()}",
                        name = clean,
                        spouse = newSpouse.trim().ifEmpty { null },
                        generation = gen,
                        parentId = parent?.id,
                        birthYear = newBirth.toIntOrNull(),
                        branch = newBranch.trim().ifEmpty { "Chính chi" },
                        note = newNote.trim()
                    )
                    val updated = safeMembers + created
                    members = updated
                    selectedId = created.id
                    GiaPhaStore.save(context, clanName, updated)
                    newName = ""
                    newSpouse = ""
                    newBirth = ""
                    newNote = ""
                    showAddForm = false
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Lưu vào gia phả (offline)")
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = TreeSurface,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Box(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .size(width = canvasWidth, height = canvasHeight)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val nw = nodeWidth.toPx()
                val nh = nodeHeight.toPx()
                val cg = colGap.toPx()
                val rg = rowGap.toPx()

                layouts.forEach { node ->
                    val parent = node.member.parentId?.let { layoutById[it] } ?: return@forEach
                    val px = cg + parent.xIndex * (nw + cg) + nw / 2f
                    val py = rg / 2f + parent.depth * (nh + rg) + nh
                    val cx = cg + node.xIndex * (nw + cg) + nw / 2f
                    val cy = rg / 2f + node.depth * (nh + rg)
                    val midY = (py + cy) / 2f

                    val isHighlight = node.member.id == selectedId || parent.member.id == selectedId
                    val strokeColor = if (isHighlight) TreeBlue else TreeLine
                    val strokeW = if (isHighlight) 3.dp.toPx() else 2.dp.toPx()
                    val dash = if (node.member.deathYear != null) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null

                    drawLine(strokeColor, Offset(px, py), Offset(px, midY), strokeW, pathEffect = dash)
                    drawLine(strokeColor, Offset(px, midY), Offset(cx, midY), strokeW, pathEffect = dash)
                    drawLine(strokeColor, Offset(cx, midY), Offset(cx, cy), strokeW, pathEffect = dash)
                }
            }

            layouts.forEach { node ->
                val m = node.member
                val isSelected = m.id == selectedId
                val isMatch = m.id in matchedIds
                val offsetXPx = with(density) { (colGap + (nodeWidth + colGap) * node.xIndex).roundToPx() }
                val offsetYPx = with(density) { ((rowGap / 2) + (nodeHeight + rowGap) * node.depth).roundToPx() }

                Surface(
                    modifier = Modifier
                        .offset { IntOffset(offsetXPx, offsetYPx) }
                        .size(width = nodeWidth, height = nodeHeight)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedId = m.id },
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isSelected -> TreeBlue
                        isMatch -> Color(0xFFFEF9C3)
                        else -> Color.White
                    },
                    border = BorderStroke(
                        width = if (isSelected || isMatch) 2.dp else 1.dp,
                        color = if (isSelected) TreeGold else if (isMatch) Color(0xFFD97706) else Color(0xFFCBD5E1)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "Đời ${m.generation}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) TreeGold else TreeBlue
                            )
                            Text(
                                m.branch,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isSelected) Color.White.copy(alpha = 0.85f) else ToolSub
                            )
                        }
                        Text(
                            m.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isSelected) Color.White else Color(0xFF0F172A)
                        )
                        Text(
                            m.spouse?.let { "Phối ngẫu: $it" } ?: run {
                                val years = listOfNotNull(m.birthYear, m.deathYear).joinToString("–")
                                years.ifEmpty { "Chưa cập nhật" }
                            },
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isSelected) Color.White.copy(alpha = 0.9f) else ToolSub
                        )
                    }
                }
            }
        }
    }

    selectedMember?.let { m ->
        val parent = safeMembers.firstOrNull { it.id == m.parentId }
        val children = safeMembers.filter { it.parentId == m.id }
        Rows(
            listOf(
                "Họ tên" to "${m.name} (Đời ${m.generation} · ${m.branch})",
                "Vợ / Chồng" to (m.spouse ?: "Chưa cập nhật"),
                "Năm sinh – mất" to (listOfNotNull(m.birthYear, m.deathYear).joinToString(" – ").ifEmpty { "Chưa rõ" }),
                "Cha / Mẹ" to (parent?.name ?: "Thủy tổ / Gốc cây"),
                "Con cháu trực hệ" to (children.joinToString(", ") { it.name }.ifEmpty { "Chưa có" }),
                "Ghi chú" to (m.note.ifEmpty { "Không có" })
            )
        )
    }
}
