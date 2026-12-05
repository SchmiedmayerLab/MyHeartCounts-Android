//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.account

import edu.stanford.myheartcounts.firebase.FirebaseSchema
import edu.stanford.myheartcounts.model.demographics.BiologicalSex
import edu.stanford.myheartcounts.model.demographics.BloodType
import edu.stanford.myheartcounts.model.demographics.CHINumber
import edu.stanford.myheartcounts.model.demographics.Comorbidities
import edu.stanford.myheartcounts.model.demographics.EducationStatusUK
import edu.stanford.myheartcounts.model.demographics.EducationStatusUS
import edu.stanford.myheartcounts.model.demographics.EthnicityUK
import edu.stanford.myheartcounts.model.demographics.HouseholdIncomeUK
import edu.stanford.myheartcounts.model.demographics.HouseholdIncomeUS
import edu.stanford.myheartcounts.model.demographics.LatinoStatusOption
import edu.stanford.myheartcounts.model.demographics.MHCGenderIdentity
import edu.stanford.myheartcounts.model.demographics.NHSNumber
import edu.stanford.myheartcounts.model.demographics.RaceEthnicity
import edu.stanford.myheartcounts.model.demographics.StageOfChangeOption
import edu.stanford.myheartcounts.model.demographics.UKPostcode
import edu.stanford.myheartcounts.model.demographics.UKRegion
import edu.stanford.myheartcounts.model.demographics.USRegion
import kotlinx.serialization.builtins.serializer
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.AccountKeys
import org.grovealliance.account.InitialValue

/**
 * Demographics account keys. All are **manual** keys (see [ManualAccountKey]).
 */

// String / numeric

/**
 * First 3 digits of the user's US ZIP code.
 */
data object UsZipCodePrefixKey : ManualAccountKey<String>(
    identifier = FirebaseSchema.User.US_ZIP_CODE_PREFIX,
    serializer = String.serializer(),
    initialValue = InitialValue.string,
    valueType = String::class,
)

/**
 * The user's full UK postcode.
 */
data object UkPostcodeKey : ManualAccountKey<UKPostcode>(
    identifier = FirebaseSchema.User.UK_POSTCODE,
    serializer = UKPostcode.serializer(),
    initialValue = InitialValue.empty(UKPostcode("")),
    valueType = UKPostcode::class,
)

/**
 * The user's height in centimeters.
 */
data object HeightInCmKey : ManualAccountKey<Double>(
    identifier = FirebaseSchema.User.HEIGHT_IN_CM,
    serializer = Double.serializer(),
    initialValue = InitialValue.empty(0.0),
    valueType = Double::class,
)

/**
 * The user's weight in kilograms.
 */
data object WeightInKgKey : ManualAccountKey<Double>(
    identifier = FirebaseSchema.User.WEIGHT_IN_KG,
    serializer = Double.serializer(),
    initialValue = InitialValue.empty(0.0),
    valueType = Double::class,
)

/**
 * Whether the user consents to being contacted about future studies.
 */
data object FutureStudiesKey : ManualAccountKey<Boolean>(
    identifier = FirebaseSchema.User.FUTURE_STUDIES,
    serializer = Boolean.serializer(),
    initialValue = InitialValue.empty(false),
    valueType = Boolean::class,
)

// Enum-backed

/**
 * The user's gender identity.
 */
data object MHCGenderIdentityKey : ManualAccountKey<MHCGenderIdentity>(
    identifier = FirebaseSchema.User.MHC_GENDER_IDENTITY,
    serializer = MHCGenderIdentity.serializer(),
    initialValue = InitialValue.empty(MHCGenderIdentity.PREFER_NOT_TO_STATE),
    valueType = MHCGenderIdentity::class,
)

/**
 * The user's US state / region.
 */
data object UsRegionKey : ManualAccountKey<USRegion>(
    identifier = FirebaseSchema.User.US_REGION,
    serializer = USRegion.serializer(),
    initialValue = InitialValue.empty(USRegion.NOT_SET),
    valueType = USRegion::class,
)

/**
 * The user's US household income bracket.
 */
data object HouseholdIncomeUSKey : ManualAccountKey<HouseholdIncomeUS>(
    identifier = FirebaseSchema.User.HOUSEHOLD_INCOME_US,
    serializer = HouseholdIncomeUS.serializer(),
    initialValue = InitialValue.empty(HouseholdIncomeUS.NOT_SET),
    valueType = HouseholdIncomeUS::class,
)

/**
 * The user's UK household income bracket.
 */
