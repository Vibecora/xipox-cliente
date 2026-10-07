package br.ia.nauta.xipox

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.DateFormat
import java.util.Date

class MainActivity : Activity() {
    private lateinit var endpoint: EditText
    private lateinit var token: EditText
    private lateinit var deviceLabel: EditText
    private lateinit var accessStatus: TextView
    private lateinit var queueStatus: TextView
    private lateinit var sendButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = SettingsStore(this).load()
        val content = vertical(padding = 24)
        content.setBackgroundColor(Color.rgb(247, 245, 250))

        content.addView(text("Xipox", 34f, bold = true))
        content.addView(
            text(
                "Entrega notificações do Nubank ao servidor. O aparelho não abre o banco, não lê sua senha e não movimenta dinheiro.",
                15f,
                marginTop = 8,
            ),
        )

        content.addView(sectionTitle("Servidor", 28))
        endpoint = field("Endereço HTTPS", settings.endpoint)
        content.addView(endpoint)
        deviceLabel = field("Nome deste aparelho", settings.deviceLabel)
        content.addView(deviceLabel)
        token =
            field("Chave do coletor", settings.token).apply {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
        content.addView(token)
        content.addView(
            button("Salvar configuração") {
                try {
                    SettingsStore(this).save(
                        endpoint.text.toString(),
                        token.text.toString(),
                        deviceLabel.text.toString(),
                    )
                    DeliveryScheduler.schedule(this)
                    toast("Configuração salva")
                    refreshStatus()
                } catch (_: IllegalArgumentException) {
                    toast("Confira o endereço HTTPS, a chave e o nome do aparelho")
                }
            },
        )

        content.addView(sectionTitle("Acesso às notificações", 28))
        accessStatus = text("", 15f)
        content.addView(accessStatus)
        content.addView(
            button("Abrir permissão do Android") {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            },
        )

        content.addView(sectionTitle("Fila local", 28))
        queueStatus = text("", 15f)
        content.addView(queueStatus)
        sendButton =
            button("Tentar enviar agora") {
                sendNow()
            }
        content.addView(sendButton)

        content.addView(
            text(
                "Somente notificações do pacote com.nu.production entram na fila. O conteúdo pendente fica cifrado e é apagado depois da confirmação do servidor.",
                13f,
                marginTop = 28,
            ),
        )

        setContentView(ScrollView(this).apply { addView(content) })
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        accessStatus.text =
            if (notificationAccessEnabled()) {
                "Permissão ativa · aguardando notificações do Nubank"
            } else {
                "Permissão desativada · toque abaixo para habilitar"
            }
        val count = EventQueue(this).count()
        val configured = SettingsStore(this).isConfigured()
        val status = DeliveryStatusStore(this).load()
        val summary =
            "$count evento${if (count == 1) "" else "s"} aguardando · servidor ${if (configured) "configurado" else "não configurado"}"
        queueStatus.text = listOfNotNull(summary, status?.let(::describeDelivery)).joinToString("\n")
    }

    private fun sendNow() {
        sendButton.isEnabled = false
        queueStatus.text = "Enviando agora…"
        Thread {
            val report = DeliveryProcessor(applicationContext).deliverPending()
            if (report.needsRetry) DeliveryScheduler.schedule(applicationContext)
            runOnUiThread {
                sendButton.isEnabled = true
                refreshStatus()
                toast(
                    when (report.state) {
                        "delivered" -> "Fila entregue ao servidor"
                        "empty" -> "Nenhum evento aguardando"
                        "unauthorized" -> "Chave recusada pelo servidor"
                        "rejected" -> "Envio concluído com evento rejeitado"
                        "busy" -> "Já existe um envio em andamento"
                        else -> "Não foi possível concluir; confira o diagnóstico"
                    },
                )
            }
        }.start()
    }

    private fun describeDelivery(status: DeliveryStatus): String {
        val whenText =
            status.attemptedAt.takeIf { it > 0 }?.let {
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(it))
            }
        val state =
            when (status.state) {
                "sending" -> "Envio em andamento"
                "delivered" -> "Último envio confirmado"
                "empty" -> "Fila vazia na última tentativa"
                "unauthorized" -> "Chave recusada pelo servidor"
                "configuration" -> "Configuração incompleta"
                "rejected" -> "Evento inválido isolado; fila continuou"
                "retry" -> "Falha temporária; nova tentativa agendada"
                "busy" -> "Outro envio já está em andamento"
                else -> status.state
            }
        val http = status.httpStatus?.let { "HTTP $it" }
        val counts =
            if (status.delivered > 0 || status.rejected > 0) {
                "${status.delivered} entregue(s), ${status.rejected} rejeitado(s)"
            } else {
                null
            }
        return listOfNotNull(state, http, whenText, counts, status.detail).joinToString(" · ")
    }

    private fun notificationAccessEnabled(): Boolean {
        val expected = ComponentName(this, NotificationCollectorService::class.java)
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
        return enabled.split(':').mapNotNull(ComponentName::unflattenFromString).any { it == expected }
    }

    private fun vertical(padding: Int = 0) =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(padding), dp(padding), dp(padding), dp(padding))
            layoutParams =
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
        }

    private fun text(value: String, size: Float, bold: Boolean = false, marginTop: Int = 0) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(Color.rgb(36, 32, 40))
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            layoutParams =
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(marginTop) }
        }

    private fun sectionTitle(value: String, top: Int) = text(value, 20f, bold = true, marginTop = top)

    private fun field(hint: String, value: String) =
        EditText(this).apply {
            this.hint = hint
            setText(value)
            setSingleLine(true)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams =
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(10) }
        }

    private fun button(label: String, action: () -> Unit) =
        Button(this).apply {
            text = label
            setOnClickListener { action() }
            layoutParams =
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(10) }
        }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
