//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import kotlinx.serialization.json.Json

/**
 * Maps [QuestionnaireRequest]s to the ids questionnaire screens are opened with, and back.
 */
interface QuestionnaireRequestMapper {

    /**
     * The id naming [request].
     */
    fun mapId(request: QuestionnaireRequest): String

    /**
     * The request [id] names; a failure when it names none.
     */
    fun mapRequest(id: String): Result<QuestionnaireRequest>
}

/**
 * Default [QuestionnaireRequestMapper] implementation.
 */
class QuestionnaireRequestMapperImpl : QuestionnaireRequestMapper {

    override fun mapId(request: QuestionnaireRequest): String =
        Json.encodeToString(QuestionnaireRequest.serializer(), request)

    override fun mapRequest(id: String): Result<QuestionnaireRequest> = runCatching {
        Json.decodeFromString(QuestionnaireRequest.serializer(), id)
    }
}
