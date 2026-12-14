//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.onboarding.participantinformation

/**
 * A [ParticipantInformationSource] answering with the result set through
 * [setParticipantInformation], failing until then as for a study without a sheet.
 */
class FakeParticipantInformationSource : ParticipantInformationSource {
    private var result: Result<ParticipantInformation> =
        Result.failure(IllegalStateException("No participant information sheet"))

    /**
     * Sets what [participantInformation] returns.
     */
    fun setParticipantInformation(result: Result<ParticipantInformation>) {
        this.result = result
    }

    override suspend fun participantInformation(): Result<ParticipantInformation> = result
}
