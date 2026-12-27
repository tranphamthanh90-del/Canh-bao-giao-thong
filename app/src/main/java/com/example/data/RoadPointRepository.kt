package com.example.data

import com.example.model.AlertKind
import com.example.model.PointSource
import com.example.model.RoadPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class RoadPointRepository(private val dao: RoadPointDao) {

    val customPoints: Flow<List<RoadPoint>> = dao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun ensureSeeded() {
        if (dao.count() == 0) {
            val now = System.currentTimeMillis()
            val samples = listOf(
                RoadPointEntity(
                    id = "sample_1",
                    kind = AlertKind.SPEED_CAMERA.id,
                    title = "CAMERA PHẠT NGUỘI",
                    voiceText = "Phía trước có camera phạt nguội",
                    lat = 10.8019,
                    lng = 106.7147,
                    source = PointSource.CUSTOM.id,
                    createdAt = now
                ),
                RoadPointEntity(
                    id = "sample_2",
                    kind = AlertKind.NO_LEFT_TURN.id,
                    title = "CẤM RẼ TRÁI",
                    voiceText = "Phía trước cấm rẽ trái",
                    lat = 10.7769,
                    lng = 106.7009,
                    source = PointSource.CUSTOM.id,
                    createdAt = now - 1000L
                )
            )
            dao.insertAll(samples)
        }
    }

    suspend fun addPoint(point: RoadPoint) {
        dao.insert(RoadPointEntity.fromDomain(point))
    }

    suspend fun deletePoint(id: String) {
        dao.deleteById(id)
    }

    suspend fun importFromJson(rawJson: String): Int {
        val array = JSONArray(rawJson)
        val now = System.currentTimeMillis()
        val imported = mutableListOf<RoadPointEntity>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            if (!obj.has("lat") || !obj.has("lng")) continue
            val lat = obj.optDouble("lat", Double.NaN)
            val lng = obj.optDouble("lng", Double.NaN)
            if (lat.isNaN() || lng.isNaN()) continue

            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: "imp_${now}_$i"
            val kind = obj.optString("kind").takeIf { it.isNotBlank() } ?: AlertKind.SPEED_CAMERA.id
            val title = obj.optString("title").takeIf { it.isNotBlank() } ?: "ĐIỂM CẢNH BÁO"
            val voiceText = obj.optString("voiceText").takeIf { it.isNotBlank() } ?: title
            val value = if (obj.has("value") && !obj.isNull("value")) obj.optInt("value") else null

            imported.add(
                RoadPointEntity(
                    id = id,
                    kind = AlertKind.fromId(kind).id,
                    title = title,
                    voiceText = voiceText,
                    lat = lat,
                    lng = lng,
                    value = value,
                    source = PointSource.CUSTOM.id,
                    createdAt = now + i
                )
            )
        }
        if (imported.isNotEmpty()) {
            dao.insertAll(imported)
        }
        return imported.size
    }

    fun exportToJson(points: List<RoadPoint>): String {
        val array = JSONArray()
        for (pt in points) {
            val obj = JSONObject().apply {
                put("id", pt.id)
                put("kind", pt.kind.id)
                put("title", pt.title)
                put("voiceText", pt.voiceText)
                put("lat", pt.lat)
                put("lng", pt.lng)
                if (pt.value != null) put("value", pt.value)
                put("source", pt.source.id)
            }
            array.put(obj)
        }
        return array.toString(2)
    }
}