data object HouseholdIncomeUKKey : ManualAccountKey<HouseholdIncomeUK>(
    identifier = FirebaseSchema.User.HOUSEHOLD_INCOME_UK,
    serializer = HouseholdIncomeUK.serializer(),
    initialValue = InitialValue.empty(HouseholdIncomeUK.NOT_SET),
    valueType = HouseholdIncomeUK::class,
)

/**
 * The user's US educational level.
 */
data object EducationUSKey : ManualAccountKey<EducationStatusUS>(
    identifier = FirebaseSchema.User.EDUCATION_US,
    serializer = EducationStatusUS.serializer(),
    initialValue = InitialValue.empty(EducationStatusUS.NOT_SET),
    valueType = EducationStatusUS::class,
)

/**
 * The user's UK educational level.
 */
data object EducationUKKey : ManualAccountKey<EducationStatusUK>(
    identifier = FirebaseSchema.User.EDUCATION_UK,
    serializer = EducationStatusUK.serializer(),
    initialValue = InitialValue.empty(EducationStatusUK.NOT_SET),
    valueType = EducationStatusUK::class,
)

/**
 * Whether the user identifies as Latino / Hispanic.
 */
data object LatinoStatusKey : ManualAccountKey<LatinoStatusOption>(
    identifier = FirebaseSchema.User.LATINO_STATUS,
    serializer = LatinoStatusOption.serializer(),
    initialValue = InitialValue.empty(LatinoStatusOption.NOT_SET),
    valueType = LatinoStatusOption::class,
)

/**
 * The user's biological sex at birth.
 */
data object BiologicalSexAtBirthKey : ManualAccountKey<BiologicalSex>(
    identifier = FirebaseSchema.User.BIOLOGICAL_SEX_AT_BIRTH,
    serializer = BiologicalSex.serializer(),
    initialValue = InitialValue.empty(BiologicalSex.PREFER_NOT_TO_STATE),
    valueType = BiologicalSex::class,
)

/**
 * The user's blood type.
 */
data object BloodTypeKey : ManualAccountKey<BloodType>(
    identifier = FirebaseSchema.User.BLOOD_TYPE,
    serializer = BloodType.serializer(),
    initialValue = InitialValue.empty(BloodType.NOT_SET),
    valueType = BloodType::class,
)

/**
 * The user's behaviour-change stage.
 */
data object StageOfChangeKey : ManualAccountKey<StageOfChangeOption>(
    identifier = FirebaseSchema.User.STAGE_OF_CHANGE,
    serializer = StageOfChangeOption.serializer(),
    initialValue = InitialValue.empty(StageOfChangeOption.NOT_SET),
    valueType = StageOfChangeOption::class,
)

/**
 * The user's UK region.
 */
data object UkRegionKey : ManualAccountKey<UKRegion>(
    identifier = FirebaseSchema.User.UK_REGION,
    serializer = UKRegion.serializer(),
    initialValue = InitialValue.empty(UKRegion.NotSet),
    valueType = UKRegion::class,
)

/**
 * The user's race / ethnicity (a set of options).
 */
data object RaceEthnicityKey : ManualAccountKey<RaceEthnicity>(
    identifier = FirebaseSchema.User.RACE_ETHNICITY,
    serializer = RaceEthnicity.serializer(),
    initialValue = InitialValue.empty(RaceEthnicity.NONE),
    valueType = RaceEthnicity::class,
)

/**
 * The user's ethnic group (UK only).
 */
data object EthnicityUKKey : ManualAccountKey<EthnicityUK>(
    identifier = FirebaseSchema.User.ETHNICITY_UK,
    serializer = EthnicityUK.serializer(),
    initialValue = InitialValue.empty(EthnicityUK.NOT_SET),
    valueType = EthnicityUK::class,
)

/**
 * The user's selected comorbidities.
 */
data object ComorbiditiesKey : ManualAccountKey<Comorbidities>(
    identifier = FirebaseSchema.User.COMORBIDITIES,
    serializer = Comorbidities.serializer(),
    initialValue = InitialValue.empty(Comorbidities(emptyMap())),
    valueType = Comorbidities::class,
)

/**
 * The user's NHS number (UK only).
 */
data object NhsNumberKey : ManualAccountKey<NHSNumber>(
    identifier = FirebaseSchema.User.NHS_NUMBER,
    serializer = NHSNumber.serializer(),
    initialValue = InitialValue.empty(NHSNumber("")),
    valueType = NHSNumber::class,
)

/**
 * The user's CHI number (Scotland only).
 */
