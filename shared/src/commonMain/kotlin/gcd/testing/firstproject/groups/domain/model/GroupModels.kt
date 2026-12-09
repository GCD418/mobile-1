package gcd.testing.firstproject.groups.domain.model

enum class GroupIconType {
    CREW,
    FOOD,
    MOVIES,
    OUTDOORS,
    ;

    companion object {
        fun fromKey(raw: String?): GroupIconType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CREW
    }
}

data class PlanGroup(
    val id: String,
    val name: String,
    val description: String,
    val icon: GroupIconType,
    val inviteCode: String,
    val createdBy: String,
    val memberIds: List<String>,
    val memberNames: Map<String, String>,
    val createdAt: Long,
)
