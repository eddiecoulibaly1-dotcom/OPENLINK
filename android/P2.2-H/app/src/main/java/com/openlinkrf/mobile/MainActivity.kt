package com.openlinkrf.mobile

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.work.WorkInfo
import androidx.work.WorkManager
import java.net.URI
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Minimal integration UI for the imported P2.2-H engine.
 *
 * The app observes only Android's current default network. Downloads are always
 * user-entered, explicitly confirmed, HTTPS-only, size-capped and scheduled through
 * WorkManager. It never scans or selects private networks and never changes routing.
 */
class MainActivity : Activity() {
    private lateinit var connectivityManager: ConnectivityManager
    private lateinit var statusView: TextView
    private lateinit var detailsView: TextView
    private lateinit var downloadStatusView: TextView
    private lateinit var urlInput: EditText
    private lateinit var sizeInput: EditText
    private lateinit var allowMeteredInput: CheckBox
    private lateinit var refreshWorkButton: Button

    private var callbackRegistered = false
    private var callbackState = DefaultNetworkCallbackState.INITIAL
    private var currentWorkId: UUID? = null
    private val queryExecutor = Executors.newSingleThreadExecutor()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            callbackState = callbackState.onAvailable()
            runOnUiThread { renderPendingNetworkState() }
        }

        override fun onLost(network: Network) {
            callbackState = callbackState.onLost()
            runOnUiThread { renderPendingNetworkState() }
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            callbackState = callbackState.onCapabilitiesChanged()
            runOnUiThread { renderNetwork(caps) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        connectivityManager =
            getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        currentWorkId = savedInstanceState?.getString(STATE_WORK_ID)?.let {
            runCatching { UUID.fromString(it) }.getOrNull()
        }
        buildUi()
        refreshNetworkSnapshot()
        refreshWorkButton.isEnabled = currentWorkId != null
    }

    override fun onStart() {
        super.onStart()
        if (!callbackRegistered) {
            runCatching {
                connectivityManager.registerDefaultNetworkCallback(networkCallback)
                callbackRegistered = true
            }.onFailure {
                statusView.text = "Surveillance réseau indisponible"
                detailsView.text =
                    "Android n'a pas permis d'enregistrer le suivi du réseau par défaut."
            }
        }
        // registerDefaultNetworkCallback() will deliver the current default network
        // through onAvailable() and then onCapabilitiesChanged(). Avoid a competing
        // synchronous capabilities lookup here.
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

    override fun onSaveInstanceState(outState: Bundle) {
        currentWorkId?.let { outState.putString(STATE_WORK_ID, it.toString()) }
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        queryExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 32, 28, 28)
            setBackgroundColor(0xFFF3F6FA.toInt())
        }

        root.addView(TextView(this).apply {
            text = "OPENLINK RF"
            textSize = 28f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFF12304A.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Diagnostic et optimisation de connectivité"
            textSize = 15f
            setTextColor(0xFF526579.toInt())
            setPadding(0, 4, 0, 20)
        })

        statusView = TextView(this).apply {
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFF12304A.toInt())
            setPadding(0, 8, 0, 8)
        }
        root.addView(statusView)

        detailsView = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFF263746.toInt())
            setPadding(0, 4, 0, 16)
        }
        root.addView(detailsView)

        root.addView(Button(this).apply {
            text = "Ouvrir les réglages Internet Android"
            setOnClickListener { openInternetPanel() }
        }, matchWidth())

        root.addView(sectionTitle("Téléchargement autorisé"))
        root.addView(TextView(this).apply {
            text = "Indique une URL HTTPS dont tu es autorisé à télécharger le contenu. Limite stricte : 25 Mio par fichier. Les adresses privées/locales sont refusées."
            textSize = 13f
            setTextColor(0xFF526579.toInt())
            setPadding(0, 0, 0, 10)
        })

        urlInput = EditText(this).apply {
            hint = "https://exemple.org/fichier"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine(true)
        }
        root.addView(urlInput, matchWidth())

        sizeInput = EditText(this).apply {
            hint = "Taille maximale en Mio (1 à 25)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)
            setText("5")
        }
        root.addView(sizeInput, matchWidth())

        allowMeteredInput = CheckBox(this).apply {
            text = "J'autorise les données mesurées (itinérance toujours interdite)"
            textSize = 13f
        }
        root.addView(allowMeteredInput)

        root.addView(Button(this).apply {
            text = "Confirmer et programmer le téléchargement"
            setOnClickListener { confirmAndScheduleDownload() }
        }, matchWidth())

        downloadStatusView = TextView(this).apply {
            text = "Aucun téléchargement demandé."
            textSize = 13f
            setTextColor(0xFF263746.toInt())
            setPadding(0, 8, 0, 8)
            setTextIsSelectable(true)
        }
        root.addView(downloadStatusView)

        refreshWorkButton = Button(this).apply {
            text = "Actualiser le statut du téléchargement"
            isEnabled = false
            setOnClickListener { refreshWorkStatus() }
        }
        root.addView(refreshWorkButton, matchWidth())

        root.addView(TextView(this).apply {
            text = "OPENLINK ne crée pas d'accès Internet. Les transferts respectent les contraintes Android, le budget local, le proxy système et les limites de taille. Aucun portail captif n'est contourné."
            textSize = 12f
            setTextColor(0xFF526579.toInt())
            setPadding(0, 20, 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun sectionTitle(value: String) = TextView(this).apply {
        text = value
        textSize = 18f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(0xFF12304A.toInt())
        setPadding(0, 24, 0, 8)
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun openInternetPanel() {
        try {
            startActivity(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
        } catch (_: ActivityNotFoundException) {
            runCatching { startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
        }
    }

    private fun renderPendingNetworkState() {
        if (!callbackState.awaitingCapabilities) return
        if (callbackState.hasDefaultNetwork) {
            statusView.text = "Réseau par défaut détecté"
            detailsView.text =
                "En attente des capacités fournies par Android…"
        } else {
            statusView.text = "Réseau par défaut perdu"
            detailsView.text =
                "En attente du prochain réseau sélectionné par Android."
        }
    }

    private fun refreshNetworkSnapshot() {
        val network = connectivityManager.activeNetwork
        val caps = network?.let(connectivityManager::getNetworkCapabilities)
        if (caps == null) {
            statusView.text = "Aucune connexion active détectée"
            detailsView.text =
                "État hors ligne. Active le Wi-Fi ou les données mobiles dans Android, puis actualise."
            return
        }
        renderNetwork(caps)
    }

    private fun renderNetwork(caps: NetworkCapabilities) {
        val transports = buildList {
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) add("Wi-Fi")
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) add("mobile")
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) add("Ethernet")
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)) add("Bluetooth")
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) add("VPN")
        }.ifEmpty { listOf("autre / non identifié") }

        val internet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val captive = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
        val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        val cellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        val roaming = cellular &&
            !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING)
        val down = caps.linkDownstreamBandwidthKbps.takeIf { it > 0 }
        val up = caps.linkUpstreamBandwidthKbps.takeIf { it > 0 }

        statusView.text = when {
            validated -> "Internet validé par Android"
            captive -> "Portail captif signalé par Android"
            internet -> "Réseau connecté, Internet non confirmé"
            else -> "Réseau sans capacité Internet déclarée"
        }
        detailsView.text = buildString {
            append("Transport : ${transports.joinToString(", ")}\n")
            append("Internet déclaré : ${if (internet) "oui" else "non"}\n")
            append("Internet validé : ${if (validated) "oui" else "non"}\n")
            append("Réseau mesuré / inconnu : ${if (metered) "oui" else "non"}\n")
            append("Itinérance mobile : ${if (roaming) "oui / inconnue" else "non / non applicable"}\n")
            append("Estimation Android premier saut — réception : ${down?.let(::formatKbps) ?: "indisponible"}\n")
            append("Estimation Android premier saut — envoi : ${up?.let(::formatKbps) ?: "indisponible"}\n")
            append("Ces estimations ne sont pas un test de débit Internet.")
        }
    }

    private fun formatKbps(value: Int): String =
        if (value >= 1_000) "${"%.1f".format(value / 1_000.0)} Mbit/s" else "$value kbit/s"

    private fun confirmAndScheduleDownload() {
        val rawUrl = urlInput.text.toString().trim()
        val uri = runCatching { URI(rawUrl) }.getOrNull()
        val validUrl = uri != null &&
            uri.scheme.equals("https", ignoreCase = true) &&
            !uri.host.isNullOrBlank() &&
            uri.userInfo == null &&
            (uri.port == -1 || uri.port == 443) &&
            uri.fragment == null
        if (!validUrl) {
            downloadStatusView.text = "URL refusée : indique une URL HTTPS valide, sans identifiants ni port non standard."
            return
        }

        val maxMib = sizeInput.text.toString().toLongOrNull()
        if (maxMib == null || maxMib !in 1L..25L) {
            downloadStatusView.text = "Taille invalide : choisis une limite entre 1 et 25 Mio."
            return
        }
        val maxBytes = maxMib * MIB

        AlertDialog.Builder(this)
            .setTitle("Confirmer le transfert")
            .setMessage(
                "Hôte : ${uri!!.host}\nLimite maximale : $maxMib Mio\n" +
                    "Réseau mesuré autorisé : ${if (allowMeteredInput.isChecked) "oui" else "non"}\n" +
                    "L'itinérance reste interdite. Le moteur vérifie le réseau, les adresses publiques, " +
                    "le proxy et la taille réelle. Confirme uniquement si tu as le droit de télécharger ce contenu."
            )
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Confirmer") { _, _ ->
                runCatching {
                    currentWorkId = OpenLinkDownloadScheduler.enqueue(
                        this,
                        rawUrl,
                        maxBytes,
                        allowMeteredInput.isChecked
                    )
                    downloadStatusView.text =
                        "Demande enregistrée dans WorkManager. Identifiant : $currentWorkId"
                    refreshWorkButton.isEnabled = true
                    refreshWorkStatus()
                }.onFailure {
                    downloadStatusView.text =
                        "Impossible de programmer le transfert : ${it.message ?: it.javaClass.simpleName}"
                }
            }
            .show()
    }

    private fun refreshWorkStatus() {
        val id = currentWorkId ?: return
        downloadStatusView.text = "Lecture du statut WorkManager…"
        queryExecutor.execute {
            val info = runCatching {
                WorkManager.getInstance(applicationContext)
                    .getWorkInfoById(id)
                    .get(5, TimeUnit.SECONDS)
            }.getOrNull()

            runOnUiThread {
                if (info == null) {
                    downloadStatusView.text = "Statut indisponible pour ce téléchargement."
                    return@runOnUiThread
                }
                val received = info.progress.getLong("bytes_received", 0L)
                val expected = info.progress.getLong("expected_bytes", 0L)
                val outputBytes = info.outputData.getLong("bytes_downloaded", -1L)
                val reason = info.outputData.getString("reason")
                downloadStatusView.text = buildString {
                    append("État : ${info.state}\n")
                    if (expected > 0) append("Progression : $received / $expected octets\n")
                    if (info.state == WorkInfo.State.SUCCEEDED && outputBytes >= 0) {
                        append("Octets réseau transférés : $outputBytes\n")
                    }
                    if (!reason.isNullOrBlank()) append("Motif : $reason")
                }
            }
        }
    }

    companion object {
        private const val MIB = 1024L * 1024L
        private const val STATE_WORK_ID = "openlink.current_work_id"
    }
}
