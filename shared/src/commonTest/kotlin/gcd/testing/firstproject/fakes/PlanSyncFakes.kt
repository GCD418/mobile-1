package gcd.testing.firstproject.fakes

import gcd.testing.firstproject.core.auth.AuthRepository
import gcd.testing.firstproject.core.auth.UserProfile
import gcd.testing.firstproject.core.config.AppRemoteConfig
import gcd.testing.firstproject.core.config.RemoteConfigRepository
import gcd.testing.firstproject.core.locale.AppLanguage
import gcd.testing.firstproject.core.locale.LocalePreferences
import gcd.testing.firstproject.core.notifications.NotificationPreferences
import gcd.testing.firstproject.core.notifications.PlanNotificationEvent
import gcd.testing.firstproject.core.notifications.PlanNotificationService
import gcd.testing.firstproject.groups.domain.model.GroupIconType
import gcd.testing.firstproject.groups.domain.model.PlanGroup
import gcd.testing.firstproject.groups.domain.repository.GroupRepository
import gcd.testing.firstproject.plans.domain.model.DateOption
import gcd.testing.firstproject.plans.domain.model.PlanEvent
import gcd.testing.firstproject.plans.domain.model.PlanStatus
import gcd.testing.firstproject.plans.domain.model.Venue
import gcd.testing.firstproject.plans.domain.repository.PlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class FakeRemoteConfigRepository(
    initial: AppRemoteConfig = AppRemoteConfig(),
) : RemoteConfigRepository {
    private val _config = MutableStateFlow(initial)
    override val config: StateFlow<AppRemoteConfig> = _config.asStateFlow()

    fun setConfig(newConfig: AppRemoteConfig) {
        _config.value = newConfig
    }

    override suspend fun refresh(): AppRemoteConfig = _config.value
}

class FakeAuthRepository(
    initialUser: UserProfile = UserProfile(uid = "user_1", displayName = "Alex Rivera"),
) : AuthRepository {
    private val _currentUser = MutableStateFlow<UserProfile?>(initialUser)
    override val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    override suspend fun ensureSignedIn(): UserProfile =
        _currentUser.value ?: UserProfile(uid = "user_1", displayName = "Alex Rivera").also {
            _currentUser.value = it
        }

    override suspend fun updateDisplayName(name: String): UserProfile {
        val updated = ensureSignedIn().copy(displayName = name)
        _currentUser.value = updated
        return updated
    }
}

class FakeGroupRepository(
    initialGroups: List<PlanGroup> = emptyList(),
) : GroupRepository {
    private val groupsFlow = MutableStateFlow(initialGroups)
    private var nextId = 1

    override fun observeUserGroups(userId: String): Flow<List<PlanGroup>> =
        groupsFlow.map { list -> list.filter { userId in it.memberIds } }

    override fun observeGroup(groupId: String): Flow<PlanGroup?> =
        groupsFlow.map { list -> list.firstOrNull { it.id == groupId } }

    override suspend fun createGroup(
        name: String,
        description: String,
        icon: GroupIconType,
        inviteCode: String,
        creator: UserProfile,
    ): PlanGroup {
        val created = PlanGroup(
            id = "grp_${nextId++}",
            name = name,
            description = description,
            icon = icon,
            inviteCode = inviteCode,
            createdBy = creator.uid,
            memberIds = listOf(creator.uid),
            memberNames = mapOf(creator.uid to creator.displayName),
            createdAt = nextId.toLong(),
        )
        groupsFlow.value = groupsFlow.value + created
        return created
    }

    override suspend fun findByInviteCode(inviteCode: String): PlanGroup? =
        groupsFlow.value.firstOrNull { it.inviteCode.equals(inviteCode, ignoreCase = true) }

    override suspend fun addMember(groupId: String, user: UserProfile): PlanGroup {
        var updatedGroup: PlanGroup? = null
        groupsFlow.value = groupsFlow.value.map { group ->
            if (group.id != groupId) {
                group
            } else {
                val updated = group.copy(
                    memberIds = (group.memberIds + user.uid).distinct(),
                    memberNames = group.memberNames + (user.uid to user.displayName),
                )
                updatedGroup = updated
                updated
            }
        }
        return updatedGroup ?: error("Group $groupId not found")
    }
}

