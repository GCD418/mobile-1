package gcd.testing.firstproject

import gcd.testing.firstproject.plans.domain.model.DateOption
import gcd.testing.firstproject.plans.domain.usecase.CalculateVoteStatsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalculateVoteStatsUseCaseTest {

    private val useCase = CalculateVoteStatsUseCase()

    @Test
    fun computesPercentagesAndMarksLeadingOption() {
        val summary = useCase(
            listOf(
                DateOption("opt_1", "Fri", "Aug 14", "7:00 PM", voterIds = listOf("u1", "u2", "u3")),
                DateOption("opt_2", "Sat", "Aug 15", "7:30 PM", voterIds = listOf("u4")),
            ),
        )

        assertEquals(4, summary.totalVotes)
        assertEquals(75, summary.optionStats["opt_1"]?.percentage)
        assertTrue(summary.optionStats["opt_1"]?.isLeading == true)
        assertEquals(25, summary.optionStats["opt_2"]?.percentage)
        assertFalse(summary.optionStats["opt_2"]?.isLeading == true)
    }

    @Test
    fun handlesZeroVotesWithoutDivisionByZero() {
        val summary = useCase(
            listOf(
                DateOption("opt_1", "Fri", "Aug 14", "7:00 PM", voterIds = emptyList()),
            ),
        )

        assertEquals(0, summary.totalVotes)
        assertEquals(0, summary.optionStats["opt_1"]?.percentage)
        assertFalse(summary.optionStats["opt_1"]?.isLeading == true)
    }
}
