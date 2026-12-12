//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.task

import com.google.common.truth.Truth.assertThat
import edu.stanford.myheartcounts.study.StudyBundleFiles
import org.junit.Test

class QuestionnaireRequestMapperImplTest {
    private val mapper = QuestionnaireRequestMapperImpl()

    @Test
    fun `an event request is read back from its id`() {
        // given
        val request = QuestionnaireRequest.ScheduledEvent(
            taskId = "who5",
            occurrenceStartMillis = 1_767_225_600_000,
            completesEvent = true,
        )

        // when
        val read = mapper.mapRequest(id = mapper.mapId(request = request))

        // then
        assertThat(read.getOrNull()).isEqualTo(request)
    }

    @Test
    fun `a study file request is read back from its id`() {
        // given
        val request = QuestionnaireRequest.StudyFile(fileRef = StudyBundleFiles.Questionnaire.DIET)

        // when
        val read = mapper.mapRequest(id = mapper.mapId(request = request))

        // then
        assertThat(read.getOrNull()).isEqualTo(request)
    }

    @Test
    fun `an id naming no request fails`() {
        // when
        val read = mapper.mapRequest(id = "Diet")

        // then
        assertThat(read.isFailure).isTrue()
    }
}
