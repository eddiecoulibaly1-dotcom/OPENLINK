package com.openlinkrf.mobile

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var connectivityManager: ConnectivityManager
    private lateinit var statusView: TextView
    private lateinit var detailsView: TextView
    private lateinit var probeView: TextView
    private var callbackRegistered = false
    private var probeRunning = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            runOnUiThread {
                statusView.text = "Changement de réseau détecté"
                detailsView.text = "Android vérifie les capacités du nouveau réseau…"
            }
        }

        override fun onLost(network: Network) {
            runOnUiThread {
                statusView.text = "Réseau par défaut perdu"
                detailsView.text = "En attente des informations du réseau actuellement sélectionné par Android."
            }
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            val snapshot = snapshotFrom(networkCapabilities)
            runOnUiThread { render(snapshot) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        connectivityManager =
            getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        buildInterface()
        refresh()
    }

    override fun onStart() {
        super.onStart()
        if (!callbackRegistered) {
            runCatching {
                connectivityManager.registerDefaultNetworkCallback(networkCallback)
                callbackRegistered = true
            }.onFailure {
                statusView.text = "Surveillance réseau indisponible"
                detailsView.text = "Android n'a pas permis d'enregistrer le suivi de connectivité."
            }
        }
        refresh()
    }

    override fun onStop() {
        if (callbackRegistered) {
            runCatching {
                connectivityManager.unregisterNetworkCallback(networkCallback)
            }
            callbackRegistered = false
        }
        super.onStop()
    }

    private fun buildInterface() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 32, 28, 28)
            setBackgroundColor(0xFFF3F6FA.toInt())
        }

        content.addView(TextView(this).apply {
            text = "OPENLINK RF"
            textSize = 28f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFF12304A.toInt())
        })

        content.addView(TextView(this).apply {
            text = "Diagnostic de connectivité"
            textSize = 15f
            setTextColor(0xFF526579.toInt())
            setPadding(0, 4, 0, 24)
        })

        statusView = TextView(this).apply {
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFF12304A.toInt())
            setPadding(0, 12, 0, 12)
        }
        content.addView(statusView)

        detailsView = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFF263746.toInt())
            setPadding(0, 8, 0, 20)
        }
        content.addView(detailsView)

        probeView = TextView(this).apply {
            text = "Test HTTPS : non effectué"
            textSize = 14f
            setTextColor(0xFF526579.toInt())
            setPadding(0, 8, 0, 16)
        }
        content.addView(probeView)

        content.addView(Button(this).apply {
            text = "Actualiser le diagnostic"
            setOnClickListener { refresh() }
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        content.addView(Button(this).apply {
            text = "Choisir un réseau dans Android"
            setOnClickListener { openInternetPanel() }
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        content.addView(Button(this).apply {
            text = "Tester l'accès HTTPS (avec consentement)"
            setOnClickListener { confirmHttpsProbe() }
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        content.addView(TextView(this).apply {
            text = "Le test HTTPS envoie une requête légère au point de contrôle connectivitycheck.gstatic.com uniquement après confirmation. Le serveur peut recevoir l'adresse IP publique et les métadonnées de requête usuelles. Aucun contenu personnel n'est envoyé volontairement; le test ne mesure pas le débit."
            textSize = 13f
            setTextColor(0xFF526579.toInt())
            setPadding(0, 16, 0, 0)
        })

        content.addView(TextView(this).apply {
            text = "OPENLINK analyse uniquement les réseaux auxquels ton téléphone a déjà accès. L'application ne crée pas d'accès Internet et ne contourne aucune protection."
            textSize = 13f
            setTextColor(0xFF526579.toInt())
            setPadding(0, 24, 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(content) })
    }

    private fun confirmHttpsProbe() {
        AlertDialog.Builder(this)
            .setTitle("Test HTTPS")
            .setMessage(
                "Après ton accord, OPENLINK enverra une requête HTTPS GET légère vers " +
                    "connectivitycheck.gstatic.com/generate_204. Aucun contenu personnel n'est envoyé volontairement; le serveur peut recevoir ton IP publique et les métadonnées de requête usuelles. " +
                    "Le test vérifie uniquement l'accès à ce point de contrôle; il ne mesure pas le débit " +
                    "et ne contourne pas un portail captif."
            )
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Lancer le test") { _, _ -> runHttpsProbe() }
            .show()
    }

    private fun runHttpsProbe() {
        if (probeRunning) return
        probeRunning = true
        probeView.text = "Test HTTPS en cours (délai maximum 8 secondes)…"
        Thread {
            val result = HttpsConnectivityProbe.runProbe()
            runOnUiThread {
                probeRunning = false
                val code = result.httpCode?.let { " (HTTP $it)" } ?: ""
                probeView.text = "Test HTTPS : ${result.status}$code\n${result.message}"
            }
        }.apply { name = "OPENLINK-Https-Probe"; start() }
    }

    private fun openInternetPanel() {
        val internetPanel = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        runCatching {
            startActivity(internetPanel)
        }.onFailure {
            runCatching {
                startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
            }
        }
    }

    private fun refresh() {
        val network = connectivityManager.activeNetwork
        val capabilities = network?.let {
            connectivityManager.getNetworkCapabilities(it)
        }
        val snapshot = capabilities?.let(::snapshotFrom)
            ?: NetworkSnapshot.from(hasNetwork = false)
        render(snapshot)
    }

    private fun snapshotFrom(capabilities: NetworkCapabilities): NetworkSnapshot =
        NetworkSnapshot.from(
            hasNetwork = true,
            wifi = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
            cellular = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
            ethernet = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
            hasInternetCapability = capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_INTERNET
            ),
            validated = capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_VALIDATED
            ),
            notMetered = capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_NOT_METERED
            ),
            notRoaming = capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING
            ),
            vpn = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
            estimatedDownstreamKbps = capabilities.linkDownstreamBandwidthKbps,
            estimatedUpstreamKbps = capabilities.linkUpstreamBandwidthKbps
        )

    private fun render(snapshot: NetworkSnapshot) {
        val advice = NetworkAdvisor.evaluate(snapshot)
        if (snapshot.transport == NetworkTransport.NONE) {
            statusView.text = "Aucune connexion active"
            detailsView.text = buildString {
                appendLine("État : hors ligne")
                appendLine(advice.title)
                append(advice.explanation)
            }
            return
        }

        statusView.text = if (snapshot.validated) {
            "Connexion Internet validée"
        } else {
            "Internet non confirmé"
        }

        val transportLabel = when (snapshot.transport) {
            NetworkTransport.WIFI -> "Wi-Fi"
            NetworkTransport.CELLULAR -> "Réseau mobile"
            NetworkTransport.ETHERNET -> "Ethernet"
            NetworkTransport.OTHER -> "Autre"
            NetworkTransport.NONE -> "Aucun"
        }
        val roamingLabel = when (snapshot.roaming) {
            RoamingState.NOT_APPLICABLE -> "Non applicable"
            RoamingState.NOT_ROAMING -> "Non"
            RoamingState.ROAMING_OR_UNKNOWN -> "Oui ou état non confirmé"
        }

        detailsView.text = buildString {
            appendLine("Transport : $transportLabel")
            appendLine("Capacité Internet : ${yesNo(snapshot.hasInternetCapability)}")
            appendLine("Validation Android : ${yesNo(snapshot.validated)}")
            appendLine(
                "Réseau mesuré ou statut inconnu : ${yesNo(snapshot.meteredOrUnknown)}"
            )
            appendLine("Itinérance mobile : $roamingLabel")
            appendLine("VPN détecté : ${yesNo(snapshot.vpnActive)}")
            appendLine(BandwidthEstimateFormatter.summary(snapshot))
            appendLine()
            appendLine("Conseil : ${advice.title}")
            append(advice.explanation)
        }
    }

    private fun yesNo(value: Boolean): String = if (value) "Oui" else "Non"
}
