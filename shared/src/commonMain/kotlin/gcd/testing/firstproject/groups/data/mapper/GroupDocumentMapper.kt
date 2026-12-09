package gcd.testing.firstproject.groups.data.mapper

import gcd.testing.firstproject.groups.domain.model.GroupIconType
import gcd.testing.firstproject.groups.domain.model.PlanGroup

object GroupDocumentMapper {

    fun from(documentId: String, fields: Map<String, Any?>): PlanGroup {
        val rawMemberIds = (fields["memberIds"] as? List<*>)
            ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
            .orEmpty()

        val rawMemberNames = (fields["memberNames"] as? Map<*, *>)
            ?.entries
            ?.mapNotNull { (k, v) ->
                val key = k?.toString()?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                val value = v?.toString()?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                key to value
            }
            ?.toMap()
            .orEmpty()

        return PlanGroup(
            id = documentId,
            name = fields["name"]?.toString()?.trim().orEmpty().ifEmpty { "Untitled Group" },
            description = fields["description"]?.toString()?.trim().orEmpty(),
            icon = GroupIconType.fromKey(fields["icon"]?.toString()),
            inviteCode = fields["inviteCode"]?.toString()?.uppercase().orEmpty(),
            createdBy = fields["createdBy"]?.toString().orEmpty(),
            memberIds = rawMemberIds,
            memberNames = rawMemberNames,
            createdAt = (fields["createdAt"] as? Number)?.toLong() ?: 0L,
        )
    }

    fun toMap(group: PlanGroup): Map<String, Any> = mapOf(
        "name" to group.name,
        "description" to group.description,
        "icon" to group.icon.name,
        "inviteCode" to group.inviteCode,
        "createdBy" to group.createdBy,
        "memberIds" to group.memberIds,
        "memberNames" to group.memberNames,
        "createdAt" to group.createdAt,
    )
}
