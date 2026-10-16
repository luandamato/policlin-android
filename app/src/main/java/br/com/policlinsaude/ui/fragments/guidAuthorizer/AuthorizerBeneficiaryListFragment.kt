package br.com.policlinsaude.ui.fragments.guidAuthorizer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import br.com.policlinsaude.data.models.BeneficiarioModel
import br.com.policlinsaude.databinding.FragmentAuthorizerBeneficiaryListBinding
import br.com.policlinsaude.ui.activities.guidAuthorizer.GuideAuthorizerActivity
import br.com.policlinsaude.ui.activities.guidAuthorizer.GuideAuthorizerViewModel
import br.com.policlinsaude.ui.activities.guidAuthorizer.getData
import com.policlinsaude.newfeature.features.Token.ui.adapters.DependetAdapter
import org.koin.androidx.viewmodel.ext.android.sharedViewModel

/**
 * Lista de beneficiários para seleção (feature Autorizador).
 * Migrado de `_legacy/.../guidAuthorizer/ui/fragments/AuthorizerBeneficiaryListFragment.kt`.
 */
class AuthorizerBeneficiaryListFragment : Fragment() {

    private lateinit var binding: FragmentAuthorizerBeneficiaryListBinding
    private val adapter by lazy { DependetAdapter() }

    private val viewModel by sharedViewModel<GuideAuthorizerViewModel>()

    companion object {
        fun newInstance(): AuthorizerBeneficiaryListFragment = AuthorizerBeneficiaryListFragment()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentAuthorizerBeneficiaryListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (activity as GuideAuthorizerActivity).showButtonEdit(false)
        (activity as GuideAuthorizerActivity).showButtonCancel(false)
        setupRecycler(viewModel.dependets.value?.getData()?.listaBeneficiario)
    }

    private fun setupRecycler(guides: MutableList<BeneficiarioModel>?) {
        binding.recyclerView.adapter = adapter
        adapter.update(guides)
        adapter.setOnClickListener = {
            viewModel.setUser(
                nome = it!!.Nome_Beneficiario,
                matricula = it!!.matricula,
                ordem = it!!.ordem
            )
            (activity as GuideAuthorizerActivity).onBeneficiarySelected()
        }
    }
}
