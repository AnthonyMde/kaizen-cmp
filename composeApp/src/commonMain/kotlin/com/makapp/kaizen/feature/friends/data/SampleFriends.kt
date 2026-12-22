package com.makapp.kaizen.feature.friends.data

import com.makapp.kaizen.core.fakebackend.SampleAccounts
import com.makapp.kaizen.feature.auth.domain.Profile

private val anna = SampleAccounts.main.id
private val leo = SampleAccounts.friends[0].id
private val ines = SampleAccounts.friends[1].id
private val tom = SampleAccounts.friends[2].id
private val hugo = SampleAccounts.strangers[0].id
private val maya = SampleAccounts.strangers[1].id

// They only fill Léo's lists beyond one screen: unlike `SampleAccounts`, nobody can sign in as them.
private val extraProfiles = listOf(
    getExtraProfile("adam.k", "Adam", avatarIndex = 0),
    getExtraProfile("bea_trice", "Béatrice", avatarIndex = 1),
    getExtraProfile("chloe.m", "Chloé Moreau", avatarIndex = 2),
    getExtraProfile("diego", displayName = null, avatarIndex = 3),
    getExtraProfile("emma_l", "Emma Leroy", avatarIndex = 4),
    getExtraProfile("farid.b", "Farid", avatarIndex = 5),
    getExtraProfile("gab", "Gabriel-Alexandre de la Tour", avatarIndex = 6),
    getExtraProfile("jules_et_les_kaizen_du_matin_1", displayName = null, avatarIndex = 7),
    getExtraProfile("karim", "Karim", avatarIndex = 8),
    getExtraProfile("lucia.g", "Lucía Gómez", avatarIndex = 1),
    getExtraProfile("manon", "Manon", avatarIndex = 2),
    getExtraProfile("nils", displayName = null, avatarIndex = 3),
    getExtraProfile("olivia.r", "Olivia Roux", avatarIndex = 4),
    getExtraProfile("paul_h", "Paul", avatarIndex = 5),
    getExtraProfile("rose", "Rose", avatarIndex = 6),
    getExtraProfile("yanis", "Yanis", avatarIndex = 7),
)

/**
 * Anna has every kind of relation. Hugo's request to her also shows a crossing invitation: with the
 * debug menu's empty lists, she can still search him and invite him. Léo has long lists, Tom a
 * friend but no favorite, Noah nobody.
 */
internal fun getSampleFriendsState(): InMemoryFriendsState {
    val sampleAccounts = SampleAccounts.friends + SampleAccounts.strangers + SampleAccounts.main
    val profiles = extraProfiles + sampleAccounts.map {
        Profile(it.id, it.username, it.displayName, it.avatarIndex)
    }
    val initialState = InMemoryFriendsState(
        profiles = profiles.associateBy { it.id },
        friends = emptyList(),
        requests = emptyList(),
    )
    val leoFriends = extraProfiles.take(11)
    val leoRequests = extraProfiles.drop(11)

    return SampleAccounts.friends
        .fold(initialState) { state, friend -> state.withFriendship(anna, friend.id) }
        .withFavorite(tom, friendId = anna, isFavorite = false)
        .withRequest(senderId = hugo, receiverId = anna)
        .withRequest(senderId = anna, receiverId = maya)
        .withFriendship(leo, ines)
        .let { leoFriends.fold(it) { state, friend -> state.withFriendship(leo, friend.id) } }
        .let {
            leoFriends.drop(3).fold(it) { state, friend ->
                state.withFavorite(leo, friend.id, isFavorite = false)
            }
        }
        .let {
            leoRequests.fold(it) { state, sender ->
                state.withRequest(senderId = sender.id, receiverId = leo)
            }
        }
        .withRequest(senderId = leo, receiverId = hugo)
}

private fun getExtraProfile(username: String, displayName: String?, avatarIndex: Int) =
    Profile("account-extra-$username", username, displayName, avatarIndex)
