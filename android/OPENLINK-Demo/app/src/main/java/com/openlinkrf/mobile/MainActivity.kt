package com.openlinkrf.mobile

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var manager: ConnectivityManager
    private lateinit var status: TextView
    private lateinit var details: TextView
    private var callbackRegistered = false

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = runOnUiThread { refresh() }
        override fun onLost(network: Network) = runOnUiThread { refresh() }
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) =
            runOnUiThread { refresh() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        manager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        buildUi()
        refresh()
    }

    override fun onStart() {
        super.onStart()
        if (!callbackRegistered) {
            runCatching {
                manager.registerDefaultNetworkCallback(callback)
                callbackRegistered = true
            }
        }
        refresh()
    }

    override fun onStop() {
        if (callbackRegistered) {
            runCatching { manager.unregisterNetworkCallback(callback) }
            callbackRegistered = false
        }
        super.onStop()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 28)
            setBackgroundColor(0xFFF4F7FA.toInt())
        }
        val title = TextView(this).apply {
            text = "OPENLINK RF"
            textSize = 27f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFF12304A.toInt())
        }
        val subtitle = TextView(this).apply {
            text = "Diagnostic et optimisation de connectivité"
            textSize = 14f
            setTextColor(0xFF526579.toInt())
            setPadding(0, 4, 0, 24)
        }
        status = TextView(this).apply {
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFF12304A.toInt())
            setPadding(0, 12, 0, 12)
        }
        details = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFF263746.toInt())
            setPadding(0, 8, 0, 20)
        }
        val refresh = Button(this).apply {
            text = "Actualiser le diagnostic"
            setOnClickListener { refresh() }
        }
        val note = TextView(this).apply {
            text = "OPENLINK analyse uniquement les réseaux auxquels ton téléphone a déjà accès. L'application ne crée pas de connexion Internet et ne contourne aucune protection."
            textSize = 13f
            setTextColor(0xFF526579.toInt())
            setPadding(0, 28, 0, 0)
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(details)
        root.addView(refresh, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        root.addView(note)
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
    }

    private fun refresh() {
        val network = manager.activeNetwork
        val caps = network?.let { manager.getNetworkCapabilities(it) }
        if (caps == null) {
            status.text = "Aucune connexion active détectée"
            details.text = "État : hors ligne\nConseil : active le Wi-Fi ou les données mobiles, puis actualise."
            return
        }
        val wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val cellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        val ethernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        val transport = when {
            wifi -> "Wi-Fi"
            cellular -> "Réseau mobile"
            ethernet -> "Ethernet"
            else -> "Autre transport"
        }
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val internet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        val roaming = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING).not() && cellular
        val vpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        status.text = if (validated) "Connexion Internet validée" else "Réseau connecté, Internet non confirmé"
        details.text = buildString {
            append("Transport : $transport\n")
            append("Accès Internet déclaré : ${if (internet) "Oui" else "Non"}\n")
            append("Internet validé par Android : ${if (validated) "Oui" else "Non"}\n")
            append("Réseau mesuré : ${if (metered) "Oui / inconnu" else "Non"}\n")
            append("Itinérance mobile : ${if (roaming) "Oui" else "Non / non applicable"}\n")
            append("VPN : ${if (vpn) "Actif" else "Non détecté"}\n\n")
            append(if (validated) "Conseil : ta connexion est validée par Android." else
                "Conseil : vérifie le portail captif, le signal ou les paramètres de ton opérateur.")
        }
    }
}
