package com.makapp.kaizen.core.fakebackend

data class SampleAccount(
    val id: String,
    val username: String,
    val displayName: String?,
    val avatarIndex: Int,
)

/** The accounts every `InMemoryXRepository` refers to, so that their data agree with each other. */
object SampleAccounts {
    val main = SampleAccount("account-anna", "anna", "Anna Martin", avatarIndex = 0)

    /** Friends of [main]. */
    val friends = listOf(
        SampleAccount("account-leo", "leo.run", "Léo", avatarIndex = 5),
        SampleAccount("account-ines", "ines_b", "Inès Bernard", avatarIndex = 3),
        SampleAccount("account-tom", "tom", displayName = null, avatarIndex = 7),
        SampleAccount("account-sofia", "sofia.reads", "Sofía García", avatarIndex = 6),
    )

    /** Unknown to [main]: found by a search, or behind a pending friend request. */
    val strangers = listOf(
        SampleAccount("account-hugo", "hugo_dev", "Hugo", avatarIndex = 4),
        SampleAccount("account-maya", "maya", displayName = null, avatarIndex = 1),
        SampleAccount("account-noah", "noah.climbs", "Noah Petit", avatarIndex = 8),
    )

    /** Signed up, but its profile is not created yet. */
    const val ID_WITHOUT_PROFILE = "account-new"
}
