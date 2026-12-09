package gcd.testing.firstproject

import gcd.testing.firstproject.plans.data.mapper.PlanDocumentMapper
import gcd.testing.firstproject.plans.domain.model.PlanStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PlanDocumentMapperTest {

    @Test
    fun mapsPlanWithDateOptionsAndProposedVenue() {
        val plan = PlanDocumentMapper.from(
            documentId = "plan_1",
            fields = mapOf(
                "groupId" to "grp_1",
                "groupName" to "Weekend Warriors",
                "title" to "Friday Dinner",
                "createdByUserId" to "u1",
                "createdByName" to "Alex",
                "status" to "CONFIRMED",
                "confirmedDateOptionId" to "opt_1",
                "dateOptions" to listOf(
                    mapOf(
                        "id" to "opt_1",
                        "dayLabel" to "Friday",
                        "dateLabel" to "Aug 14",
                        "timeLabel" to "7:00 PM",
                        "voterIds" to listOf("u1", "u2"),
                    ),
                ),
                "proposedVenue" to mapOf(
                    "id" to "nobu",
                    "name" to "Nobu Downtown",
                    "address" to "903 N La Cienega Blvd",
                    "category" to "Japanese",
                    "rating" to 4.8,
                    "distanceLabel" to "0.3 mi",
                ),
            ),
        )

        assertEquals(PlanStatus.CONFIRMED, plan.status)
        assertEquals("opt_1", plan.confirmedDateOptionId)
        assertEquals(1, plan.dateOptions.size)
        assertEquals(listOf("u1", "u2"), plan.dateOptions.first().voterIds)
        assertNotNull(plan.proposedVenue)
        assertEquals("Nobu Downtown", plan.proposedVenue?.name)
    }

    @Test
    fun omitsVenueWhenProposedVenueMapMissingName() {
        val plan = PlanDocumentMapper.from(
            documentId = "plan_2",
            fields = mapOf(
                "title" to "Hike",
                "proposedVenue" to mapOf("address" to "No name"),
            ),
        )

        assertEquals(PlanStatus.VOTING, plan.status)
        assertNull(plan.proposedVenue)
    }
}
