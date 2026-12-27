package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AlertKind
import com.example.model.PointSource
import com.example.model.RoadPoint

@Entity(tableName = "road_points")
data class RoadPointEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val title: String,
    val voiceText: String,
    val lat: Double,
    val lng: Double,
    val value: Int? = null,
    val source: String = PointSource.CUSTOM.id,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): RoadPoint = RoadPoint(
        id = id,
        kind = AlertKind.fromId(kind),
        title = title,
        voiceText = voiceText,
        lat = lat,
        lng = lng,
        value = value,
        source = PointSource.fromId(source)
    )

    companion object {
        fun fromDomain(point: RoadPoint, createdAt: Long = System.currentTimeMillis()): RoadPointEntity =
            RoadPointEntity(
                id = point.id,
                kind = point.kind.id,
                title = point.title,
                voiceText = point.voiceText,
                lat = point.lat,
                lng = point.lng,
                value = point.value,
                source = point.source.id,
                createdAt = createdAt
            )
    }
}
