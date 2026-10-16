package br.com.policlinsaude.ui.activities.guidAuthorizer

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.TextView
import androidx.fragment.app.Fragment
import br.com.policlinsaude.R
import br.com.policlinsaude.databinding.ActivityGuideAuthorizerBinding
import br.com.policlinsaude.ui.fragments.guidAuthorizer.AnswerQuestionsFragment
import br.com.policlinsaude.ui.fragments.guidAuthorizer.AuthorizerBeneficiaryListFragment
import br.com.policlinsaude.ui.fragments.guidAuthorizer.BeneficiaryDataFragment
import br.com.policlinsaude.ui.fragments.guidAuthorizer.GuideAuthorizerDetailsFragment
import br.com.policlinsaude.ui.fragments.guidAuthorizer.GuideAuthorizerFragment
import br.com.policlinsaude.ui.fragments.guidAuthorizer.ProcessRequestDetailFragment
import br.com.policlinsaude.ui.fragments.guidAuthorizer.ProcessRequestFragment
import br.com.policlinsaude.ui.fragments.guidAuthorizer.ResponseDeadlinesFragment
import br.com.policlinsaude.ui.views.BaseActivity
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * Tela principal do Autorizador de Guias.
 *
 * Migrado de `_legacy/.../otherFeatures/features/guidAuthorizer/ui/activities/GuideAuthorizerActivity.kt`.
 * Antes usava Navigation Component (NavHostFragment + nav_graph_guide_authorizer); agora hospeda
 * os fragments com troca manual (padrão TokenActivity), mantendo a navegação na UI.
 */
class GuideAuthorizerActivity : BaseActivity() {

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, GuideAuthorizerActivity::class.java))
        }
    }

    private lateinit var binding: ActivityGuideAuthorizerBinding

    val viewModel: GuideAuthorizerViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGuideAuthorizerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.guideAuthorizerToolbar.toolbar)

        viewModel.isFromActivity = true

        (binding.guideAuthorizerToolbar.toolbar.getChildAt(0) as TextView).textSize = 14f

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, GuideAuthorizerFragment.newInstance())
                .commit()
        }
    }

    // =====================================================================
    // TOOLBAR / MENU (Editar / Cancelar) — mesmo comportamento do legado
    // =====================================================================
    fun showBackButton() {
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.guideAuthorizerToolbar.toolbar.setNavigationOnClickListener {
            goBack()
        }
    }

    fun showBackButton(listener: () -> Unit) {
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.guideAuthorizerToolbar.toolbar.setNavigationOnClickListener {
            listener.invoke()
            goBack()
        }
    }

    fun showButtonCancel(isShow: Boolean, listener: () -> Unit = {}) {
        binding.guideAuthorizerToolbar.toolbar.menu.clear()
        if (isShow) {
            binding.guideAuthorizerToolbar.toolbar.menu.apply {
                add(0, 0, 0, "Cancelar").apply {
                    setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
                }.setOnMenuItemClickListener {
                    listener.invoke()
                    true
                }
            }
        }
    }

    fun showButtonEdit(isShow: Boolean, listener: () -> Unit = {}) {
        binding.guideAuthorizerToolbar.toolbar.menu.clear()
        if (isShow) {
            binding.guideAuthorizerToolbar.toolbar.menu.apply {
                add(0, 0, 0, "Editar").apply {
                    setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
                }.setOnMenuItemClickListener {
                    listener.invoke()
                    true
                }
            }
        }
    }

    /** Volta: se houver stack de fragments, desempilha; senão finaliza a Activity. */
    fun goBack() {
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack()
        } else {
            finish()
        }
    }

    // =====================================================================
    // NAVEGAÇÃO (UI) — equivalente às actions do nav_graph legado
    // =====================================================================
    fun showBeneficiaryData() = showFragment(BeneficiaryDataFragment.newInstance())

    fun showBeneficiaryList() = showFragment(AuthorizerBeneficiaryListFragment.newInstance())

    fun showProcessRequest() = showFragment(ProcessRequestFragment.newInstance())

    fun showGuideAuthorizerDetails(numberWeb: String) =
        showFragment(GuideAuthorizerDetailsFragment.newInstance(numberWeb))

    fun showProcessRequestDetail() = showFragment(ProcessRequestDetailFragment.newInstance())

    fun showDeadlines() = showFragment(ResponseDeadlinesFragment.newInstance())

    fun showAnswerQuestions(numberWeb: String) =
        showFragment(AnswerQuestionsFragment.newInstance(numberWeb))

    /** Equivale ao popBackStack() + navigate(beneficiary_data) do legado. */
    fun onBeneficiarySelected() {
        supportFragmentManager.popBackStack()
        showBeneficiaryData()
    }

    /** Equivale ao popBackStack() + navigate(navigateToRequest) do legado. */
    fun onBeneficiaryDataConfirmed() {
        supportFragmentManager.popBackStack()
        if (!viewModel.processInialized) {
            showProcessRequest()
        }
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .addToBackStack(null)
            .commit()
    }
}
