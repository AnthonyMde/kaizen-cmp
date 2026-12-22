package com.makapp.kaizen.core.designsystem.component

import androidx.compose.runtime.Immutable
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.avatar_1
import kaizen.composeapp.generated.resources.avatar_2
import kaizen.composeapp.generated.resources.avatar_3
import kaizen.composeapp.generated.resources.avatar_4
import kaizen.composeapp.generated.resources.avatar_5
import kaizen.composeapp.generated.resources.avatar_6
import kaizen.composeapp.generated.resources.avatar_7
import kaizen.composeapp.generated.resources.avatar_8
import kaizen.composeapp.generated.resources.avatar_9
import kaizen.composeapp.generated.resources.core_designsystem_avatar_1_description
import kaizen.composeapp.generated.resources.core_designsystem_avatar_2_description
import kaizen.composeapp.generated.resources.core_designsystem_avatar_3_description
import kaizen.composeapp.generated.resources.core_designsystem_avatar_4_description
import kaizen.composeapp.generated.resources.core_designsystem_avatar_5_description
import kaizen.composeapp.generated.resources.core_designsystem_avatar_6_description
import kaizen.composeapp.generated.resources.core_designsystem_avatar_7_description
import kaizen.composeapp.generated.resources.core_designsystem_avatar_8_description
import kaizen.composeapp.generated.resources.core_designsystem_avatar_9_description
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

@Immutable
data class Avatar(
    val image: DrawableResource,
    val description: StringResource,
)

// A user's profile stores the index of its avatar here: never reorder the list, only append to it.
val avatars: ImmutableList<Avatar> = persistentListOf(
    Avatar(Res.drawable.avatar_1, Res.string.core_designsystem_avatar_1_description),
    Avatar(Res.drawable.avatar_2, Res.string.core_designsystem_avatar_2_description),
    Avatar(Res.drawable.avatar_3, Res.string.core_designsystem_avatar_3_description),
    Avatar(Res.drawable.avatar_4, Res.string.core_designsystem_avatar_4_description),
    Avatar(Res.drawable.avatar_5, Res.string.core_designsystem_avatar_5_description),
    Avatar(Res.drawable.avatar_6, Res.string.core_designsystem_avatar_6_description),
    Avatar(Res.drawable.avatar_7, Res.string.core_designsystem_avatar_7_description),
    Avatar(Res.drawable.avatar_8, Res.string.core_designsystem_avatar_8_description),
    Avatar(Res.drawable.avatar_9, Res.string.core_designsystem_avatar_9_description),
)
