package com.openlinkrf.mobile

import android.app.Activity
import android.app.AlertDialog
import android.Manifest
import android.app.NotificationManager
import android.app.job.JobScheduler
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Build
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
import java.text.DateFormat
import java.util.Date
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Minimal integration UI for the imported P2.2-H engine.
 *
 * The app observes only Android's current default network. Downloads are always
 * user-entered, explicitly confirmed, HTTPS-only, size-capped and scheduled through
 * WorkManager for short transfers and Android 14+ UIDT for eligible long, user-visible
 * transfers. It never scans or selects private networks and never changes routing.
 */
class MainActivity : Activity() {
    private lateinit var connectivityManager: ConnectivityManager
    private lateinit var statusView: TextView
    private lateinit var detailsView: TextView
    private lateinit var downloadStatusView: TextView
    private lateinit var processExitView: TextView
    private lateinit var urlInput: EditText
    private lateinit var sizeInput: EditText
    private lateinit var allowMeteredInput: CheckBox
    private lateinit var refreshWorkButton: Button

    private var callbackRegistered = false
    private var callbackState = DefaultNetworkCallbackState.INITIAL
    private var currentWorkId: UUID? = null
    private var currentUidtJobId: Int? = null
    private var pendingLongTransfer: PendingTransfer? = null
    private data class PendingTransfer(val url: String, val maximumBytes: Long, val allowMetered: Boolean)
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
        currentUidtJobId = savedInstanceState?.getInt(STATE_UIDT_JOB_ID)?.takeIf { it > 0 }
            ?: UidtDownloadScheduler.latestJobId(this)
        buildUi()
        refreshNetworkSnapshot()
        refreshProcessExitHistory()
        refreshWorkButton.isEnabled = currentWorkId != null || currentUidtJobId != null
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
        currentUidtJobId?.let { outState.putInt(STATE_UIDT_JOB_ID, it) }
        super.onSaveInstanceState(outState)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_POST_NOTIFICATIONS) return
        val pending = pendingLongTransfer ?: return
        pendingLongTransfer = null
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            scheduleUidtOrWorkManager(pending)
        } else {
            enqueueWorkManager(pending, "Autorisation de notification refusée : repli WorkManager, interruptible et soumis aux quotas Android.")
        }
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

        root.addView(Button(this).apply {
            text = "Vérifier une reprise locale"
            setOnClickListener { inspectManualResume() }
        }, matchWidth())

        downloadStatusView = TextView(this).apply {
            text = "Aucun téléchargement demandé."
            textSize = 13f
            setTextColor(0xFF263746.toInt())
            setPadding(0, 8, 0, 8)
            setTextIsSelectable(true)
        }
        root.addView(downloadStatusView)

        root.addView(sectionTitle("Historique des arrêts Android"))
        root.addView(TextView(this).apply {
            text = "Diagnostic local fourni par Android 11+ : les cinq dernières fins de processus connues. Aucun rapport ni trace n'est envoyé."
            textSize = 12f
            setTextColor(0xFF526579.toInt())
            setPadding(0, 0, 0, 8)
        })
        processExitView = TextView(this).apply {
            text = "Historique des arrêts non encore lu."
            textSize = 13f
            setTextColor(0xFF263746.toInt())
            setPadding(0, 4, 0, 8)
            setTextIsSelectable(true)
        }
        root.addView(processExitView)
        root.addView(Button(this).apply {
            text = "Actualiser l'historique des arrêts"
            setOnClickListener { refreshProcessExitHistory() }
        }, matchWidth())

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
                    scheduleConfirmedTransfer(
                        PendingTransfer(rawUrl, maxBytes, allowMeteredInput.isChecked)
                    )
                }.onFailure {
                    downloadStatusView.text =
                        "Impossible de programmer le transfert : ${it.message ?: it.javaClass.simpleName}"
                }
            }
            .show()
    }


    private fun scheduleConfirmedTransfer(pending: PendingTransfer) {
        val longTransfer = Build.VERSION.SDK_INT >= 34 &&
            pending.maximumBytes >= UidtTransferEligibilityPolicy.MIN_UIDT_BYTES &&
            hasWindowFocus() && !isFinishing && !isDestroyed
        if (longTransfer && Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            pendingLongTransfer = pending
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_POST_NOTIFICATIONS)
            return
        }
        scheduleUidtOrWorkManager(pending)
    }

    private fun scheduleUidtOrWorkManager(pending: PendingTransfer) {
        val notificationsEnabled = (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .areNotificationsEnabled()
        val decision = UidtTransferEligibilityPolicy.decide(
            UidtTransferEligibilityInput(
                apiLevel = Build.VERSION.SDK_INT,
                maximumBytes = pending.maximumBytes,
                userConfirmed = true,
                appVisible = hasWindowFocus() && !isFinishing && !isDestroyed,
                notificationsEnabled = notificationsEnabled
            )
        )
        if (decision.route != TransferExecutionRoute.UIDT) {
            enqueueWorkManager(pending, decision.reason)
            return
        }
        val scheduled = UidtDownloadScheduler.schedule(this, pending.url, pending.maximumBytes, pending.allowMetered)
        if (!scheduled.success || scheduled.jobId == null) {
            if (scheduled.fallbackAllowed) {
                enqueueWorkManager(pending, scheduled.message)
            } else {
                downloadStatusView.text = scheduled.message
            }
            return
        }
        currentWorkId = null
        currentUidtJobId = scheduled.jobId
        if (scheduled.alreadyActive) {
            downloadStatusView.text = scheduled.message
            refreshWorkButton.isEnabled = true
            return
        }
        downloadStatusView.text =
            "Transfert long programmé via JobScheduler UIDT (Android 14+). " +
            "Le plafond utilisateur de ${pending.maximumBytes} octets est transmis à Android comme estimation haute du trafic, pas comme mesure. " +
            "L'exécution attend les contraintes système et la validation réseau OPENLINK.\n${scheduled.message}"
        refreshWorkButton.isEnabled = true
        refreshWorkStatus()
    }

    private fun enqueueWorkManager(pending: PendingTransfer, fallbackReason: String? = null) {
        currentUidtJobId = null
        UidtDownloadScheduler.clearLatestJob(this)
        currentWorkId = OpenLinkDownloadScheduler.enqueue(this, pending.url, pending.maximumBytes, pending.allowMetered)
        downloadStatusView.text = buildString {
            append("Demande enregistrée dans WorkManager. Identifiant : $currentWorkId")
            if (!fallbackReason.isNullOrBlank()) append("\nRepli : $fallbackReason")
        }
        refreshWorkButton.isEnabled = true
        refreshWorkStatus()
    }


    /**
     * Inspects only the user-entered HTTPS URL. This method never schedules work by itself:
     * a validated partial is offered in a second confirmation dialog before UIDT/WorkManager.
     */
    private fun inspectManualResume() {
        val rawUrl = urlInput.text.toString().trim()
        val uri = runCatching { URI(rawUrl) }.getOrNull()
        val validUrl = uri != null &&
            uri.scheme.equals("https", ignoreCase = true) &&
            !uri.host.isNullOrBlank() &&
            uri.userInfo == null &&
            (uri.port == -1 || uri.port == 443) &&
            uri.fragment == null
        if (!validUrl) {
            downloadStatusView.text = "Reprise refusée : indique une URL HTTPS valide."
            return
        }
        val maxMib = sizeInput.text.toString().toLongOrNull()
        if (maxMib == null || maxMib !in 1L..25L) {
            downloadStatusView.text = "Taille invalide : choisis une limite entre 1 et 25 Mio."
            return
        }

        val maximumBytes = maxMib * MIB
        val pendingTransfer = PendingTransfer(rawUrl, maximumBytes, allowMeteredInput.isChecked)
        downloadStatusView.text = "Vérification locale du fichier partiel, des travaux actifs et du budget…"
        queryExecutor.execute {
            val appContext = applicationContext
            val key = OpenLinkDownloadScheduler.downloadKey(rawUrl)
            val directory = File(appContext.filesDir, "openlink_downloads")
            val target = File(directory, key + ".bin")
            val stableUidtId = UidtScheduleConflictPolicy.stableJobId(rawUrl)

            var transferStateKnown = true
            val workInfos = try {
                WorkManager.getInstance(appContext)
                    .getWorkInfosForUniqueWork("openlink-download-" + key)
                    .get(5, TimeUnit.SECONDS)
            } catch (_: Exception) {
                transferStateKnown = false
                emptyList()
            }

            val uidtPending = if (Build.VERSION.SDK_INT >= 34) {
                try {
                    val scheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
                    scheduler.allPendingJobs.any { it.id == stableUidtId }
                } catch (_: Exception) {
                    transferStateKnown = false
                    false
                }
            } else false
            val uidtStatus = if (Build.VERSION.SDK_INT >= 34) {
                runCatching { UidtDownloadScheduler.readStatus(appContext, stableUidtId) }.getOrNull()
            } else null
            val activeWork = workInfos.any {
                it.state == WorkInfo.State.ENQUEUED ||
                    it.state == WorkInfo.State.BLOCKED ||
                    it.state == WorkInfo.State.RUNNING
            }
            val activeTransfer = uidtPending || activeWork

            val resume = DownloadResumeStore.load(target, rawUrl, maximumBytes)
            val budgetSnapshot = runCatching { DailyDownloadBudgetStore(appContext).snapshot() }.getOrNull()
            val uidtReservation = budgetSnapshot?.reservations?.get("uidt-" + stableUidtId)
            val remainingNetworkBytes = resume?.let {
                (it.totalBytes - it.partialBytes).coerceAtLeast(1L)
            } ?: maximumBytes
            val reusableUidtReservation = uidtReservation != null &&
                uidtReservation.amountBytes == maximumBytes &&
                uidtReservation.remainingBytes >= remainingNetworkBytes
            val budgetAvailable = budgetSnapshot != null &&
                (reusableUidtReservation || budgetSnapshot.remainingBytes >= maximumBytes)

            val connectivity = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val defaultNetwork = connectivity.activeNetwork
            val capabilities = defaultNetwork?.let(connectivity::getNetworkCapabilities)
            val validatedNetwork = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

            val destinationAvailable = if (resume == null || !directory.isDirectory) {
                false
            } else {
                when (val attempt = DownloadDestinationLock.tryAcquire(target)) {
                    is DownloadDestinationLockAttempt.Acquired -> {
                        attempt.lease.close()
                        true
                    }
                    DownloadDestinationLockAttempt.Busy -> false
                    is DownloadDestinationLockAttempt.Failed -> false
                }
            }

            val explicitCancellation = uidtStatus?.state == "annulé" ||
                uidtStatus?.state == "annulation demandée" ||
                workInfos.any { it.state == WorkInfo.State.CANCELLED }
            val processExit = ApplicationExitInfoReader.read(appContext).firstOrNull()
            val decision = DownloadRecoveryAdvisor.decide(
                DownloadRecoveryInput(
                    resumeState = resume,
                    requestedUrl = rawUrl,
                    maximumBytes = maximumBytes,
                    transferStateKnown = transferStateKnown,
                    transferAlreadyActive = activeTransfer,
                    validatedNetworkAvailable = validatedNetwork,
                    budgetAvailable = budgetAvailable,
                    destinationAvailable = destinationAvailable,
                    explicitlyCancelled = explicitCancellation,
                    processExit = processExit,
                    apiLevel = Build.VERSION.SDK_INT
                )
            )

            runOnUiThread {
                downloadStatusView.text = buildString {
                    append(decision.message)
                    decision.diagnosticContext?.let { append("\n\n"); append(it) }
                    append("\n\nAucun transfert ne démarre sans confirmation explicite.")
                }
                if (decision.action == DownloadRecoveryAction.OFFER_MANUAL_RESUME &&
                    decision.manualResumeRequiresConfirmation) {
                    val title = if (decision.previousUserCancellation) {
                        "Confirmer la reprise après arrêt volontaire"
                    } else {
                        "Reprise locale disponible"
                    }
                    AlertDialog.Builder(this)
                        .setTitle(title)
                        .setMessage(
                            decision.message +
                                "\n\nLe réseau, le proxy, les contraintes Android et le budget seront revérifiés au démarrage."
                        )
                        .setNegativeButton("Ne pas reprendre", null)
                        .setPositiveButton("Reprendre manuellement") { _, _ ->
                            scheduleConfirmedTransfer(pendingTransfer)
                        }
                        .show()
                }
            }
        }
    }

    private fun refreshProcessExitHistory() {
        if (Build.VERSION.SDK_INT < ProcessExitDiagnostics.MIN_SUPPORTED_API) {
            processExitView.text =
                "Historique système indisponible : Android 11 (API 30) ou supérieur est nécessaire."
            return
        }
        processExitView.text = "Lecture de l'historique local Android…"
        queryExecutor.execute {
            val records = ApplicationExitInfoReader.read(applicationContext)
            runOnUiThread {
                processExitView.text = if (records.isEmpty()) {
                    "Aucun enregistrement historique disponible. Android ou le fabricant peut ne pas conserver de motif exploitable."
                } else {
                    buildString {
                        append("Historique local Android — cinq entrées maximum. Aucune donnée transmise.\n\n")
                        records.forEachIndexed { index, record ->
                            val date = DateFormat.getDateTimeInstance(
                                DateFormat.SHORT,
                                DateFormat.MEDIUM
                            ).format(Date(record.timestampMillis))
                            append((index + 1).toString() + ". " + date + "\n")
                            append("Motif : " + ProcessExitDiagnostics.label(Build.VERSION.SDK_INT, record.reasonCode, record.status) + "\n")
                            append("Code de statut système : " + record.status + "\n")
                            record.description?.let {
                                append("Détail Android (indicatif) : $it\n")
                            }
                            append("\n")
                        }
                        append("Important : le motif « arrêt demandé par l'utilisateur » ne permet pas d'identifier spécifiquement un arrêt UIDT depuis Task Manager.")
                    }
                }
            }
        }
    }

    private fun refreshWorkStatus() {
        val uidtId = currentUidtJobId
        if (uidtId != null) {
            val status = UidtDownloadScheduler.readStatus(applicationContext, uidtId)
            val pendingReason = JobSchedulerPendingReasonReader.read(applicationContext, uidtId)
            val displayedState = when (pendingReason.state) {
                PendingJobReadState.PENDING -> "en attente des conditions système"
                PendingJobReadState.EXECUTING -> "en cours (JobScheduler)"
                PendingJobReadState.MISSING -> "job absent de JobScheduler" +
                    (status?.state?.let { " (dernier état local : $it)" } ?: "")
                PendingJobReadState.UNSUPPORTED -> "diagnostic d'attente indisponible avant Android 14 (API 34)"
                PendingJobReadState.UNAVAILABLE -> status?.state ?: "statut JobScheduler indisponible"
            }
            downloadStatusView.text = buildString {
                append("Mode : JobScheduler UIDT (Android 14+)\n")
                append("État : $displayedState\n")
                if (pendingReason.state == PendingJobReadState.PENDING) {
                    pendingReason.reason?.let { reason ->
                        append("Cause d'attente rapportée (une cause parmi les causes possibles) : " +
                            JobSchedulerPendingReasonFormatter.label(Build.VERSION.SDK_INT, reason) +
                            " (code " + reason + ")\n")
                    }
                }
                if (status != null) append("Octets réseau transférés : ${status.transferredBytes}\n")
                if (!status?.reason.isNullOrBlank()) append("Motif : ${status?.reason}\n")
                status?.stopReason?.let { stopReason ->
                    append("Motif d'arrêt Android : " + JobSchedulerStopReasonFormatter.label(Build.VERSION.SDK_INT, stopReason) + " (code " + stopReason + ")")
                }
            }
            return
        }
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
                    if (!reason.isNullOrBlank()) append("Motif : " + reason + "\n")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val stopReason = info.stopReason
                        if (stopReason != WorkInfo.STOP_REASON_NOT_STOPPED) {
                            append("Motif d'arrêt Android (tentative précédente) : " + WorkStopReasonFormatter.label(stopReason) + " (code " + stopReason + ")")
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val MIB = 1024L * 1024L
        private const val STATE_WORK_ID = "openlink.current_work_id"
        private const val STATE_UIDT_JOB_ID = "openlink.current_uidt_job_id"
        private const val REQUEST_POST_NOTIFICATIONS = 7401
    }
}
