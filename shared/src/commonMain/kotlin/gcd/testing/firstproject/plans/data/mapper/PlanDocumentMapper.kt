package gcd.testing.firstproject.plans.data.mapper

import gcd.testing.firstproject.plans.domain.model.DateOption
import gcd.testing.firstproject.plans.domain.model.PlanEvent
import gcd.testing.firstproject.plans.domain.model.PlanStatus
import gcd.testing.firstproject.plans.domain.model.Venue

object PlanDocumentMapper {

    fun from(documentId: String, fields: Map<String, Any?>): PlanEvent {
        val rawOptions = (fields["dateOptions"] as? List<*>)
            ?.mapIndexedNotNull { index, item ->
                val map = item as? Map<*, *> ?: return@mapIndexedNotNull null
                val id = map["id"]?.toString()?.takeIf(String::isNotBlank) ?: "opt_$index"
                val voterIds = (map["voterIds"] as? List<*>)
                    ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
                    .orEmpty()
                val voterNames = (map["voterNames"] as? Map<*, *>)
                    ?.entries
                    ?.mapNotNull { (k, v) ->
                        val key = k?.toString() ?: return@mapNotNull null
                        val value = v?.toString() ?: return@mapNotNull null
                        key to value
                    }
                    ?.toMap()
                    .orEmpty()
                DateOption(
                    id = id,
                    dayLabel = map["dayLabel"]?.toString().orEmpty(),
                    dateLabel = map["dateLabel"]?.toString().orEmpty(),
                    timeLabel = map["timeLabel"]?.toString().orEmpty(),
                    scheduledAtMillis = (map["scheduledAtMillis"] as? Number)?.toLong(),
                    voterIds = voterIds,
                    voterNames = voterNames,
                )
            }
            .orEmpty()

        val venueMap = fields["proposedVenue"] as? Map<*, *>
        val venue = venueMap?.let { vm ->
            val name = vm["name"]?.toString()?.takeIf(String::isNotBlank) ?: return@let null
            Venue(
                id = vm["id"]?.toString().orEmpty().ifBlank { "custom" },
                name = name,
                address = vm["address"]?.toString().orEmpty(),
                category = vm["category"]?.toString().orEmpty(),
                rating = (vm["rating"] as? Number)?.toDouble() ?: 4.5,
                distanceLabel = vm["distanceLabel"]?.toString().orEmpty(),
                pinX = (vm["pinX"] as? Number)?.toFloat() ?: 0.5f,
                pinY = (vm["pinY"] as? Number)?.toFloat() ?: 0.45f,
            )
        }

        return PlanEvent(
            id = documentId,
            groupId = fields["groupId"]?.toString().orEmpty(),
            groupName = fields["groupName"]?.toString().orEmpty().ifBlank { "Group" },
            title = fields["title"]?.toString()?.trim().orEmpty().ifBlank { "Untitled Plan" },
            createdByUserId = fields["createdByUserId"]?.toString().orEmpty(),
            createdByName = fields["createdByName"]?.toString().orEmpty().ifBlank { "Organizer" },
            status = PlanStatus.fromKey(fields["status"]?.toString()),
            dateOptions = rawOptions,
            confirmedDateOptionId = fields["confirmedDateOptionId"]?.toString()?.takeIf(String::isNotBlank),
            proposedVenue = venue,
            createdAt = (fields["createdAt"] as? Number)?.toLong() ?: 0L,
            expiresAt = (fields["expiresAt"] as? Number)?.toLong() ?: 0L,
        )
    }

    fun dateOptionToMap(option: DateOption): Map<String, Any> = buildMap {
        put("id", option.id)
        put("dayLabel", option.dayLabel)
        put("dateLabel", option.dateLabel)
        put("timeLabel", option.timeLabel)
        option.scheduledAtMillis?.let { put("scheduledAtMillis", it) }
        put("voterIds", option.voterIds)
        put("voterNames", option.voterNames)
    }

    fun venueToMap(venue: Venue): Map<String, Any> = mapOf(
        "id" to venue.id,
        "name" to venue.name,
        "address" to venue.address,
        "category" to venue.category,
        "rating" to venue.rating,
        "distanceLabel" to venue.distanceLabel,
        "pinX" to venue.pinX,
        "pinY" to venue.pinY,
    )
}
