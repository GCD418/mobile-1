package gcd.testing.firstproject.plans.domain.model

enum class PlanStatus {
    VOTING,
    CONFIRMED,
    ;

    companion object {
        fun fromKey(raw: String?): PlanStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: VOTING
    }
}

data class DateOption(
    val id: String,
    val dayLabel: String,
    val dateLabel: String,
    val timeLabel: String,
    val scheduledAtMillis: Long? = null,
    val voterIds: List<String> = emptyList(),
    val voterNames: Map<String, String> = emptyMap(),
)

data class Venue(
    val id: String,
    val name: String,
    val address: String,
    val category: String,
    val rating: Double,
    val distanceLabel: String,
    val pinX: Float = 0.5f,
    val pinY: Float = 0.45f,
)

data class PlanEvent(
    val id: String,
    val groupId: String,
    val groupName: String,
    val title: String,
    val createdByUserId: String,
    val createdByName: String,
    val status: PlanStatus,
    val dateOptions: List<DateOption>,
    val confirmedDateOptionId: String? = null,
    val proposedVenue: Venue? = null,
    val createdAt: Long = 0L,
    val expiresAt: Long = 0L,
)

object VenueCatalog {
    val curatedVenues: List<Venue> = listOf(
        Venue(
            id = "nobu",
            name = "Nobu Downtown",
            address = "903 N La Cienega Blvd",
            category = "Japanese · $$$$",
            rating = 4.8,
            distanceLabel = "0.3 mi",
            pinX = 0.52f,
            pinY = 0.36f,
        ),
        Venue(
            id = "catch_la",
            name = "Catch LA",
            address = "8715 Melrose Ave",
            category = "Seafood · $$$",
            rating = 4.6,
            distanceLabel = "0.7 mi",
            pinX = 0.28f,
            pinY = 0.50f,
        ),
        Venue(
            id = "craigs",
            name = "Craig's Restaurant",
            address = "8826 Melrose Ave",
            category = "American · $$$",
            rating = 4.5,
            distanceLabel = "0.8 mi",
            pinX = 0.61f,
            pinY = 0.56f,
        ),
        Venue(
            id = "gracias_madre",
            name = "Gracias Madre",
            address = "8905 Melrose Ave",
            category = "Mexican · $$",
            rating = 4.4,
            distanceLabel = "0.9 mi",
            pinX = 0.78f,
            pinY = 0.43f,
        ),
        Venue(
            id = "bowlero",
            name = "Bowlero Hollywood",
            address = "6801 Hollywood Blvd",
            category = "Bowling & Arcade · $$",
            rating = 4.5,
            distanceLabel = "1.4 mi",
            pinX = 0.40f,
            pinY = 0.30f,
        ),
    )
}
