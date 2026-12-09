package gcd.testing.firstproject.groups.data.datasource

import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.groups.domain.model.GroupIconType
import gcd.testing.firstproject.groups.domain.model.PlanGroup
import kotlinx.coroutines.flow.Flow

interface GroupRemoteDataSource {
    fun observeUserGroups(userId: String): Flow<List<PlanGroup>>
    fun observeGroup(groupId: String): Flow<PlanGroup?>
    suspend fun createGroup(
        name: String,
        description: String,
        icon: GroupIconType,
        inviteCode: String,
        creator: UserProfile,
    ): PlanGroup

    suspend fun findByInviteCode(inviteCode: String): PlanGroup?
    suspend fun addMember(groupId: String, user: UserProfile): PlanGroup
}
