package gcd.testing.firstproject.groups.data.datasource

import com.google.firebase.firestore.FirebaseFirestore
import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.core.util.awaitResult
import gcd.testing.firstproject.groups.data.mapper.GroupDocumentMapper
import gcd.testing.firstproject.groups.domain.model.GroupIconType
import gcd.testing.firstproject.groups.domain.model.PlanGroup
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class FirebaseGroupDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : GroupRemoteDataSource {

    private val groupsCollection = firestore.collection(GROUPS_COLLECTION)

    override fun observeUserGroups(userId: String): Flow<List<PlanGroup>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val registration = groupsCollection
            .whereArrayContains("memberIds", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val groups = snapshot?.documents
                    ?.map { doc -> GroupDocumentMapper.from(doc.id, doc.data.orEmpty()) }
                    ?.sortedByDescending { it.createdAt }
                    .orEmpty()
                trySend(groups)
            }
        awaitClose { registration.remove() }
    }

    override fun observeGroup(groupId: String): Flow<PlanGroup?> = callbackFlow {
        val registration = groupsCollection.document(groupId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val group = snapshot?.takeIf { it.exists() }
                    ?.let { doc -> GroupDocumentMapper.from(doc.id, doc.data.orEmpty()) }
                trySend(group)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun createGroup(
        name: String,
        description: String,
        icon: GroupIconType,
        inviteCode: String,
        creator: UserProfile,
    ): PlanGroup {
        val docRef = groupsCollection.document()
        val now = System.currentTimeMillis()
        val group = PlanGroup(
            id = docRef.id,
            name = name,
            description = description,
            icon = icon,
            inviteCode = inviteCode,
            createdBy = creator.uid,
            memberIds = listOf(creator.uid),
            memberNames = mapOf(creator.uid to creator.displayName),
            createdAt = now,
        )
        docRef.set(GroupDocumentMapper.toMap(group)).awaitResult()
        return group
    }

    override suspend fun findByInviteCode(inviteCode: String): PlanGroup? {
        val query = groupsCollection
            .whereEqualTo("inviteCode", inviteCode.uppercase())
            .limit(1)
            .get()
            .awaitResult()
        val doc = query.documents.firstOrNull() ?: return null
        return GroupDocumentMapper.from(doc.id, doc.data.orEmpty())
    }

    override suspend fun addMember(groupId: String, user: UserProfile): PlanGroup {
        return firestore.runTransaction { transaction ->
            val ref = groupsCollection.document(groupId)
            val snapshot = transaction.get(ref)
            check(snapshot.exists()) { "Group $groupId does not exist" }
            val current = GroupDocumentMapper.from(snapshot.id, snapshot.data.orEmpty())
            val nextMemberIds = (current.memberIds + user.uid).distinct()
            val nextMemberNames = current.memberNames + (user.uid to user.displayName)
            transaction.update(
                ref,
                mapOf(
                    "memberIds" to nextMemberIds,
                    "memberNames" to nextMemberNames,
                ),
            )
            current.copy(memberIds = nextMemberIds, memberNames = nextMemberNames)
        }.awaitResult()
    }

    private companion object {
        const val GROUPS_COLLECTION = "groups"
    }
}
