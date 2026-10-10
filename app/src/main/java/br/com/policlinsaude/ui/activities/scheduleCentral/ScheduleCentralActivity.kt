package br.com.policlinsaude.ui.activities.scheduleCentral

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.TextView
import br.com.policlinsaude.R
import br.com.policlinsaude.databinding.ActivityScheduleCentralBinding
import br.com.policlinsaude.ui.dialogs.DialogHelper
import br.com.policlinsaude.ui.views.BaseActivity
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * Central de agendamento (MVVM) — tela inteira na Activity (sem Fragment).
 *
 * Migrado do legado `ScheduleCentralActivity` (NavHostFragment + Navigation Component)
 * e do `ScheduleCentralFragment` (stack `com.policlinsaude.newfeature`), que foi
 * removido: todo o layout foi mesclado em `activity_schedule_central.xml` e toda a
 * lógica de UI (observadores, loading, listeners, intents) vive na própria Activity.
 *
 * Fluxo novo: UI → ScheduleCentralViewModel → AppRepository (apiGetDadosCentral).
 */
class ScheduleCentralActivity : BaseActivity() {

    companion object {
        fun start(activity: Activity) {
            val intent = Intent(activity, ScheduleCentralActivity::class.java)
            activity.startActivity(intent)
        }
    }

    private lateinit var binding: ActivityScheduleCentralBinding

    private val viewModel: ScheduleCentralViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScheduleCentralBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.centralToolbar.toolbar)
        supportActionBar?.title = getString(R.string.title_schedule_central)

        // Mesmo ajuste visual do legado: título da toolbar em 16sp.
        (binding.centralToolbar.toolbar.getChildAt(0) as? TextView)?.textSize = 16f

        setupViews()
        setupListeners()
        setupObservables()

        // Recriação da tela já com dados carregados → não repete a chamada à API.
        if (viewModel.data.value == null) {
            viewModel.onGetData()
        }
    }

    private fun setupViews() {
        showBackButton()
    }

    fun showBackButton() {
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.centralToolbar.toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun setupListeners() {
        with(binding) {
            btnEmail.setOnClickListener {
                viewModel.data.value?.email?.let { goToEmail(it) }
            }
            btnWpp.setOnClickListener {
                viewModel.data.value?.whatsapp?.let { goToWhatsApp(it) }
            }
            btnPhone.setOnClickListener {
                viewModel.data.value?.telefone?.let { goToCallIntent(it) }
            }
        }
    }

    private fun setupObservables() {
        viewModel.loading.observe(this) { loading ->
            if (loading) showLoading() else hideLoading()
        }

        viewModel.data.observe(this) { income ->
            income ?: return@observe
            binding.txtAviso.text = income.mensagem
            binding.btnWpp.visibility = if (income.whatsapp.isNullOrEmpty()) View.GONE else View.VISIBLE
            binding.btnPhone.visibility = if (income.telefone.isNullOrEmpty()) View.GONE else View.VISIBLE
            binding.btnEmail.visibility = if (income.email.isNullOrEmpty()) View.GONE else View.VISIBLE
        }

        viewModel.event.observe(this) { event ->
            when (event) {
                is ScheduleCentralEvent.ShowError ->
                    DialogHelper.showErrorDialog(this, event.message)
                ScheduleCentralEvent.Nothing -> Unit
            }
        }
    }

    private fun goToCallIntent(phone: String) {
        val temp: String = "0$phone"
        startActivity(Intent(Intent.ACTION_DIAL).setData(Uri.parse("tel:$temp")))
    }

    private fun goToWhatsApp(phone: String) {
        try {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://api.whatsapp.com/send?phone=55${phone.replace(" ", "").replace("(", "").replace(")", "").replace("-", "")}")
                )
            )
        } catch (e: Exception) {
            // mantém o silêncio do legado
        }
    }

    private fun goToEmail(addresses: String) {
        val intent = Intent(Intent.ACTION_SENDTO)
        intent.data = Uri.parse("mailto:") // only email apps should handle this
        intent.putExtra(Intent.EXTRA_EMAIL, arrayOf(addresses))
        intent.putExtra(Intent.EXTRA_SUBJECT, "Agendamento Policlin")
        startActivity(intent)
    }

    private fun showLoading() {
        with(binding) {
            viewScheduleCentral.alpha = .1F
            progressBarScheduleCentral.visibility = View.VISIBLE
        }
    }

    private fun hideLoading() {
        with(binding) {
            viewScheduleCentral.alpha = 1F
            progressBarScheduleCentral.visibility = View.GONE
        }
    }
}
