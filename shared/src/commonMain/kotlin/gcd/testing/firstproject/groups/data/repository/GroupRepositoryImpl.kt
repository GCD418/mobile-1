package gcd.testing.firstproject.groups.data.repository

import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.groups.data.datasource.GroupRemoteDataSource
import gcd.testing.firstproject.groups.domain.model.GroupIconType
import gcd.testing.firstproject.groups.domain.model.PlanGroup
import gcd.testing.firstproject.groups.domain.repository.GroupRepository
import kotlinx.coroutines.flow.Flow

class GroupRepositoryImpl(
    private val dataSource: GroupRemoteDataSource,
) : GroupRepository {
    override fun observeUserGroups(userId: String): Flow<List<PlanGroup>> =
        dataSource.observeUserGroups(userId)

    override fun observeGroup(groupId: String): Flow<PlanGroup?> =
        dataSource.observeGroup(groupId)

    override suspend fun createGroup(
        name: String,
        description: String,
        icon: GroupIconType,
        inviteCode: String,
        creator: UserProfile,
    ): PlanGroup = dataSource.createGroup(name, description, icon, inviteCode, creator)

    override suspend fun findByInviteCode(inviteCode: String): PlanGroup? =
        dataSource.findByInviteCode(inviteCode)

    override suspend fun addMember(groupId: String, user: UserProfile): PlanGroup =
        dataSource.addMember(groupId, user)
}
