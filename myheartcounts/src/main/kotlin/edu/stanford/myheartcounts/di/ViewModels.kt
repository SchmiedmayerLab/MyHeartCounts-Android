//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.di

import edu.stanford.myheartcounts.MainActivityViewModel
import edu.stanford.myheartcounts.account.overview.MHCAccountOverviewViewModel
import edu.stanford.myheartcounts.account.verifyemail.VerifyEmailViewModel
import edu.stanford.myheartcounts.comorbidities.ComorbiditiesViewModel
import edu.stanford.myheartcounts.consentforms.SignedConsentFormsViewModel
import edu.stanford.myheartcounts.dashboard.HeartHealthViewModel
import edu.stanford.myheartcounts.dashboard.detail.HeartScoreDetailViewModel
import edu.stanford.myheartcounts.dashboard.entry.HeartScoreEntryViewModel
import edu.stanford.myheartcounts.dashboard.pastdata.PastTimedWalkTestResultsViewModel
import edu.stanford.myheartcounts.dashboard.score.HeartHealthScoreViewModel
import edu.stanford.myheartcounts.demographics.DemographicsViewModel
import edu.stanford.myheartcounts.home.HomeViewModel
import edu.stanford.myheartcounts.missed.MissedTasksViewModel
import edu.stanford.myheartcounts.onboarding.OnboardingViewModel
import edu.stanford.myheartcounts.privacy.PrivacyPolicyViewModel
import edu.stanford.myheartcounts.promptedactions.PromptedActionsViewModel
import edu.stanford.myheartcounts.stats.ParticipationStatsViewModel
import edu.stanford.myheartcounts.study.StudyViewModel
import edu.stanford.myheartcounts.task.PerformTaskViewModel
import edu.stanford.myheartcounts.timedtest.TimedTestViewModel
import edu.stanford.myheartcounts.upcoming.UpcomingTasksViewModel
import edu.stanford.myheartcounts.withdrawal.WithdrawalFormViewModel
import edu.stanford.myheartcounts.workoutpreference.WorkoutPreferenceViewModel
import org.grovealliance.core.ConfigurationBuilder
import org.grovealliance.core.GroveDsl
import org.grovealliance.core.coroutines.Concurrency
import org.grovealliance.core.viewmodel.viewModel

/**
 * Registers the app's ViewModels in the Grove dependency graph.
 */
@GroveDsl
fun ConfigurationBuilder.appViewModels() {
    viewModel {
        MainActivityViewModel(
            navigator = dependency(),
            account = dependency(),
            onboardingCompletion = dependency(),
            firebaseRegionInitializer = dependency(),
        )
    }
    viewModel {
        OnboardingViewModel(
            navigator = dependency(),
            onboardingStepProvider = dependency(),
            onboardingStepLayoutMapper = dependency(),
            notificationPermissionHandler = dependency(),
            studyEnroller = dependency(),
            firebaseRegionInitializer = dependency(),
            cloudFunctions = dependency(),
            accountService = dependency(),
            consentHandler = dependency(),
            onboardingCompletion = dependency(),
            healthAccess = dependency(),
            onboardingProgressTracker = dependency(),
            featureFlags = dependency(),
            demographicsEditor = dependency(),
            variantProvider = dependency(),
            participantInformationSource = dependency(),
            studyBundleProvider = dependency(),
        )
    }
    viewModel {
        MHCAccountOverviewViewModel(
            navigator = dependency(),
            studyWithdrawal = dependency(),
            withdrawalFormSource = dependency(),
            postTrialNudges = dependency(),
            feedback = dependency(),
            kittenMode = dependency(),
            enrolledStudySource = dependency(),
            promptedActionsSource = dependency(),
            fileUpload = dependency(),
            mapper = dependency(),
        )
    }
    accountOverviewViewModels()
    participantDataViewModels()
    studyViewModels()
    dashboardViewModels()
}

/**
 * Registers the view models of the pages the account overview opens.
 */
private fun ConfigurationBuilder.accountOverviewViewModels() {
    viewModel {
        PrivacyPolicyViewModel(
            source = dependency(),
            navigator = dependency(),
        )
    }
    viewModel {
        WithdrawalFormViewModel(
            source = dependency(),
            consentHandler = dependency(),
            studyWithdrawal = dependency(),
            navigator = dependency(),
        )
    }
}

/**
 * Registers the ViewModels editing what the participant tells about themselves: their demographics,
 * comorbidities and workout preference.
 */
