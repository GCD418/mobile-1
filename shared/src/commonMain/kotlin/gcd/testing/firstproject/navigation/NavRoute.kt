package gcd.testing.firstproject.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed class NavRoute {
    @Serializable
    data object Dashboard : NavRoute()

    @Serializable
    data object CreateGroup : NavRoute()

    @Serializable
    data object JoinGroup : NavRoute()

    @Serializable
    data class GroupDetail(val groupId: String, val justCreated: Boolean = false, val justJoined: Boolean = false) : NavRoute()

    @Serializable
    data class PlanDetail(val planId: String) : NavRoute()

    @Serializable
    data class LocationPicker(val planId: String? = null) : NavRoute()
}