class FakePlanRepository(
    initialPlans: List<PlanEvent> = emptyList(),
) : PlanRepository {
    private val plansFlow = MutableStateFlow(initialPlans)
    private var nextId = 1

    override fun observePlansForGroups(groupIds: List<String>): Flow<List<PlanEvent>> =
        plansFlow.map { list -> list.filter { it.groupId in groupIds } }

    override fun observeGroupPlans(groupId: String): Flow<List<PlanEvent>> =
        plansFlow.map { list -> list.filter { it.groupId == groupId } }

    override fun observePlan(planId: String): Flow<PlanEvent?> =
        plansFlow.map { list -> list.firstOrNull { it.id == planId } }

    override suspend fun createPlan(
        groupId: String,
        groupName: String,
        title: String,
        creator: UserProfile,
        dateOptions: List<DateOption>,
        proposedVenue: Venue?,
        expiresAt: Long,
    ): PlanEvent {
        val created = PlanEvent(
            id = "plan_${nextId++}",
            groupId = groupId,
            groupName = groupName,
            title = title,
            createdByUserId = creator.uid,
            createdByName = creator.displayName,
            status = PlanStatus.VOTING,
            dateOptions = dateOptions,
            proposedVenue = proposedVenue,
            createdAt = nextId.toLong(),
            expiresAt = expiresAt,
        )
        plansFlow.value = plansFlow.value + created
        return created
    }

    override suspend fun toggleDateVote(planId: String, dateOptionId: String, user: UserProfile) {
        plansFlow.value = plansFlow.value.map { plan ->
            if (plan.id != planId) {
                plan
            } else {
                val nextOptions = plan.dateOptions.map { option ->
                    if (option.id != dateOptionId) {
                        option
                    } else {
                        val voted = user.uid in option.voterIds
                        option.copy(
                            voterIds = if (voted) option.voterIds - user.uid else option.voterIds + user.uid,
                            voterNames = if (voted) option.voterNames - user.uid else option.voterNames + (user.uid to user.displayName),
                        )
                    }
                }
                plan.copy(dateOptions = nextOptions)
            }
        }
    }

    override suspend fun confirmDateOption(planId: String, dateOptionId: String) {
        plansFlow.value = plansFlow.value.map { plan ->
            if (plan.id != planId) plan
            else plan.copy(status = PlanStatus.CONFIRMED, confirmedDateOptionId = dateOptionId)
        }
    }

    override suspend fun proposeVenue(planId: String, venue: Venue) {
        plansFlow.value = plansFlow.value.map { plan ->
            if (plan.id != planId) plan else plan.copy(proposedVenue = venue)
        }
    }
}

class FakeNotificationPreferences(initialMuted: Boolean = false) : NotificationPreferences {
    private val _muted = MutableStateFlow(initialMuted)
    override val notificationsMuted: StateFlow<Boolean> = _muted.asStateFlow()
    override fun setMuted(muted: Boolean) {
        _muted.value = muted
    }
}

class FakeLocalePreferences(initial: AppLanguage = AppLanguage.SYSTEM) : LocalePreferences {
    private val _lang = MutableStateFlow(initial)
    override val selectedLanguage: StateFlow<AppLanguage> = _lang.asStateFlow()
    override fun setLanguage(language: AppLanguage) {
        _lang.value = language
    }
}

class FakePlanNotificationService : PlanNotificationService {
    private val _events = MutableSharedFlow<PlanNotificationEvent>(extraBufferCapacity = 8)
    override val inAppNotifications: Flow<PlanNotificationEvent> = _events.asSharedFlow()
    var startedForUser: String? = null
    var startedGroupIds: Set<String> = emptySet()

    override fun start(currentUserId: String, groupIds: Set<String>) {
        startedForUser = currentUserId
        startedGroupIds = groupIds
    }

    override fun stop() {
        startedGroupIds = emptySet()
    }
}
