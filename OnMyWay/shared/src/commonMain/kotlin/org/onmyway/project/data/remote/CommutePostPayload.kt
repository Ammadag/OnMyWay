package org.onmyway.project.data.remote

import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.onmyway.project.data.local.dao.MyCommutePostWithDetails

fun LocalTime.formatHhMm(): String =
    "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

fun MyCommutePostWithDetails.toPayloadJsonObject(): JsonObject = buildJsonObject {
    put("id", post.id)
    put("post_type", post.postType.name.lowercase())
    put("status", post.status.name.lowercase())
    put("visibility", post.visibility.name.lowercase())
    put("pickup_title", post.pickupTitle)
    put("pickup_lat", post.pickupLat)
    put("pickup_lng", post.pickupLng)
    put("dropoff_title", post.dropOffTitle)
    put("dropoff_lat", post.dropOffLat)
    put("dropoff_lng", post.dropOffLng)
    put("departure_from", post.departureFrom.formatHhMm())
    put("departure_to", post.departureTo.formatHhMm())

    val daysMask = post.commuteDays.fold(0) { acc, d -> acc or (1 shl d.ordinal) }
    put("commute_days", daysMask)
    put("time_zone_id", post.timeZoneId)

    post.note?.takeIf { it.isNotBlank() }?.let { put("note", it) }

    offer?.let { o ->
        put("offer", buildJsonObject {
            put("total_seats", o.totalSeats)
            o.vehicleId?.let { put("vehicle_id", it) }
            o.fuelShareSuggestionPkr?.let { put("fuel_share_suggestion_pkr", it) }
            put("pickup_radius_m", o.pickupRadiusMeters)
            put("dropoff_radius_m", o.dropOffRadiusMeters)
            put("ac_available", o.acAvailable)
            put("smoking_allowed", o.smokingAllowed)
        })
    }

    request?.let { r ->
        put("request", buildJsonObject {
            put("seats_needed", r.seatsNeeded)
            r.budgetMinPkr?.let { put("budget_min_pkr", it) }
            r.budgetMaxPkr?.let { put("budget_max_pkr", it) }
            r.latestArrival?.let { put("latest_arrival", it.formatHhMm()) }
            put("can_walk_to_pickup", r.canWalkToPickup)
        })
    }
}
