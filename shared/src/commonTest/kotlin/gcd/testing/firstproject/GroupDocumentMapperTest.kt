package gcd.testing.firstproject

import gcd.testing.firstproject.groups.data.mapper.GroupDocumentMapper
import gcd.testing.firstproject.groups.domain.model.GroupIconType
import kotlin.test.Test
import kotlin.test.assertEquals

class GroupDocumentMapperTest {

    @Test
    fun mapsCompleteFirestoreDocumentToPlanGroup() {
        val group = GroupDocumentMapper.from(
            documentId = "grp_42",
            fields = mapOf(
                "name" to "Foodies Unite",
                "description" to "Dinner spots",
                "icon" to "FOOD",
                "inviteCode" to "crew24",
                "createdBy" to "u1",
                "memberIds" to listOf("u1", "u2"),
                "memberNames" to mapOf("u1" to "Alex", "u2" to "Sam"),
                "createdAt" to 1700000000L,
            ),
        )

        assertEquals("grp_42", group.id)
        assertEquals("Foodies Unite", group.name)
        assertEquals(GroupIconType.FOOD, group.icon)
        assertEquals("CREW24", group.inviteCode)
        assertEquals(listOf("u1", "u2"), group.memberIds)
        assertEquals("Sam", group.memberNames["u2"])
    }

    @Test
    fun defaultsInvalidOrMissingFieldsGracefully() {
        val group = GroupDocumentMapper.from(
            documentId = "grp_fallback",
            fields = mapOf("icon" to "UNKNOWN_ICON"),
        )

        assertEquals("Untitled Group", group.name)
        assertEquals(GroupIconType.CREW, group.icon)
        assertEquals(emptyList(), group.memberIds)
    }
}
