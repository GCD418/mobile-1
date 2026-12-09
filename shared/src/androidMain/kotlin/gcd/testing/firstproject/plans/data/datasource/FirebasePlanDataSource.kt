package gcd.testing.firstproject.plans.data.datasource

import com.google.firebase.firestore.FirebaseFirestore
import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.core.util.awaitResult
import gcd.testing.firstproject.plans.data.mapper.PlanDocumentMapper
import gcd.testing.firstproject.plans.domain.model.DateOption
import gcd.testing.firstproject.plans.domain.model.PlanEvent
import gcd.testing.firstproject.plans.domain.model.PlanStatus
import gcd.testing.firstproject.plans.domain.model.Venue
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

class FirebasePlanDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : PlanRemoteDataSource {

    private val plansCollection = firestore.collection(PLANS_COLLECTION)

    override fun observePlansForGroups(groupIds: List<String>): Flow<List<PlanEvent>> {
        val uniqueIds = groupIds.distinct().filter { it.isNotBlank() }
        if (uniqueIds.isEmpty()) return flowOf(emptyList())

        val chunkFlows = uniqueIds.chunked(MAX_WHERE_IN_SIZE).map { chunk ->
            callbackFlow {
                val registration = plansCollection
                    .whereIn("groupId", chunk)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            close(error)
                            return@addSnapshotListener
                        }
                        val plans = snapshot?.documents
                            ?.map { doc -> PlanDocumentMapper.from(doc.id, doc.data.orEmpty()) }
                            .orEmpty()
                        trySend(plans)
                    }
                awaitClose { registration.remove() }
            }
        }

        return combine(chunkFlows) { arrays ->
            arrays.flatMap { it.toList() }.sortedByDescending { it.createdAt }
        }
    }

    override fun observeGroupPlans(groupId: String): Flow<List<PlanEvent>> = callbackFlow {
        val registration = plansCollection
            .whereEqualTo("groupId", groupId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val plans = snapshot?.documents
                    ?.map { doc -> PlanDocumentMapper.from(doc.id, doc.data.orEmpty()) }
                    ?.sortedByDescending { it.createdAt }
                    .orEmpty()
                trySend(plans)
            }
        awaitClose { registration.remove() }
    }

    override fun observePlan(planId: String): Flow<PlanEvent?> = callbackFlow {
        val registration = plansCollection.document(planId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val plan = snapshot?.takeIf { it.exists() }
                    ?.let { doc -> PlanDocumentMapper.from(doc.id, doc.data.orEmpty()) }
                trySend(plan)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun createPlan(
        groupId: String,
        groupName: String,
        title: String,
        creator: UserProfile,
        dateOptions: List<DateOption>,
        proposedVenue: Venue?,
        expiresAt: Long,
    ): PlanEvent {
        val docRef = plansCollection.document()
        val now = System.currentTimeMillis()
        val plan = PlanEvent(
            id = docRef.id,
            groupId = groupId,
            groupName = groupName,
            title = title,
            createdByUserId = creator.uid,
            createdByName = creator.displayName,
            status = PlanStatus.VOTING,
            dateOptions = dateOptions,
            confirmedDateOptionId = null,
            proposedVenue = proposedVenue,
            createdAt = now,
            expiresAt = if (expiresAt > now) expiresAt else now + expiresAt,
        )

        val payload = hashMapOf<String, Any>(
            "groupId" to plan.groupId,
            "groupName" to plan.groupName,
            "title" to plan.title,
            "createdByUserId" to plan.createdByUserId,
            "createdByName" to plan.createdByName,
            "status" to plan.status.name,
            "dateOptions" to plan.dateOptions.map(PlanDocumentMapper::dateOptionToMap),
            "createdAt" to plan.createdAt,
            "expiresAt" to plan.expiresAt,
        )
        if (proposedVenue != null) {
            payload["proposedVenue"] = PlanDocumentMapper.venueToMap(proposedVenue)
        }

        docRef.set(payload).awaitResult()
        return plan
    }

    override suspend fun toggleDateVote(planId: String, dateOptionId: String, user: UserProfile) {
        firestore.runTransaction { transaction ->
            val ref = plansCollection.document(planId)
            val snapshot = transaction.get(ref)
            check(snapshot.exists()) { "Plan $planId does not exist" }
            val current = PlanDocumentMapper.from(snapshot.id, snapshot.data.orEmpty())
            val updatedOptions = current.dateOptions.map { option ->
                if (option.id != dateOptionId) {
                    option
                } else {
                    val alreadyVoted = user.uid in option.voterIds
                    val nextIds = if (alreadyVoted) {
                        option.voterIds - user.uid
                    } else {
                        option.voterIds + user.uid
                    }
                    val nextNames = if (alreadyVoted) {
                        option.voterNames - user.uid
                    } else {
                        option.voterNames + (user.uid to user.displayName)
                    }
                    option.copy(voterIds = nextIds, voterNames = nextNames)
                }
            }
            transaction.update(
                ref,
                "dateOptions",
                updatedOptions.map(PlanDocumentMapper::dateOptionToMap),
            )
        }.awaitResult()
    }

    override suspend fun confirmDateOption(planId: String, dateOptionId: String) {
        plansCollection.document(planId)
            .update(
                mapOf(
                    "status" to PlanStatus.CONFIRMED.name,
                    "confirmedDateOptionId" to dateOptionId,
                ),
            )
            .awaitResult()
    }

    override suspend fun proposeVenue(planId: String, venue: Venue) {
        plansCollection.document(planId)
            .update("proposedVenue", PlanDocumentMapper.venueToMap(venue))
            .awaitResult()
    }

    private companion object {
        const val PLANS_COLLECTION = "plans"
        const val MAX_WHERE_IN_SIZE = 30
    }
}
