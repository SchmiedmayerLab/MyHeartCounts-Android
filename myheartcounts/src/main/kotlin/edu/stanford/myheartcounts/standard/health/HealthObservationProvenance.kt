//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.standard.health

import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.Integer
import dev.ohs.fhir.model.r4.Observation
import edu.stanford.myheartcounts.standard.MHCAppRevision
import java.util.TimeZone
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * The provenance every uploaded observation carries.
 *
 * These say who produced a sample and under what version of the study, which is what lets the
 * dataset be re-analyzed after the study or the app changes. The URLs are part of the shared
 * dataset's contract and must not change.
 *
 * @param appRevision The app build that uploads the sample.
 * @param studyId The identifier of the study the participant is enrolled in, when they are.
 * @param studyRevision The revision of that study.
 * @param platform Which platform produced the sample, so Health Connect and HealthKit data can be
 * told apart after the fact — they share collections by design, and nothing else in the resource
 * distinguishes them.
 */
data class HealthObservationProvenance(
    val appRevision: MHCAppRevision,
    val studyId: String?,
    val studyRevision: Int?,
    val platform: String = ANDROID_PLATFORM,
) {

    /**
     * [observation] stamped with this provenance, replacing any extension it already carries under
     * the same URL.
     */
    fun applyTo(observation: Observation): Observation {
        val stamped = listOfNotNull(
            string(url = SAMPLE_UPLOAD_TIME_ZONE_URL, value = TimeZone.getDefault().id),
            appRevision.toExtension(),
            string(url = PLATFORM_URL, value = platform),
            enrollment(),
        )
        val replaced = setOf(SAMPLE_UPLOAD_TIME_ZONE_URL, MHCAppRevision.URL, PLATFORM_URL, STUDY_ENROLLMENT_URL)
        return observation.copy(extension = observation.extension.filterNot { it.url in replaced } + stamped)
    }

    private fun enrollment(): Extension? {
        if (studyId == null || studyRevision == null) return null
        return Extension(
            url = STUDY_ENROLLMENT_URL,
            extension = listOf(
                string(url = "$STUDY_ENROLLMENT_URL/study-id", value = studyId),
                Extension(
                    url = "$STUDY_ENROLLMENT_URL/study-revision",
                    `value` = Extension.Value.Integer(Integer(value = studyRevision)),
                ),
            ),
        )
    }

    private fun string(url: String, value: String): Extension = Extension(
        url = url,
        `value` = Extension.Value.String(FhirString(value = value)),
    )

    companion object {
        /**
         * The value of the platform extension for this app.
         */
        const val ANDROID_PLATFORM = "android-health-connect"

        /**
         * The participant's time zone at upload time.
         */
        const val SAMPLE_UPLOAD_TIME_ZONE_URL = "https://bdh.stanford.edu/fhir/defs/sampleUploadTimeZone"

        /**
         * The study and revision the participant was enrolled in, as the `study-id` and
         * `study-revision` sub-extensions.
         */
        const val STUDY_ENROLLMENT_URL = "https://myheartcounts.stanford.edu/fhir/StructureDefinition/study-enrollment"

        /**
         * Which platform produced the sample. Health Connect records carry no source metadata that
         * would tell the platforms apart otherwise.
         */
        const val PLATFORM_URL = "https://myheartcounts.stanford.edu/fhir/StructureDefinition/source-platform"
    }
}