private fun ConfigurationBuilder.participantDataViewModels() {
    viewModel {
        WorkoutPreferenceViewModel(
            savedStateHandle = savedStateHandle(),
            editor = dependency(),
            mapper = dependency(),
        )
    }
    viewModel {
        DemographicsViewModel(
            savedStateHandle = savedStateHandle(),
            layoutMapper = dependency(),
            pickerMapper = dependency(),
            choiceSheetMapper = dependency(),
            measurementMapper = dependency(),
            editor = dependency(),
            autofill = dependency(),
            navigator = dependency(),
        )
    }
    viewModel {
        PromptedActionsViewModel(
            savedStateHandle = savedStateHandle(),
            source = dependency(),
            rejections = dependency(),
            navigator = dependency(),
            mapper = dependency(),
        )
    }
    viewModel {
        VerifyEmailViewModel(
            account = dependency(),
            accountService = dependency(),
            navigator = dependency(),
            externalApps = dependency(),
            mapper = dependency(),
        )
    }
    viewModel {
        SignedConsentFormsViewModel(
            source = dependency(),
            renderer = dependency(),
            navigator = dependency(),
            mapper = dependency(),
        )
    }
    viewModel {
        ComorbiditiesViewModel(
            mapper = dependency(),
            rules = dependency(),
            storage = dependency(),
            navigator = dependency(),
        )
    }
}

/**
 * Registers the ViewModels of the study phase: its tabs and the task screen.
 */
private fun ConfigurationBuilder.studyViewModels() {
    viewModel {
        StudyViewModel(
            tabSelection = dependency(),
            timedTests = dependency(),
            navigator = dependency(),
        )
    }
    viewModel {
        TimedTestViewModel(
            savedStateHandle = savedStateHandle(),
            controller = dependency(),
            navigator = dependency(),
            mapper = dependency(),
        )
    }
    viewModel {
        HomeViewModel(
            studyAppBarProvider = dependency(),
            navigator = dependency(),
            tasksSource = dependency(),
            mapper = dependency(),
            suggestionsSource = dependency(),
            eventPerformer = dependency(),
        )
    }
    viewModel {
        MissedTasksViewModel(
            navigator = dependency(),
            missedEventsSource = dependency(),
            mapper = dependency(),
            timeProvider = dependency(),
            eventPerformer = dependency(),
        )
    }
    viewModel {
        PerformTaskViewModel(
            taskPerformer = dependency(),
            navigator = dependency(),
            responseUploader = dependency(),
            measurementWriter = dependency(),
            uploadScope = dependency<Concurrency>().ioCoroutineScope(),
        )
    }
    viewModel {
        UpcomingTasksViewModel(
            studyAppBarProvider = dependency(),
            tileMapper = dependency(),
            tasksSource = dependency(),
            mapper = dependency(),
            eventPerformer = dependency(),
        )
    }
}

/**
 * Registers the ViewModels of the Heart Health tab and the screens it opens: a score's details and the
 * participation statistics with their achievements.
 */
private fun ConfigurationBuilder.dashboardViewModels() {
    viewModel {
        HeartHealthViewModel(
            studyAppBarProvider = dependency(),
            navigator = dependency(),
            scoreSource = dependency(),
            explainerSource = dependency(),
            mapper = dependency(),
        )
    }
    viewModel {
        HeartHealthScoreViewModel(
            navigator = dependency(),
            scoreSource = dependency(),
            dataEntry = dependency(),
            mapper = dependency(),
        )
    }
    viewModel {
        HeartScoreDetailViewModel(
            savedStateHandle = savedStateHandle(),
            navigator = dependency(),
            scoreSource = dependency(),
            chartSource = dependency(),
            explainerSource = dependency(),
            mapper = dependency(),
            chartMapper = dependency(),
            debugSource = dependency(),
            dataEntry = dependency(),
            ioDispatcher = dependency<Concurrency>().ioDispatcher(),
        )
    }
    viewModel {
        HeartScoreEntryViewModel(
            savedStateHandle = savedStateHandle(),
            navigator = dependency(),
            writer = dependency(),
            healthAccess = dependency(),
            unitsProvider = dependency(),
            timeProvider = dependency(),
            mapper = dependency(),
        )
    }
    viewModel {
        PastTimedWalkTestResultsViewModel(
            source = dependency(),
            eventPerformer = dependency(),
            navigator = dependency(),
            featureFlags = dependency(),
            mapper = dependency(),
        )
    }
    viewModel {
        ParticipationStatsViewModel(
            navigator = dependency(),
            mapper = dependency(),
        )
    }
}
