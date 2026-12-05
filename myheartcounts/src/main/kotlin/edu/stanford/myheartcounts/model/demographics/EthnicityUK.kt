//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

@file:Suppress("SpacingBetweenDeclarationsWithAnnotations")

package edu.stanford.myheartcounts.model.demographics

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A participant's ethnic group, as the UK government classifies it.
 */
@Serializable
enum class EthnicityUK {
    @SerialName("notSet") NOT_SET,
    @SerialName("preferNotToSay") PREFER_NOT_TO_SAY,
    @SerialName("white") WHITE,
    @SerialName("mixedOrMultiple") MIXED_OR_MULTIPLE,
    @SerialName("asianOrAsianBritish") ASIAN_OR_ASIAN_BRITISH,
    @SerialName("blackAfricanCaribbeanOrBlackBritish") BLACK_AFRICAN_CARIBBEAN_OR_BLACK_BRITISH,
    @SerialName("other") OTHER,
}