data object ChiNumberKey : ManualAccountKey<CHINumber>(
    identifier = FirebaseSchema.User.CHI_NUMBER,
    serializer = CHINumber.serializer(),
    initialValue = InitialValue.empty(CHINumber("")),
    valueType = CHINumber::class,
)

/**
 * How the participant heard about the study.
 *
 * The value is the identifier of one of the referral options, a plain string. No screen offers the
 * options; the key exists so a value already in the shared participant document survives a round
 * trip through this app rather than being dropped.
 */
data object ReferralSourceKey : ManualAccountKey<String>(
    identifier = FirebaseSchema.User.REFERRAL_SOURCE,
    serializer = String.serializer(),
    initialValue = InitialValue.string,
    valueType = String::class,
)

// AccountKeys access

val AccountKeys.usZipCodePrefix get() = UsZipCodePrefixKey
val AccountKeys.ukPostcode get() = UkPostcodeKey
val AccountKeys.heightInCm get() = HeightInCmKey
val AccountKeys.weightInKg get() = WeightInKgKey
val AccountKeys.futureStudies get() = FutureStudiesKey
val AccountKeys.mhcGenderIdentity get() = MHCGenderIdentityKey
val AccountKeys.usRegion get() = UsRegionKey
val AccountKeys.householdIncomeUS get() = HouseholdIncomeUSKey
val AccountKeys.householdIncomeUK get() = HouseholdIncomeUKKey
val AccountKeys.educationUS get() = EducationUSKey
val AccountKeys.educationUK get() = EducationUKKey
val AccountKeys.latinoStatus get() = LatinoStatusKey
val AccountKeys.biologicalSexAtBirth get() = BiologicalSexAtBirthKey
val AccountKeys.bloodType get() = BloodTypeKey
val AccountKeys.stageOfChange get() = StageOfChangeKey
val AccountKeys.ukRegion get() = UkRegionKey
val AccountKeys.raceEthnicity get() = RaceEthnicityKey
val AccountKeys.ethnicityUK get() = EthnicityUKKey
val AccountKeys.comorbidities get() = ComorbiditiesKey
val AccountKeys.nhsNumber get() = NhsNumberKey
val AccountKeys.chiNumber get() = ChiNumberKey
val AccountKeys.referralSource get() = ReferralSourceKey

// AccountDetails access

val AccountDetails.usZipCodePrefix: String? get() = this[UsZipCodePrefixKey::class]
val AccountDetails.ukPostcode: UKPostcode? get() = this[UkPostcodeKey::class]
val AccountDetails.heightInCm: Double? get() = this[HeightInCmKey::class]
val AccountDetails.weightInKg: Double? get() = this[WeightInKgKey::class]
val AccountDetails.futureStudies: Boolean? get() = this[FutureStudiesKey::class]
val AccountDetails.mhcGenderIdentity: MHCGenderIdentity? get() = this[MHCGenderIdentityKey::class]
val AccountDetails.usRegion: USRegion? get() = this[UsRegionKey::class]
val AccountDetails.householdIncomeUS: HouseholdIncomeUS? get() = this[HouseholdIncomeUSKey::class]
val AccountDetails.householdIncomeUK: HouseholdIncomeUK? get() = this[HouseholdIncomeUKKey::class]
val AccountDetails.educationUS: EducationStatusUS? get() = this[EducationUSKey::class]
val AccountDetails.educationUK: EducationStatusUK? get() = this[EducationUKKey::class]
val AccountDetails.latinoStatus: LatinoStatusOption? get() = this[LatinoStatusKey::class]
val AccountDetails.biologicalSexAtBirth: BiologicalSex? get() = this[BiologicalSexAtBirthKey::class]
val AccountDetails.bloodType: BloodType? get() = this[BloodTypeKey::class]
val AccountDetails.stageOfChange: StageOfChangeOption? get() = this[StageOfChangeKey::class]
val AccountDetails.ukRegion: UKRegion? get() = this[UkRegionKey::class]
val AccountDetails.raceEthnicity: RaceEthnicity? get() = this[RaceEthnicityKey::class]
val AccountDetails.ethnicityUK: EthnicityUK? get() = this[EthnicityUKKey::class]
val AccountDetails.comorbidities: Comorbidities? get() = this[ComorbiditiesKey::class]
val AccountDetails.nhsNumber: NHSNumber? get() = this[NhsNumberKey::class]
val AccountDetails.chiNumber: CHINumber? get() = this[ChiNumberKey::class]
val AccountDetails.referralSource: String? get() = this[ReferralSourceKey::class]
