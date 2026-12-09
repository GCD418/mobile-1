package gcd.testing.firstproject.groups.domain.usecase

import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.core.config.RemoteConfigRepository
import gcd.testing.firstproject.core.domain.GroupFullException
import gcd.testing.firstproject.core.domain.GroupNotFoundException
import gcd.testing.firstproject.core.domain.InvalidInputException
import gcd.testing.firstproject.core.domain.InviteCodeGenerator
import gcd.testing.firstproject.core.domain.ValidationReason
import gcd.testing.firstproject.groups.domain.model.GroupIconType
import gcd.testing.firstproject.groups.domain.model.PlanGroup
import gcd.testing.firstproject.groups.domain.repository.GroupRepository
import kotlinx.coroutines.flow.Flow

class ObserveUserGroupsUseCase(
    private val repository: GroupRepository,
) {
    operator fun invoke(userId: String): Flow<List<PlanGroup>> = repository.observeUserGroups(userId)
}

class ObserveGroupDetailUseCase(
    private val repository: GroupRepository,
) {
    operator fun invoke(groupId: String): Flow<PlanGroup?> = repository.observeGroup(groupId)
}

class CreateGroupUseCase(
    private val repository: GroupRepository,
    private val remoteConfigRepository: RemoteConfigRepository,
) {
    suspend operator fun invoke(
        rawName: String,
        rawDescription: String,
        icon: GroupIconType,
        creator: UserProfile,
    ): PlanGroup {
        val name = rawName.trim()
        if (name.isEmpty()) {
            throw InvalidInputException(ValidationReason.EMPTY_GROUP_NAME)
        }
        val codeLength = remoteConfigRepository.config.value.inviteCodeLength
        var inviteCode = InviteCodeGenerator.generate(codeLength)
        repeat(5) {
            if (repository.findByInviteCode(inviteCode) == null) {
                return repository.createGroup(
                    name = name,
                    description = rawDescription.trim(),
                    icon = icon,
                    inviteCode = inviteCode,
                    creator = creator,
                )
            }
            inviteCode = InviteCodeGenerator.generate(codeLength)
        }
        return repository.createGroup(
            name = name,
            description = rawDescription.trim(),
            icon = icon,
            inviteCode = inviteCode,
            creator = creator,
        )
    }
}

sealed interface JoinGroupOutcome {
    data class Joined(val group: PlanGroup) : JoinGroupOutcome
    data class AlreadyMember(val group: PlanGroup) : JoinGroupOutcome
}

class JoinGroupByCodeUseCase(
    private val repository: GroupRepository,
    private val remoteConfigRepository: RemoteConfigRepository,
) {
    suspend operator fun invoke(
        rawCode: String,
        user: UserProfile,
    ): JoinGroupOutcome {
        val config = remoteConfigRepository.config.value
        val code = InviteCodeGenerator.normalize(rawCode, config.inviteCodeLength + 1)
        if (!InviteCodeGenerator.isValid(code, config.inviteCodeLength)) {
            throw InvalidInputException(ValidationReason.INVALID_INVITE_CODE)
        }

        val group = repository.findByInviteCode(code)
            ?: throw GroupNotFoundException(code)

        if (user.uid in group.memberIds) {
            return JoinGroupOutcome.AlreadyMember(group)
        }

        if (group.memberIds.size >= config.maxGroupMembers) {
            throw GroupFullException(config.maxGroupMembers)
        }

        val updated = repository.addMember(group.id, user)
        return JoinGroupOutcome.Joined(updated)
    }
}
