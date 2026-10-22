package br.com.policlinsaude.ui.activities.medicalGuideList

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import br.com.policlinsaude.R
import br.com.policlinsaude.data.models.PresentationEstablishment
import br.com.policlinsaude.databinding.ActivityMedicalGuideListBinding
import br.com.policlinsaude.ui.activities.unitDetail.UnitDetailActivity
import br.com.policlinsaude.ui.dialogs.DialogHelper
import br.com.policlinsaude.ui.views.BaseActivity
import com.google.gson.Gson
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

/**
 * Tela de Lista do Guia Médico (MVVM).
 *
 * Migrado de `_legacy/.../medicalGuideList/view/MedicalGuideListActivity.kt` (MVP → MVVM):
 * - recebe os filtros via Intent (JSON, sem Parcelize) → ViewModel chama `MAPP_Retorna_GuiaMedicov4`;
 * - loading/erro/empty preservados;
 * - navegação na UI: detalhe → UnitDetailActivity (pantalla compartilhada, caller "MedicalGuideList");
 *   mapa → o destino `MapsActivity` ainda não foi migrado → Toast "Em construção".
 *
 * Fluxo: UI → MedicalGuideListViewModel → AppRepository.onGetMedicalGuideList → AppService
 *        UI ←──── LiveData/Event ──── MedicalGuideListViewModel
 */
class MedicalGuideListActivity : BaseActivity(), MedicalGuideListAdapter.OnItemClickListener {

    companion object {
        private const val EXTRA_REQUEST = "guide_request_json"
        private const val CALLER_MEDICAL_GUIDE = "MedicalGuideList"

        fun start(activity: Activity, request: MedicalGuideListRequest) {
            val intent = Intent(activity, MedicalGuideListActivity::class.java)
            intent.putExtra(EXTRA_REQUEST, Gson().toJson(request))
            activity.startActivity(intent)
        }
    }

    private lateinit var binding: ActivityMedicalGuideListBinding

    private lateinit var request: MedicalGuideListRequest

    private val viewModel: MedicalGuideListViewModel by viewModel { parametersOf(request) }

    private lateinit var adapter: MedicalGuideListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMedicalGuideListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        request = parseRequest(intent.getStringExtra(EXTRA_REQUEST))

        setupToolbar(binding.toolbar.toolbar)
        setupRecyclerView()
        observeViewModel()

        viewModel.load()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.activity_medical_guide_list, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return if (item.itemId == R.id.action_map) {
            viewModel.onMapClicked()
            true
        } else {
            super.onOptionsItemSelected(item)
        }
    }

    private fun setupRecyclerView() {
        adapter = MedicalGuideListAdapter(this)
        binding.recyclerView.adapter = adapter
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
    }

    override fun onItemClick(establishment: PresentationEstablishment) {
        viewModel.onEstablishmentClicked(establishment)
    }

    private fun parseRequest(json: String?): MedicalGuideListRequest {
        if (json.isNullOrBlank()) return MedicalGuideListRequest()
        return try {
            Gson().fromJson(json, MedicalGuideListRequest::class.java) ?: MedicalGuideListRequest()
        } catch (e: Exception) {
            MedicalGuideListRequest()
        }
    }

    // =====================================================================
    // Observers (estado/eventos do ViewModel)
    // =====================================================================
    private fun observeViewModel() {
        viewModel.loading.observe(this) { loading ->
            binding.loginProgressbar.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.list.observe(this) { guideList ->
            guideList?.let {
                adapter.setEstablishments(it.establishments)
                adapter.setQualificationsList(it.qualifications)
            }
        }

        viewModel.event.observe(this) { event ->
            when (event) {
                is MedicalGuideListEvent.ShowError -> showDialogError(event.message)
                MedicalGuideListEvent.ShowEmptyEstablishments -> showEmptyEstablishments()
                is MedicalGuideListEvent.GoToDetails ->
                    UnitDetailActivity.start(this, event.establishment, CALLER_MEDICAL_GUIDE)
                is MedicalGuideListEvent.GoToMaps ->
                    Toast.makeText(this, "Em construção", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showDialogError(message: String) {
        showDialogTryAgain(
            listenerPositiveButton = { viewModel.load() },
            message = message
        )
    }

    private fun showEmptyEstablishments() {
        DialogHelper.showDialog(
            this,
            R.string.title_medical_guide,
            R.string.text_empty_medical_guide,
            R.string.text_ok,
            listenerPositiveButton = { finish() },
            onDismiss = { finish() }
        )
    }
}

