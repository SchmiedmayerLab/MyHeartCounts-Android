//
// This source file is part of the My Heart Counts Android open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package edu.stanford.myheartcounts.healthproviders

import com.google.firebase.Timestamp
import edu.stanford.myheartcounts.firebase.FirebaseSchema
import edu.stanford.myheartcounts.firebase.MHCFirestore
import edu.stanford.myheartcounts.firebase.mhcFirebaseLogger
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * The backend's status documents of the signed-in participant's provider connections.
 */
interface HealthProviderConnectionsSource {

    /**
     * The connections of the account [accountId], emitted again whenever one changes. Documents of
     * providers this version of the app doesn't know are left out.
     */
    fun connections(accountId: String): Flow<List<HealthProviderConnection>>
}

/**
 * Default [HealthProviderConnectionsSource] implementation, listening to Firestore.
 */
class FirestoreHealthProviderConnectionsSource(
    private val firestore: MHCFirestore,
) : HealthProviderConnectionsSource {

    private val logger by mhcFirebaseLogger()

    override fun connections(accountId: String): Flow<List<HealthProviderConnection>> = callbackFlow {
        val registration = firestore.usersCollection()
            .document(accountId)
            .collection(FirebaseSchema.Collection.HEALTH_PROVIDER_CONNECTIONS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    logger.e(error) { "Failed to observe the health provider connections." }
                    return@addSnapshotListener
                }
                val connections = snapshot?.documents.orEmpty().mapNotNull { document ->
                    val data = document.data.orEmpty().mapValues { (_, value) ->
                        if (value is Timestamp) value.toInstant() else value
                    }
                    HealthProviderConnection.fromDocument(documentId = document.id, data = data)
                }
                trySend(connections)
            }
        awaitClose { registration.remove() }
    }
}
